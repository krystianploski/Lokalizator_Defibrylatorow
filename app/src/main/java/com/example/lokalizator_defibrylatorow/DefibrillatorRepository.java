package com.example.lokalizator_defibrylatorow;

import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repozytorium odpowiedzialne za zarządzanie źródłami danych defibrylatorów AED.
 * <p>
 * Odpowiada za pobieranie danych zdalnych z serwera Otwartych Danych Warszawy
 * oraz dostarczanie zapasowych danych demonstracyjnych (mock data) w przypadku braku połączenia.
 * </p>
 */
public class DefibrillatorRepository {

    private static final String TAG = "DefibrillatorRepo";

    /**
     * Interfejs zwrotny (callback) przekazujący wyniki asynchronicznego pobierania danych.
     */
    public interface OnDataReadyCallback {
        /**
         * Wywoływana w przypadku pomyślnego pobrania i sparsowania listy defibrylatorów.
         *
         * @param defibrillators lista pobranych obiektów {@link Defibrillator}
         */
        void onSuccess(List<Defibrillator> defibrillators);

        /**
         * Wywoływana w przypadku błędu sieciowego, autoryzacji lub serwera.
         *
         * @param errorMessage czytelny opis błędu
         */
        void onError(String errorMessage);
    }

    /**
     * Pobiera asynchronicznie pełną listę defibrylatorów AED z API Warszawy.
     *
     * @param token    klucz API / token JWT
     * @param callback obiekt nasłuchujący odpowiedzi
     */
    public void fetchAllDefibrillators(String token, final OnDataReadyCallback callback) {
        Log.d(TAG, "Rozpoczynam pobieranie danych AED z serwera Warszawy...");
        OtwarteDaneWarszawyAPI api = RetrofitClient.getApiService();

        Call<List<Defibrillator>> call = api.getDefibrillators(token);

        call.enqueue(new Callback<List<Defibrillator>>() {
            @Override
            public void onResponse(Call<List<Defibrillator>> call, Response<List<Defibrillator>> response) {
                Log.d(TAG, "Otrzymano odpowiedź z serwera. Kod HTTP: " + response.code());

                if (response.isSuccessful() && response.body() != null) {
                    List<Defibrillator> defibrillatorsList = response.body();
                    if (!defibrillatorsList.isEmpty()) {
                        callback.onSuccess(defibrillatorsList);
                    } else {
                        callback.onError("Lista obiektów w odpowiedzi jest pusta.");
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
                    callback.onError(errorBuilder.toString());
                }
            }

            @Override
            public void onFailure(Call<List<Defibrillator>> call, Throwable t) {
                Log.e(TAG, "Krytyczny błąd sieci!", t);
                callback.onError("Błąd sieci: " + t.getMessage());
            }
        });
    }

    /**
     * Generuje zestaw testowych (statycznych) danych defibrylatorów na potrzeby demonstracyjne lub trybu offline.
     *
     * @param callback obiekt nasłuchujący odpowiedzi
     */
    public void fetchMockData(OnDataReadyCallback callback) {
        List<Defibrillator> mockList = new ArrayList<>();

        // URZĄDZENIE 1: URZĄD DZIELNICY MOKOTÓW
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

        // URZĄDZENIE 2: RYNEK STAREGO MIASTA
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

        callback.onSuccess(mockList);
    }
}