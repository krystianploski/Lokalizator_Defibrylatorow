package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.util.DistrictUtils;
import com.google.android.gms.maps.model.LatLng;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class DistrictUtilsTest {

    @Test
    public void testGetDistrictCenterKnownDistricts() {
        LatLng mokotow = DistrictUtils.getDistrictCenter("Mokotów");
        assertNotNull(mokotow);
        assertEquals(52.1939, mokotow.latitude, 0.001);
        assertEquals(21.0315, mokotow.longitude, 0.001);

        LatLng wola = DistrictUtils.getDistrictCenter("Wola");
        assertNotNull(wola);
        assertEquals(52.2361, wola.latitude, 0.001);
        assertEquals(20.9575, wola.longitude, 0.001);
    }

    @Test
    public void testGetDistrictCenterDefaultAndNull() {
        LatLng defaultCenter = DistrictUtils.getDistrictCenter(null);
        assertEquals(DistrictUtils.WARSAW_CENTER.latitude, defaultCenter.latitude, 0.0001);

        LatLng wholeCity = DistrictUtils.getDistrictCenter("Cała Warszawa");
        assertEquals(DistrictUtils.WARSAW_CENTER.latitude, wholeCity.latitude, 0.0001);
    }

    @Test
    public void testGetDistrictZoom() {
        assertEquals(13.0f, DistrictUtils.getDistrictZoom("Mokotów"), 0.01f);
        assertEquals(11.0f, DistrictUtils.getDistrictZoom("Cała Warszawa"), 0.01f);
        assertEquals(11.0f, DistrictUtils.getDistrictZoom(null), 0.01f);
    }

    @Test
    public void testFilterDefibrillatorsForDistrictCapsCount() {
        List<Defibrillator> list = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Defibrillator def = new Defibrillator();
            Defibrillator.Geometry geo = new Defibrillator.Geometry();
            geo.setType("Point");
            geo.setCoordinates(Collections.singletonList(Arrays.asList(21.0315 + (i * 0.0001), 52.1939 + (i * 0.0001))));
            def.setGeometry(geo);
            list.add(def);
        }

        List<Defibrillator> filtered = DistrictUtils.filterDefibrillatorsForDistrict(list, "Mokotów", 10);
        assertNotNull(filtered);
        assertEquals(10, filtered.size());
    }
}