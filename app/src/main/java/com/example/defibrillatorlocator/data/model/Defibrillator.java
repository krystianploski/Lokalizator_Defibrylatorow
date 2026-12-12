package com.example.defibrillatorlocator.data.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.List;

/**
 * Main Data Transfer Object (DTO) model representing a single AED defibrillator object in GeoJSON format.
 */
public class Defibrillator implements Serializable {

    private static final long serialVersionUID = 1L;

    @SerializedName("geometry")
    private Geometry geometry;

    @SerializedName("properties")
    private Properties properties;

    private boolean isFavorite = false;

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public Geometry getGeometry() {
        return geometry;
    }

    public void setGeometry(Geometry geometry) {
        this.geometry = geometry;
    }

    public Properties getProperties() {
        return properties;
    }

    public void setProperties(Properties properties) {
        this.properties = properties;
    }

    /**
     * Represents the spatial geometry of the device location in GeoJSON standard.
     */
    public static class Geometry implements Serializable {
        private static final long serialVersionUID = 1L;

        @SerializedName("type")
        private String type;

        @SerializedName("coordinates")
        private List<List<Double>> coordinates;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<List<Double>> getCoordinates() {
            return coordinates;
        }

        public void setCoordinates(List<List<Double>> coordinates) {
            this.coordinates = coordinates;
        }
    }

    /**
     * Detailed descriptive properties of the AED device (address, availability, description).
     */
    public static class Properties implements Serializable {
        private static final long serialVersionUID = 1L;

        @SerializedName("defibrillator_id")
        private String defibrillatorId;

        @SerializedName("location_object_name")
        private String locationObjectName;

        @SerializedName("location_street")
        private String locationStreet;

        @SerializedName("location_building")
        private String locationBuilding;

        @SerializedName("location_postcode")
        private String locationPostcode;

        @SerializedName("location_city")
        private String locationCity;

        @SerializedName("device_availability")
        private String deviceAvailability;

        @SerializedName("device_access_description")
        private String deviceAccessDescription;

        @SerializedName("device_location")
        private String deviceLocation;

        @SerializedName("location_description")
        private String locationDescription;

        @SerializedName("device_public_access")
        private String devicePublicAccess;

        @SerializedName("device_manufacturer")
        private String deviceManufacturer;

        @SerializedName("device_description")
        private String deviceDescription;

        public String getDefibrillatorId() {
            return defibrillatorId;
        }

        public void setDefibrillatorId(String defibrillatorId) {
            this.defibrillatorId = defibrillatorId;
        }

        public String getLocationObjectName() {
            return locationObjectName;
        }

        public void setLocationObjectName(String locationObjectName) {
            this.locationObjectName = locationObjectName;
        }

        public String getLocationStreet() {
            return locationStreet;
        }

        public void setLocationStreet(String locationStreet) {
            this.locationStreet = locationStreet;
        }

        public String getLocationBuilding() {
            return locationBuilding;
        }

        public void setLocationBuilding(String locationBuilding) {
            this.locationBuilding = locationBuilding;
        }

        public String getLocationPostcode() {
            return locationPostcode;
        }

        public void setLocationPostcode(String locationPostcode) {
            this.locationPostcode = locationPostcode;
        }

        public String getLocationCity() {
            return locationCity;
        }

        public void setLocationCity(String locationCity) {
            this.locationCity = locationCity;
        }

        public String getDeviceAvailability() {
            return deviceAvailability;
        }

        public void setDeviceAvailability(String deviceAvailability) {
            this.deviceAvailability = deviceAvailability;
        }

        public String getDeviceAccessDescription() {
            return deviceAccessDescription;
        }

        public void setDeviceAccessDescription(String deviceAccessDescription) {
            this.deviceAccessDescription = deviceAccessDescription;
        }

        public String getDeviceLocation() {
            return deviceLocation;
        }

        public void setDeviceLocation(String deviceLocation) {
            this.deviceLocation = deviceLocation;
        }

        public String getLocationDescription() {
            return locationDescription;
        }

        public void setLocationDescription(String locationDescription) {
            this.locationDescription = locationDescription;
        }

        public String getDevicePublicAccess() {
            return devicePublicAccess;
        }

        public void setDevicePublicAccess(String devicePublicAccess) {
            this.devicePublicAccess = devicePublicAccess;
        }

        public String getDeviceManufacturer() {
            return deviceManufacturer;
        }

        public void setDeviceManufacturer(String deviceManufacturer) {
            this.deviceManufacturer = deviceManufacturer;
        }

        public String getDeviceDescription() {
            return deviceDescription;
        }

        public void setDeviceDescription(String deviceDescription) {
            this.deviceDescription = deviceDescription;
        }
    }
}