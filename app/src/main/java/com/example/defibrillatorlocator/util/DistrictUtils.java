package com.example.defibrillatorlocator.util;

import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.google.android.gms.maps.model.LatLng;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Utility class providing Warsaw district coordinates, zoom levels, and marker filtering.
 */
public class DistrictUtils {

    public static final LatLng WARSAW_CENTER = new LatLng(52.237049, 21.017532);

    /**
     * Returns target LatLng center coordinates for a given Warsaw district name.
     */
    public static LatLng getDistrictCenter(String district) {
        if (district == null) {
            return WARSAW_CENTER;
        }

        switch (district.trim()) {
            case "Bemowo":
                return new LatLng(52.2546, 20.9084);
            case "Białołęka":
                return new LatLng(52.3344, 20.9872);
            case "Bielany":
                return new LatLng(52.2898, 20.9358);
            case "Mokotów":
                return new LatLng(52.1939, 21.0315);
            case "Ochota":
                return new LatLng(52.2206, 20.9734);
            case "Praga-Północ":
                return new LatLng(52.2551, 21.0368);
            case "Praga-Południe":
                return new LatLng(52.2393, 21.0845);
            case "Rembertów":
                return new LatLng(52.2587, 21.1638);
            case "Śródmieście":
                return new LatLng(52.2319, 21.0067);
            case "Targówek":
                return new LatLng(52.2910, 21.0485);
            case "Ursus":
                return new LatLng(52.1976, 20.8833);
            case "Ursynów":
                return new LatLng(52.1485, 21.0453);
            case "Wawer":
                return new LatLng(52.1960, 21.1777);
            case "Wesoła":
                return new LatLng(52.2548, 21.2238);
            case "Wilanów":
                return new LatLng(52.1657, 21.0909);
            case "Włochy":
                return new LatLng(52.1884, 20.9485);
            case "Wola":
                return new LatLng(52.2361, 20.9575);
            case "Żoliborz":
                return new LatLng(52.2685, 20.9822);
            case "Cała Warszawa":
            default:
                return WARSAW_CENTER;
        }
    }

    /**
     * Returns standard camera zoom level for a given Warsaw district name.
     */
    public static float getDistrictZoom(String district) {
        if (district == null || district.equals("Cała Warszawa") || district.equals("Wybierz dzielnicę...")) {
            return 11.0f;
        }
        return 13.0f;
    }

    /**
     * Filters AED items for map preview based on district and caps result count
     * to avoid UI rendering stutter.
     */
    public static List<Defibrillator> filterDefibrillatorsForDistrict(List<Defibrillator> all, String district, int maxCount) {
        if (all == null || all.isEmpty()) {
            return Collections.emptyList();
        }

        int limit = maxCount <= 0 ? 20 : maxCount;

        LatLng targetCenter = getDistrictCenter(district);
        boolean isWholeCity = district == null || district.equals("Cała Warszawa") || district.equals("Wybierz dzielnicę...");

        List<DefibrillatorWithDistance> items = new ArrayList<>();

        for (Defibrillator def : all) {
            if (def == null || def.getGeometry() == null ||
                    def.getGeometry().getCoordinates() == null ||
                    def.getGeometry().getCoordinates().isEmpty()) {
                continue;
            }

            List<Double> coords = def.getGeometry().getCoordinates().get(0);
            if (coords != null && coords.size() >= 2) {
                double lon = coords.get(0);
                double lat = coords.get(1);

                double distance = calculateDistanceKm(targetCenter.latitude, targetCenter.longitude, lat, lon);

                // If specific district selected, include markers within 6.0 km of center
                if (isWholeCity || distance <= 6.0) {
                    items.add(new DefibrillatorWithDistance(def, distance));
                }
            }
        }

        // Sort items by distance from center
        items.sort(Comparator.comparingDouble(o -> o.distance));

        List<Defibrillator> result = new ArrayList<>();
        int count = Math.min(items.size(), limit);
        for (int index = 0; index < count; index++) {
            result.add(items.get(index).defibrillator);
        }

        return result;
    }

    private static double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6371 * c; // Earth radius in km
    }

    private static class DefibrillatorWithDistance {
        final Defibrillator defibrillator;
        final double distance;

        DefibrillatorWithDistance(Defibrillator defibrillator, double distance) {
            this.defibrillator = defibrillator;
            this.distance = distance;
        }
    }
}