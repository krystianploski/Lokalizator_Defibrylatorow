package com.example.defibrillatorlocator.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Helper request model for queries with a specific AED ID.
 */
public class AedRequest {

    @SerializedName("defibrillator_id")
    public String defibrillatorId;

    public AedRequest(String defibrillatorId) {
        this.defibrillatorId = defibrillatorId;
    }
}