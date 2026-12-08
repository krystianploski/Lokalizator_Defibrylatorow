package com.example.defibrillatorlocator.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Request model for queries requiring a defibrillator ID.
 */
public class DefibrillatorRequest {

    @SerializedName("defibrillator_id")
    private String defibrillatorId;

    public DefibrillatorRequest(String defibrillatorId) {
        this.defibrillatorId = defibrillatorId;
    }

    public String getDefibrillatorId() {
        return defibrillatorId;
    }

    public void setDefibrillatorId(String defibrillatorId) {
        this.defibrillatorId = defibrillatorId;
    }
}