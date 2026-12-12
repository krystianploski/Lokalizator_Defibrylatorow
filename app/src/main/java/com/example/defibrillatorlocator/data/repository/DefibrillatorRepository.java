package com.example.defibrillatorlocator.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.defibrillatorlocator.data.api.RetrofitClient;
import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.local.database.AppDatabase;
import com.example.defibrillatorlocator.data.local.entity.AedEntity;
import com.example.defibrillatorlocator.data.model.Defibrillator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repository responsible for managing AED defibrillator data sources, caching (memory & Room database),
 * favorite location state, and queued notifications.
 */
public class DefibrillatorRepository {

    private static final String TAG = "DefibrillatorRepo";
    private static DefibrillatorRepository instance;

    private List<Defibrillator> cachedDefibrillators;
    private String pendingToastMessage;
    private boolean isFetching = false;
    private final List<OnDataReadyCallback> pendingCallbacks = new ArrayList<>();

    private AppDatabase database;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private Handler mainHandler;

    public interface OnDataReadyCallback {
        void onSuccess(List<Defibrillator> defibrillators);
        void onError(String errorMessage);
    }

    public static synchronized DefibrillatorRepository getInstance() {
        if (instance == null) {
            instance = new DefibrillatorRepository();
        }
        return instance;
    }

    private Handler getMainHandler() {
        if (mainHandler == null) {
            try {
                if (Looper.getMainLooper() != null) {
                    mainHandler = new Handler(Looper.getMainLooper());
                }
            } catch (Exception ignored) {
            }
        }
        return mainHandler;
    }

    private void runOnMainOrSync(Runnable runnable) {
        if (runnable == null) return;
        try {
            Handler handler = getMainHandler();
            if (handler != null && Looper.getMainLooper() != null && Looper.getMainLooper().getThread() == Thread.currentThread()) {
                runnable.run();
            } else if (handler != null) {
                boolean posted = handler.post(runnable);
                if (!posted) {
                    runnable.run();
                }
            } else {
                runnable.run();
            }
        } catch (Exception e) {
            runnable.run();
        }
    }

    public void init(Context context) {
        if (context != null && database == null) {
            database = AppDatabase.getInstance(context.getApplicationContext());
        }
    }

    public List<Defibrillator> getCachedDefibrillators() {
        return cachedDefibrillators;
    }

    public boolean hasCachedData() {
        return cachedDefibrillators != null && !cachedDefibrillators.isEmpty();
    }

    public synchronized String consumePendingToastMessage() {
        String msg = pendingToastMessage;
        pendingToastMessage = null;
        return msg;
    }

    public synchronized void setPendingToastMessage(String message) {
        this.pendingToastMessage = message;
    }

