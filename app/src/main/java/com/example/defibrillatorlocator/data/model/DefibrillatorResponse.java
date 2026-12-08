package com.example.defibrillatorlocator.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Response model wrapping a list of {@link Defibrillator} objects in GeoJSON {@code features} field.
 */
public class DefibrillatorResponse {

    @SerializedName("features")
    private List<Defibrillator> result;

    public List<Defibrillator> getResult() {
        return result;
    }

    public void setResult(List<Defibrillator> result) {
        this.result = result;
    }
}