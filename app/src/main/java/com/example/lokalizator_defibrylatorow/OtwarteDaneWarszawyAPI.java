package com.example.lokalizator_defibrylatorow;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Header;
import retrofit2.http.POST;

/**
 * Interfejs Retrofit definiujący punkty końcowe (endpoints) API Otwartych Danych Warszawy.
 */
public interface OtwarteDaneWarszawyAPI {

    /**
     * Pobiera pełną listę zarejestrowanych defibrylatorów AED z serwisu m.st. Warszawy.
     *
     * @param token klucz autoryzacyjny/token JWT weryfikowany w nagłówku {@code Authorization}
     * @return obiekt {@link Call} opakowujący listę obiektów {@link Defibrillator}
     */
    @POST("api/action/get_scb_lokalizacja_defibrylatorow")
    Call<List<Defibrillator>> getDefibrillators(
            @Header("Authorization") String token
    );
}