    /**
     * Asynchronously fetches the full list of AED defibrillators from Warsaw API with Room offline cache fallback.
     *
     * @param token    API key / token
     * @param callback response listener
     */
    public synchronized void fetchAllDefibrillators(String token, final OnDataReadyCallback callback) {
        if (hasCachedData()) {
            Log.d(TAG, "Returning cached AED data (" + cachedDefibrillators.size() + " items)");
            if (callback != null) {
                callback.onSuccess(cachedDefibrillators);
            }
            return;
        }

        if (callback != null) {
            pendingCallbacks.add(callback);
        }

        if (isFetching) {
            Log.d(TAG, "Fetch already in progress. Registered listener.");
            return;
        }

        isFetching = true;
        Log.d(TAG, "Fetching AED data from Warsaw server...");
        WarsawOpenDataApi api = RetrofitClient.getApiService();

        Call<List<Defibrillator>> call = api.getDefibrillators(token);

        call.enqueue(new Callback<List<Defibrillator>>() {
            @Override
            public void onResponse(Call<List<Defibrillator>> call, Response<List<Defibrillator>> response) {
                Log.d(TAG, "Server response received. HTTP Code: " + response.code());

                if (response.isSuccessful() && response.body() != null) {
                    List<Defibrillator> defibrillatorsList = response.body();
                    if (!defibrillatorsList.isEmpty()) {
                        saveNetworkDataToRoomAndCache(defibrillatorsList);
                    } else {
                        handleError("Lista obiektów w odpowiedzi jest pusta.");
                    }
                } else {
                    StringBuilder errorBuilder = new StringBuilder("Błąd serwera. Kod HTTP: ").append(response.code());
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            if (!errStr.isEmpty()) {
                                errorBuilder.append(" - ").append(errStr);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    handleError(errorBuilder.toString());
                }
            }

            @Override
            public void onFailure(Call<List<Defibrillator>> call, Throwable t) {
                Log.e(TAG, "Network error!", t);
                handleError("Błąd sieci: " + t.getMessage());
            }
        });
    }

    private synchronized void notifyCallbacksSuccess(List<Defibrillator> defibrillators) {
        isFetching = false;
        List<OnDataReadyCallback> callbacksToNotify = new ArrayList<>(pendingCallbacks);
        pendingCallbacks.clear();
        runOnMainOrSync(() -> {
            for (OnDataReadyCallback cb : callbacksToNotify) {
                if (cb != null) {
                    cb.onSuccess(defibrillators);
                }
            }
        });
    }

    private synchronized void notifyCallbacksError(String errorMessage) {
        isFetching = false;
        List<OnDataReadyCallback> callbacksToNotify = new ArrayList<>(pendingCallbacks);
        pendingCallbacks.clear();
        runOnMainOrSync(() -> {
            for (OnDataReadyCallback cb : callbacksToNotify) {
                if (cb != null) {
                    cb.onError(errorMessage);
                }
            }
        });
    }

    private void saveNetworkDataToRoomAndCache(List<Defibrillator> networkList) {
        Runnable processTask = () -> {
            Set<String> favoriteIds = new HashSet<>();
            if (database != null) {
                try {
                    List<String> favList = database.aedDao().getFavoriteIdsSync();
                    if (favList != null) {
                        favoriteIds.addAll(favList);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error fetching favorite IDs from Room: " + e.getMessage());
                }
            }

            List<AedEntity> entitiesToSave = new ArrayList<>();
            for (Defibrillator def : networkList) {
                if (def != null && def.getProperties() != null) {
                    String id = def.getProperties().getDefibrillatorId();
                    if (id != null && favoriteIds.contains(id)) {
                        def.setFavorite(true);
                    }
                }
                AedEntity entity = AedEntity.fromDefibrillator(def);
                if (entity != null) {
                    entitiesToSave.add(entity);
                }
            }

            if (database != null && !entitiesToSave.isEmpty()) {
                try {
                    database.aedDao().insertAll(entitiesToSave);
                } catch (Exception e) {
                    Log.e(TAG, "Error saving network data to Room database: " + e.getMessage());
                }
            }

            cachedDefibrillators = networkList;
            setPendingToastMessage("Pomyślnie załadowano " + networkList.size() + " urządzeń z API");
            notifyCallbacksSuccess(cachedDefibrillators);
        };

        if (database != null) {
            databaseExecutor.execute(processTask);
        } else {
            processTask.run();
        }
    }

    private void handleError(String errorMessage) {
        Log.e(TAG, "Data fetching error: " + errorMessage);

        if (database != null) {
            databaseExecutor.execute(() -> {
                List<AedEntity> offlineEntities = null;
                try {
                    offlineEntities = database.aedDao().getAllAedsSync();
                } catch (Exception e) {
                    Log.e(TAG, "Error fetching offline data from Room: " + e.getMessage());
                }

                if (offlineEntities != null && !offlineEntities.isEmpty()) {
                    List<Defibrillator> offlineList = new ArrayList<>();
                    for (AedEntity entity : offlineEntities) {
                        Defibrillator def = entity.toDefibrillator();
                        if (def != null) {
                            offlineList.add(def);
                        }
                    }
                    cachedDefibrillators = offlineList;
                    setPendingToastMessage("Brak połączenia z internetem. Załadowano " + offlineList.size() + " urządzeń z pamięci offline.");
                    notifyCallbacksSuccess(cachedDefibrillators);
                } else {
                    runOnMainOrSync(() -> loadMockDataFallback(errorMessage));
                }
            });
        } else {
            loadMockDataFallback(errorMessage);
        }
    }

    private void loadMockDataFallback(String errorMessage) {
        if (!hasCachedData()) {
            fetchMockData(new OnDataReadyCallback() {
                @Override
                public void onSuccess(List<Defibrillator> mockDefibrillators) {
                    cachedDefibrillators = mockDefibrillators;
                    setPendingToastMessage("Błąd API Warszawy. Załadowano dane zastępcze (" + mockDefibrillators.size() + " AED)");
                    notifyCallbacksSuccess(mockDefibrillators);
                }

                @Override
                public void onError(String error) {
                    setPendingToastMessage("Błąd połączenia: " + errorMessage);
                    notifyCallbacksError(errorMessage);
                }
            });
        } else {
            setPendingToastMessage("Błąd API Warszawy. Ponawiam...");
            notifyCallbacksError(errorMessage);
        }
    }

    /**
     * Toggles or sets favorite status for a given defibrillator and persists it in Room database.
     *
     * @param def        Defibrillator object
     * @param isFavorite favorite flag
     * @param onComplete optional completion listener
     */
    public void setFavoriteStatus(Defibrillator def, boolean isFavorite, Runnable onComplete) {
        if (def == null) return;
        def.setFavorite(isFavorite);

        if (def.getProperties() != null) {
            String id = def.getProperties().getDefibrillatorId();
            if (id == null || id.isEmpty()) {
                id = "AED_" + Math.abs(def.hashCode());
            }

            final String finalId = id;
            Runnable saveTask = () -> {
                if (database != null) {
                    try {
                        database.aedDao().updateFavoriteStatus(finalId, isFavorite);
                    } catch (Exception e) {
                        Log.e(TAG, "Error updating favorite status in Room: " + e.getMessage());
                    }
                }
                if (onComplete != null) {
                    runOnMainOrSync(onComplete);
                }
            };

            if (database != null) {
                databaseExecutor.execute(saveTask);
            } else {
                saveTask.run();
            }
        } else if (onComplete != null) {
            runOnMainOrSync(onComplete);
        }
    }

    public List<Defibrillator> getFavoriteDefibrillators() {
        List<Defibrillator> favorites = new ArrayList<>();
        if (cachedDefibrillators != null) {
            for (Defibrillator def : cachedDefibrillators) {
                if (def != null && def.isFavorite()) {
                    favorites.add(def);
                }
            }
        }
        return favorites;
    }

    /**
     * Generates mock AED data for demonstration or offline mode.
     *
     * @param callback response listener
     */
    public void fetchMockData(OnDataReadyCallback callback) {
        List<Defibrillator> mockList = new ArrayList<>();

        // DEVICE 1: MOKOTÓW DISTRICT OFFICE
        Defibrillator def1 = new Defibrillator();
        Defibrillator.Geometry geo1 = new Defibrillator.Geometry();
        geo1.setType("Point");
        geo1.setCoordinates(Collections.singletonList(Arrays.asList(21.0148748892902, 52.2086170695684)));
        def1.setGeometry(geo1);

        Defibrillator.Properties prop1 = new Defibrillator.Properties();
        prop1.setDefibrillatorId("622");
        prop1.setLocationObjectName("Urząd Dzielnicy Mokotów m.st. Warszawy");
        prop1.setLocationStreet("Rakowiecka");
        prop1.setLocationBuilding("25/27");
        prop1.setLocationPostcode("02-517");
        prop1.setLocationCity("Warszawa");
        prop1.setDeviceAvailability("Ograniczona");
        prop1.setDeviceAccessDescription("Poniedziałek: 8:00-18:00; Wtorek-Piątek: 8:00-16:00 (Weryfikacja: 2026-05-15)");
        prop1.setDeviceLocation("Wewnątrz budynku");
        prop1.setLocationDescription("W głównym holu urzędu, na półpiętrze przy portierni.");
        prop1.setDevicePublicAccess("Publiczny");
        prop1.setDeviceManufacturer("Medtronic");
        prop1.setDeviceDescription("Urządzenie wyposażone w moduł powiadamiania służb ratunkowych CPR.");
        def1.setProperties(prop1);
        mockList.add(def1);

        // DEVICE 2: OLD TOWN SQUARE
        Defibrillator def2 = new Defibrillator();
        Defibrillator.Geometry geo2 = new Defibrillator.Geometry();
        geo2.setType("Point");
        geo2.setCoordinates(Collections.singletonList(Arrays.asList(21.0080, 52.2350)));
        def2.setGeometry(geo2);

        Defibrillator.Properties prop2 = new Defibrillator.Properties();
        prop2.setDefibrillatorId("999");
        prop2.setLocationObjectName("Stare Miasto - Punkt AED Kapsuła");
        prop2.setLocationStreet("Rynek Starego Miasta");
        prop2.setLocationBuilding("15");
        prop2.setLocationPostcode("00-272");
        prop2.setLocationCity("Warszawa");
        prop2.setDeviceAvailability("Całodobowy");
        prop2.setDeviceAccessDescription("Dostępny 24/7 przez cały rok (Zainstalowano: 2026-01-10)");
        prop2.setDeviceLocation("Na zewnątrz");
        prop2.setLocationDescription("Na zewnętrznej elewacji kamienicy, w zielonej, podgrzewanej skrzynce.");
        prop2.setDevicePublicAccess("Publiczny");
        prop2.setDeviceManufacturer("Philips");
        prop2.setDeviceDescription("Kapsuła zabezpieczona alarmem dźwiękowym przy otworciu.");
        def2.setProperties(prop2);
        mockList.add(def2);

        Runnable saveAndNotify = () -> {
            if (database != null) {
                List<AedEntity> entities = new ArrayList<>();
                for (Defibrillator def : mockList) {
                    AedEntity entity = AedEntity.fromDefibrillator(def);
                    if (entity != null) entities.add(entity);
                }
                try {
                    database.aedDao().insertAll(entities);
                } catch (Exception e) {
                    Log.e(TAG, "Error saving mock data to Room: " + e.getMessage());
                }
            }
            if (callback != null) {
                runOnMainOrSync(() -> callback.onSuccess(mockList));
            }
        };

        if (database != null) {
            databaseExecutor.execute(saveAndNotify);
        } else {
            saveAndNotify.run();
        }
    }
}
