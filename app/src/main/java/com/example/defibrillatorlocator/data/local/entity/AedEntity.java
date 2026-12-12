package com.example.defibrillatorlocator.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.defibrillatorlocator.data.model.Defibrillator;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Room Entity representing an AED location stored in local database cache.
 */
@Entity(tableName = "aed_locations")
public class AedEntity {

    @PrimaryKey
    @NonNull
    private String defibrillatorId;

    private String locationObjectName;
    private String locationStreet;
    private String locationBuilding;
    private String locationPostcode;
    private String locationCity;
    private String deviceAvailability;
    private String deviceAccessDescription;
    private String deviceLocation;
    private String locationDescription;
    private String devicePublicAccess;
    private String deviceManufacturer;
    private String deviceDescription;

    private double latitude;
    private double longitude;

    private boolean isFavorite;

    public AedEntity() {
        this.defibrillatorId = "";
    }

    @NonNull
    public String getDefibrillatorId() {
        return defibrillatorId;
    }

    public void setDefibrillatorId(@NonNull String defibrillatorId) {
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

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public static AedEntity fromDefibrillator(Defibrillator def) {
        if (def == null) return null;
        AedEntity entity = new AedEntity();

        if (def.getProperties() != null) {
            Defibrillator.Properties props = def.getProperties();
            String id = props.getDefibrillatorId();
            if (id == null || id.trim().isEmpty()) {
                id = "AED_" + Math.abs(def.hashCode());
            }
            entity.setDefibrillatorId(id);
            entity.setLocationObjectName(props.getLocationObjectName());
            entity.setLocationStreet(props.getLocationStreet());
            entity.setLocationBuilding(props.getLocationBuilding());
            entity.setLocationPostcode(props.getLocationPostcode());
            entity.setLocationCity(props.getLocationCity());
            entity.setDeviceAvailability(props.getDeviceAvailability());
            entity.setDeviceAccessDescription(props.getDeviceAccessDescription());
            entity.setDeviceLocation(props.getDeviceLocation());
            entity.setLocationDescription(props.getLocationDescription());
            entity.setDevicePublicAccess(props.getDevicePublicAccess());
            entity.setDeviceManufacturer(props.getDeviceManufacturer());
            entity.setDeviceDescription(props.getDeviceDescription());
        } else {
            entity.setDefibrillatorId("AED_" + Math.abs(def.hashCode()));
        }

        if (def.getGeometry() != null && def.getGeometry().getCoordinates() != null && !def.getGeometry().getCoordinates().isEmpty()) {
            List<Double> coords = def.getGeometry().getCoordinates().get(0);
            if (coords != null && coords.size() >= 2) {
                entity.setLongitude(coords.get(0));
                entity.setLatitude(coords.get(1));
            }
        }

        entity.setFavorite(def.isFavorite());
        return entity;
    }

    public Defibrillator toDefibrillator() {
        Defibrillator def = new Defibrillator();

        Defibrillator.Geometry geo = new Defibrillator.Geometry();
        geo.setType("Point");
        geo.setCoordinates(Collections.singletonList(Arrays.asList(longitude, latitude)));
        def.setGeometry(geo);

        Defibrillator.Properties prop = new Defibrillator.Properties();
        prop.setDefibrillatorId(defibrillatorId);
        prop.setLocationObjectName(locationObjectName);
        prop.setLocationStreet(locationStreet);
        prop.setLocationBuilding(locationBuilding);
        prop.setLocationPostcode(locationPostcode);
        prop.setLocationCity(locationCity);
        prop.setDeviceAvailability(deviceAvailability);
        prop.setDeviceAccessDescription(deviceAccessDescription);
        prop.setDeviceLocation(deviceLocation);
        prop.setLocationDescription(locationDescription);
        prop.setDevicePublicAccess(devicePublicAccess);
        prop.setDeviceManufacturer(deviceManufacturer);
        prop.setDeviceDescription(deviceDescription);
        def.setProperties(prop);

        def.setFavorite(isFavorite);
        return def;
    }
}
