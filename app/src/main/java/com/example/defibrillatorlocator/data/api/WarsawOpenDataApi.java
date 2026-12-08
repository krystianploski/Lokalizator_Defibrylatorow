package com.example.defibrillatorlocator.data.api;

import com.example.defibrillatorlocator.data.model.Defibrillator;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Header;
import retrofit2.http.POST;

/**
 * Retrofit interface defining endpoints for Warsaw Open Data API.
 */
public interface WarsawOpenDataApi {

    /**
     * Fetches the full list of registered AED defibrillators from Warsaw Open Data service.
     *
     * @param token authorization token passed in {@code Authorization} header
     * @return a {@link Call} wrapping a list of {@link Defibrillator} objects
     */
    @POST("api/action/get_scb_lokalizacja_defibrylatorow")
    Call<List<Defibrillator>> getDefibrillators(
            @Header("Authorization") String token
    );
}