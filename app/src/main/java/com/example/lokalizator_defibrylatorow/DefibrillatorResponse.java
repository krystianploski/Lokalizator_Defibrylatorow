package com.example.lokalizator_defibrylatorow;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Model odpowiedzi opcjonalnie pakujący listę obiektów {@link Defibrillator} w pole GeoJSON {@code features}.
 */
public class DefibrillatorResponse {

    @SerializedName("features")
    private List<Defibrillator> result;

    /**
     * Zwraca listę obiektów defibrylatorów.
     *
     * @return lista {@link Defibrillator}
     */
    public List<Defibrillator> getResult() {
        return result;
    }

    /**
     * Ustawia listę obiektów defibrylatorów.
     *
     * @param result lista {@link Defibrillator}
     */
    public void setResult(List<Defibrillator> result) {
        this.result = result;
    }
}