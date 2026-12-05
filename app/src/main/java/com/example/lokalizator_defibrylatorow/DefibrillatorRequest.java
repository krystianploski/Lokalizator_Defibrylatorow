package com.example.lokalizator_defibrylatorow;

import com.google.gson.annotations.SerializedName;

/**
 * Model żądania dla zapytań wymagających id defibrylatora.
 */
public class DefibrillatorRequest {

    @SerializedName("defibrillator_id")
    private String defibrillatorId;

    /**
     * Konstruktor tworzący obiekt żądania dla wybranego ID defibrylatora.
     *
     * @param defibrillatorId unikalny identyfikator AED
     */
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