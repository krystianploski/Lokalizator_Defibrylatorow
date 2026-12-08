package com.example.defibrillatorlocator.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * DTO model representing a single GeoJSON Feature structure.
 */
public class AedFeature {

    @SerializedName("geometry")
    public Geometry geometry;

    @SerializedName("properties")
    public Properties properties;

    public static class Geometry {
        @SerializedName("coordinates")
        public List<List<Double>> coordinates;
    }

    public static class Properties {
        @SerializedName("defibrillator_id")
        public String defibrillatorId;

        @SerializedName("location_city")
        public String city;

        @SerializedName("location_street")
        public String street;

        @SerializedName("location_description")
        public String description;
    }
}