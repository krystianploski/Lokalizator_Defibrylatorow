package com.example.defibrillatorlocator.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.defibrillatorlocator.data.api.NetworkErrorHandler;
import com.example.defibrillatorlocator.data.api.RetrofitClient;
import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.local.database.AppDatabase;
import com.example.defibrillatorlocator.data.local.entity.AedEntity;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.util.Resource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repository acting as the single source of truth for AED defibrillator data,
 * managing Retrofit network communication, Room database caching, mock fallback,
 * favorite status persistence, and standardized {@link Resource} state emitting.
 */
@Singleton
public class DefibrillatorRepository {

    private static final String TAG = "DefibrillatorRepo";
    private static volatile DefibrillatorRepository instance;

    private final WarsawOpenDataApi api;
    private AedDao aedDao;

    private List<Defibrillator> cachedDefibrillators;
    private String pendingToastMessage;
    private boolean isFetching = false;

    private final List<OnResourceReadyCallback> pendingResourceCallbacks = new ArrayList<>();

    private AppDatabase database;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private Handler mainHandler;

    public interface OnResourceReadyCallback {
        void onResourceReady(Resource<List<Defibrillator>> resource);
    }

    public interface OnDataReadyCallback {
        void onSuccess(List<Defibrillator> defibrillators);
        void onError(String errorMessage);
    }

    @Inject
    public DefibrillatorRepository(WarsawOpenDataApi api, AedDao aedDao) {
        this.api = api;
        this.aedDao = aedDao;
        synchronized (DefibrillatorRepository.class) {
            instance = this;
        }
        if (this.aedDao != null) {
            loadInitialDataFromRoom();
        }
    }

    public DefibrillatorRepository() {
        this(RetrofitClient.getApiService(), null);
    }

    public static synchronized DefibrillatorRepository getInstance() {
        if (instance == null) {
            instance = new DefibrillatorRepository();
        }
        return instance;
    }

    public static synchronized DefibrillatorRepository getInstance(WarsawOpenDataApi api, AedDao aedDao) {
        instance = new DefibrillatorRepository(api, aedDao);
        return instance;
    }

    private AedDao getDao() {
        if (aedDao != null) {
            return aedDao;
        }
        if (database != null) {
            return database.aedDao();
        }
        return null;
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
        if (context != null && getDao() == null) {
            database = AppDatabase.getInstance(context.getApplicationContext());
            aedDao = database.aedDao();
            loadInitialDataFromRoom();
        }
    }

