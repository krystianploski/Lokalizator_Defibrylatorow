package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.model.AedFeature;
import com.example.defibrillatorlocator.data.model.AedRequest;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.model.DefibrillatorRequest;
import com.example.defibrillatorlocator.data.model.DefibrillatorResponse;
import com.example.defibrillatorlocator.navigation.DetailsNavArgs;
import com.example.defibrillatorlocator.navigation.MapNavArgs;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class NavArgsAndModelsTest {

    @Test
    public void testDetailsNavArgs() {
        Defibrillator def = new Defibrillator();
        Defibrillator.Properties props = new Defibrillator.Properties();
        props.setDefibrillatorId("AED_99");
        def.setProperties(props);

        DetailsNavArgs args = new DetailsNavArgs(def);
        assertEquals(def, args.getDefibrillator());

        DetailsNavArgs nullArgs = DetailsNavArgs.fromBundle(null);
        assertNull(nullArgs.getDefibrillator());
    }

    @Test
    public void testMapNavArgsDefaults() {
        MapNavArgs nullArgs = MapNavArgs.fromBundle(null);
        assertEquals("Cała Warszawa", nullArgs.getSelectedDistrict());
        assertFalse(nullArgs.isHasCustomCamera());
        assertEquals(52.237049, nullArgs.getCameraLat(), 0.0001);
        assertEquals(21.017532, nullArgs.getCameraLng(), 0.0001);
        assertEquals(11.0f, nullArgs.getCameraZoom(), 0.0001f);
    }

    @Test
    public void testMapNavArgsConstructor() {
        MapNavArgs args = new MapNavArgs("Mokotów", true, 52.1939, 21.0315, 13.0f);
        assertEquals("Mokotów", args.getSelectedDistrict());
        assertTrue(args.isHasCustomCamera());
        assertEquals(52.1939, args.getCameraLat(), 0.0001);
        assertEquals(21.0315, args.getCameraLng(), 0.0001);
        assertEquals(13.0f, args.getCameraZoom(), 0.0001f);
    }

    @Test
    public void testDefibrillatorResponseAndRequests() {
        Defibrillator def = new Defibrillator();
        DefibrillatorResponse response = new DefibrillatorResponse();
        response.setResult(Collections.singletonList(def));

        assertNotNull(response.getResult());
        assertEquals(1, response.getResult().size());
        assertEquals(def, response.getResult().get(0));

        DefibrillatorRequest defReq = new DefibrillatorRequest("123");
        assertEquals("123", defReq.getDefibrillatorId());
        defReq.setDefibrillatorId("456");
        assertEquals("456", defReq.getDefibrillatorId());

        AedRequest aedReq = new AedRequest("789");
        assertEquals("789", aedReq.defibrillatorId);

        AedFeature feature = new AedFeature();
        feature.properties = new AedFeature.Properties();
        feature.properties.defibrillatorId = "AED_1";
        feature.properties.city = "Warszawa";
        feature.properties.street = "Marszałkowska";
        feature.properties.description = "Opis";

        assertEquals("AED_1", feature.properties.defibrillatorId);
        assertEquals("Warszawa", feature.properties.city);
        assertEquals("Marszałkowska", feature.properties.street);
        assertEquals("Opis", feature.properties.description);
    }
}
