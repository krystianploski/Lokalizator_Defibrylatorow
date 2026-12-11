package com.example.defibrillatorlocator.navigation;

import android.os.Bundle;

/**
 * Type-safe SafeArgs arguments wrapper for navigation to MapFragment.
 */
public class MapNavArgs {

    public static final String ARG_SELECTED_DISTRICT = "selectedDistrict";
    public static final String ARG_HAS_CUSTOM_CAMERA = "hasCustomCamera";
    public static final String ARG_CAMERA_LAT = "cameraLat";
    public static final String ARG_CAMERA_LNG = "cameraLng";
    public static final String ARG_CAMERA_ZOOM = "cameraZoom";

    private final String selectedDistrict;
    private final boolean hasCustomCamera;
    private final double cameraLat;
    private final double cameraLng;
    private final float cameraZoom;

    public MapNavArgs(String selectedDistrict, boolean hasCustomCamera, double cameraLat, double cameraLng, float cameraZoom) {
        this.selectedDistrict = selectedDistrict;
        this.hasCustomCamera = hasCustomCamera;
        this.cameraLat = cameraLat;
        this.cameraLng = cameraLng;
        this.cameraZoom = cameraZoom;
    }

    public static MapNavArgs fromBundle(Bundle bundle) {
        if (bundle == null) {
            return new MapNavArgs("Cała Warszawa", false, 52.237049, 21.017532, 11.0f);
        }
        String district = bundle.getString(ARG_SELECTED_DISTRICT, "Cała Warszawa");
        boolean hasCustom = bundle.getBoolean(ARG_HAS_CUSTOM_CAMERA, false);

        double lat = 52.237049;
        if (bundle.containsKey(ARG_CAMERA_LAT)) {
            Object val = bundle.get(ARG_CAMERA_LAT);
            if (val instanceof Number) {
                lat = ((Number) val).doubleValue();
            }
        }

        double lng = 21.017532;
        if (bundle.containsKey(ARG_CAMERA_LNG)) {
            Object val = bundle.get(ARG_CAMERA_LNG);
            if (val instanceof Number) {
                lng = ((Number) val).doubleValue();
            }
        }

        float zoom = 11.0f;
        if (bundle.containsKey(ARG_CAMERA_ZOOM)) {
            Object val = bundle.get(ARG_CAMERA_ZOOM);
            if (val instanceof Number) {
                zoom = ((Number) val).floatValue();
            }
        }

        return new MapNavArgs(district, hasCustom, lat, lng, zoom);
    }

    public Bundle toBundle() {
        Bundle bundle = new Bundle();
        bundle.putString(ARG_SELECTED_DISTRICT, selectedDistrict);
        bundle.putBoolean(ARG_HAS_CUSTOM_CAMERA, hasCustomCamera);
        bundle.putFloat(ARG_CAMERA_LAT, (float) cameraLat);
        bundle.putFloat(ARG_CAMERA_LNG, (float) cameraLng);
        bundle.putFloat(ARG_CAMERA_ZOOM, cameraZoom);
        return bundle;
    }

    public String getSelectedDistrict() {
        return selectedDistrict;
    }

    public boolean isHasCustomCamera() {
        return hasCustomCamera;
    }

    public double getCameraLat() {
        return cameraLat;
    }

    public double getCameraLng() {
        return cameraLng;
    }

    public float getCameraZoom() {
        return cameraZoom;
    }
}