    private void loadInitialDataFromRoom() {
        AedDao dao = getDao();
        if (dao != null && (cachedDefibrillators == null || cachedDefibrillators.isEmpty())) {
            databaseExecutor.execute(() -> {
                try {
                    List<AedEntity> offlineEntities = dao.getAllAedsSync();
                    if (offlineEntities != null && !offlineEntities.isEmpty()) {
                        List<Defibrillator> offlineList = new ArrayList<>();
                        for (AedEntity entity : offlineEntities) {
                            Defibrillator def = entity.toDefibrillator();
                            if (def != null) {
                                offlineList.add(def);
                            }
                        }
                        synchronized (DefibrillatorRepository.this) {
                            if (cachedDefibrillators == null || cachedDefibrillators.isEmpty()) {
                                cachedDefibrillators = offlineList;
                                Log.d(TAG, "Loaded " + offlineList.size() + " AED locations from Room database at app start.");
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading initial data from Room: " + e.getMessage());
                }
            });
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
     * Fetches defibrillators using {@link Resource} wrapper callback.
     *
     * @param token    authorization token
     * @param callback resource listener
     */
    public synchronized void fetchAllDefibrillators(String token, final OnResourceReadyCallback callback) {
        if (hasCachedData()) {
            Log.d(TAG, "Returning cached AED data (" + cachedDefibrillators.size() + " items)");
            if (callback != null) {
                callback.onResourceReady(Resource.success(cachedDefibrillators));
            }
            return;
        }

        if (callback != null) {
            pendingResourceCallbacks.add(callback);
        }

        if (isFetching) {
            Log.d(TAG, "Fetch already in progress. Listener registered.");
            return;
        }

        isFetching = true;
        notifyCallbacks(Resource.loading(cachedDefibrillators));

        Log.d(TAG, "Fetching AED data from Warsaw server via Retrofit...");
        WarsawOpenDataApi currentApi = api != null ? api : RetrofitClient.getApiService();

        Call<List<Defibrillator>> call = currentApi.getDefibrillators(token);

        call.enqueue(new Callback<List<Defibrillator>>() {
            @Override
            public void onResponse(@NonNull Call<List<Defibrillator>> call, @NonNull Response<List<Defibrillator>> response) {
                Log.d(TAG, "Server response received. HTTP Code: " + response.code());

                if (response.isSuccessful() && response.body() != null) {
                    List<Defibrillator> defibrillatorsList = response.body();
                    if (!defibrillatorsList.isEmpty()) {
                        saveNetworkDataToRoomAndCache(defibrillatorsList);
                    } else {
                        handleFetchError("Lista obiektów w odpowiedzi API jest pusta.", Resource.ErrorType.SERVER_ERROR, null);
                    }
                } else {
                    NetworkErrorHandler.Details errorDetails = NetworkErrorHandler.analyzeHttpResponse(
                            response.code(), response.errorBody(), response.headers());
                    handleFetchError(errorDetails.message, errorDetails.errorType, null);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Defibrillator>> call, @NonNull Throwable t) {
                Log.e(TAG, "Network call failed!", t);
                NetworkErrorHandler.Details errorDetails = NetworkErrorHandler.analyzeThrowable(t);
                handleFetchError(errorDetails.message, errorDetails.errorType, t);
            }
        });
    }

    /**
     * Legacy overload for backward compatibility with existing listeners.
     */
    public synchronized void fetchAllDefibrillators(String token, final OnDataReadyCallback callback) {
        fetchAllDefibrillators(token, resource -> {
            if (callback == null) return;
            if (resource.getData() != null && !resource.getData().isEmpty()) {
                callback.onSuccess(resource.getData());
            } else if (resource.isError()) {
                callback.onError(resource.getMessage() != null ? resource.getMessage() : "Błąd pobierania danych");
            } else if (resource.isSuccess()) {
                callback.onSuccess(resource.getData());
            }
        });
    }

    private synchronized void notifyCallbacks(Resource<List<Defibrillator>> resource) {
        if (!resource.isLoading()) {
            isFetching = false;
        }
        List<OnResourceReadyCallback> callbacksToNotify = new ArrayList<>(pendingResourceCallbacks);
        if (!resource.isLoading()) {
            pendingResourceCallbacks.clear();
        }
        runOnMainOrSync(() -> {
            for (OnResourceReadyCallback cb : callbacksToNotify) {
                if (cb != null) {
                    cb.onResourceReady(resource);
                }
            }
        });
    }

    private void saveNetworkDataToRoomAndCache(List<Defibrillator> networkList) {
        Runnable processTask = () -> {
            Set<String> favoriteIds = new HashSet<>();
            AedDao dao = getDao();
            if (dao != null) {
                try {
                    List<String> favList = dao.getFavoriteIdsSync();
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

            if (dao != null && !entitiesToSave.isEmpty()) {
                try {
                    dao.insertAll(entitiesToSave);
                } catch (Exception e) {
                    Log.e(TAG, "Error saving network data to Room database: " + e.getMessage());
                }
            }

            cachedDefibrillators = networkList;
            String msg = "Pomyślnie załadowano " + networkList.size() + " urządzeń z API";
            setPendingToastMessage(msg);
            notifyCallbacks(Resource.success(cachedDefibrillators, msg));
        };

        if (getDao() != null) {
            databaseExecutor.execute(processTask);
        } else {
            processTask.run();
        }
    }

    private void handleFetchError(String errorMessage, Resource.ErrorType errorType, @Nullable Throwable cause) {
        Log.e(TAG, "Data fetching error: " + errorMessage + " (Type: " + errorType + ")");
        AedDao dao = getDao();

        if (dao != null) {
            databaseExecutor.execute(() -> {
                List<AedEntity> offlineEntities = null;
                try {
                    offlineEntities = dao.getAllAedsSync();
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
                    String offlineMsg = "Brak połączenia z API (" + errorMessage + "). Załadowano " + offlineList.size() + " urządzeń z pamięci offline.";
                    setPendingToastMessage(offlineMsg);
                    notifyCallbacks(Resource.error(offlineMsg, cachedDefibrillators, errorType, cause));
                } else {
                    runOnMainOrSync(() -> loadMockDataFallback(errorMessage, errorType, cause));
                }
            });
        } else {
            loadMockDataFallback(errorMessage, errorType, cause);
        }
    }

    private void loadMockDataFallback(String errorMessage, Resource.ErrorType errorType, @Nullable Throwable cause) {
        if (!hasCachedData()) {
            fetchMockData(new OnDataReadyCallback() {
                @Override
                public void onSuccess(List<Defibrillator> mockDefibrillators) {
                    cachedDefibrillators = mockDefibrillators;
                    String mockMsg = "Błąd API Warszawy (" + errorMessage + "). Załadowano dane zastępcze (" + mockDefibrillators.size() + " AED)";
                    setPendingToastMessage(mockMsg);
                    notifyCallbacks(Resource.error(mockMsg, cachedDefibrillators, errorType, cause));
                }

                @Override
                public void onError(String error) {
                    setPendingToastMessage("Błąd połączenia: " + errorMessage);
                    notifyCallbacks(Resource.error(errorMessage, errorType, cause));
                }
            });
        } else {
            setPendingToastMessage("Błąd API Warszawy. Ponawiam...");
            notifyCallbacks(Resource.error(errorMessage, cachedDefibrillators, errorType, cause));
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
            AedDao dao = getDao();
            Runnable saveTask = () -> {
                if (dao != null) {
                    try {
                        dao.updateFavoriteStatus(finalId, isFavorite);
                    } catch (Exception e) {
                        Log.e(TAG, "Error updating favorite status in Room: " + e.getMessage());
                    }
                }
                if (onComplete != null) {
                    runOnMainOrSync(onComplete);
                }
            };

            if (dao != null) {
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

        AedDao dao = getDao();
        Runnable saveAndNotify = () -> {
            if (dao != null) {
                List<AedEntity> entities = new ArrayList<>();
                for (Defibrillator def : mockList) {
                    AedEntity entity = AedEntity.fromDefibrillator(def);
                    if (entity != null) entities.add(entity);
                }
                try {
                    dao.insertAll(entities);
                } catch (Exception e) {
                    Log.e(TAG, "Error saving mock data to Room: " + e.getMessage());
                }
            }
            if (callback != null) {
                runOnMainOrSync(() -> callback.onSuccess(mockList));
            }
        };

        if (dao != null) {
            databaseExecutor.execute(saveAndNotify);
        } else {
            saveAndNotify.run();
        }
    }
}
