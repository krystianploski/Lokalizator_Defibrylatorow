package com.example.defibrillatorlocator.data.repository;

import android.util.Log;

import com.example.defibrillatorlocator.data.api.RetrofitClient;
import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.model.Defibrillator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repository responsible for managing AED defibrillator data sources, caching, and queued notifications.
 */
public class DefibrillatorRepository {

    private static final String TAG = "DefibrillatorRepo";
    private static DefibrillatorRepository instance;

    private List<Defibrillator> cachedDefibrillators;
    private String pendingToastMessage;
    private boolean isFetching = false;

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
     * Asynchronously fetches the full list of AED defibrillators from Warsaw API.
     *
     * @param token    API key / token
     * @param callback response listener
     */
    public void fetchAllDefibrillators(String token, final OnDataReadyCallback callback) {
        if (hasCachedData()) {
            Log.d(TAG, "Returning cached AED data (" + cachedDefibrillators.size() + " items)");
            if (callback != null) {
                callback.onSuccess(cachedDefibrillators);
            }
            return;
        }

        if (isFetching) {
            Log.d(TAG, "Fetch already in progress...");
            return;
        }

        isFetching = true;
        Log.d(TAG, "Fetching AED data from Warsaw server...");
        WarsawOpenDataApi api = RetrofitClient.getApiService();

        Call<List<Defibrillator>> call = api.getDefibrillators(token);

        call.enqueue(new Callback<List<Defibrillator>>() {
            @Override
            public void onResponse(Call<List<Defibrillator>> call, Response<List<Defibrillator>> response) {
                isFetching = false;
                Log.d(TAG, "Server response received. HTTP Code: " + response.code());

                if (response.isSuccessful() && response.body() != null) {
                    List<Defibrillator> defibrillatorsList = response.body();
                    if (!defibrillatorsList.isEmpty()) {
                        cachedDefibrillators = defibrillatorsList;
                        setPendingToastMessage("Pomyślnie załadowano " + defibrillatorsList.size() + " urządzeń z API");
                        if (callback != null) {
                            callback.onSuccess(defibrillatorsList);
                        }
                    } else {
                        handleError("Lista obiektów w odpowiedzi jest pusta.", callback);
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
                    handleError(errorBuilder.toString(), callback);
                }
            }

            @Override
            public void onFailure(Call<List<Defibrillator>> call, Throwable t) {
                isFetching = false;
                Log.e(TAG, "Network error!", t);
                handleError("Błąd sieci: " + t.getMessage(), callback);
            }
        });
    }

    private void handleError(String errorMessage, OnDataReadyCallback callback) {
        Log.e(TAG, "Data fetching error: " + errorMessage);
        if (!hasCachedData()) {
            fetchMockData(new OnDataReadyCallback() {
                @Override
                public void onSuccess(List<Defibrillator> mockDefibrillators) {
                    cachedDefibrillators = mockDefibrillators;
                    setPendingToastMessage("Błąd API Warszawy. Załadowano dane zastępcze (" + mockDefibrillators.size() + " AED)");
                    if (callback != null) {
                        callback.onSuccess(mockDefibrillators);
                    }
                }

                @Override
                public void onError(String error) {
                    setPendingToastMessage("Błąd połączenia: " + errorMessage);
                    if (callback != null) {
                        callback.onError(errorMessage);
                    }
                }
            });
        } else {
            setPendingToastMessage("Błąd API Warszawy. Ponawiam...");
            if (callback != null) {
                callback.onError(errorMessage);
            }
        }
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

        if (callback != null) {
            callback.onSuccess(mockList);
        }
    }
}