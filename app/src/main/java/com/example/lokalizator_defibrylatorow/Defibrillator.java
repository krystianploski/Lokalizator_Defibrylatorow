package com.example.lokalizator_defibrylatorow;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Główny model danych DTO reprezentujący pojedynczy obiekt defibrylatora AED w formacie GeoJSON.
 */
public class Defibrillator {

    @SerializedName("geometry")
    private Geometry geometry;

    @SerializedName("properties")
    private Properties properties;

    /**
     * Zwraca dane przestrzenne / współrzędne defibrylatora.
     *
     * @return obiekt {@link Geometry}
     */
    public Geometry getGeometry() {
        return geometry;
    }

    /**
     * Ustawia dane przestrzenne defibrylatora.
     *
     * @param geometry obiekt {@link Geometry}
     */
    public void setGeometry(Geometry geometry) {
        this.geometry = geometry;
    }

    /**
     * Zwraca szczegółowe właściwości opisowe defibrylatora.
     *
     * @return obiekt {@link Properties}
     */
    public Properties getProperties() {
        return properties;
    }

    /**
     * Ustawia właściwości opisowe defibrylatora.
     *
     * @param properties obiekt {@link Properties}
     */
    public void setProperties(Properties properties) {
        this.properties = properties;
    }

    /**
     * Reprezentuje geometrię położenia urządzenia w standardzie GeoJSON.
     */
    public static class Geometry {
        @SerializedName("type")
        private String type;

        /**
         * Współrzędne geograficzne zagnieżdżone w strukturze podwójnej listy {@code [[longitude, latitude]]}.
         */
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
     * Szczegółowe właściwości opisowe urządzenia AED (adres, dostępność, opis).
     */
    public static class Properties {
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