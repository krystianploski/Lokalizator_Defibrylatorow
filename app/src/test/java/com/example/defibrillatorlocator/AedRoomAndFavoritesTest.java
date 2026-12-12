package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.local.entity.AedEntity;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.ui.map.MainViewModel;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class AedRoomAndFavoritesTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private DefibrillatorRepository repository;
    private MainViewModel viewModel;

    @Before
    public void setUp() {
        repository = DefibrillatorRepository.getInstance();
        viewModel = new MainViewModel(repository);
    }

    @Test
    public void testDefibrillatorFavoriteFlag() {
        Defibrillator def = new Defibrillator();
        assertFalse(def.isFavorite());

        def.setFavorite(true);
        assertTrue(def.isFavorite());

        def.setFavorite(false);
        assertFalse(def.isFavorite());
    }

    @Test
    public void testAedEntityConversion() {
        Defibrillator def = new Defibrillator();
        Defibrillator.Geometry geo = new Defibrillator.Geometry();
        geo.setType("Point");
        geo.setCoordinates(Collections.singletonList(Arrays.asList(21.0148, 52.2086)));
        def.setGeometry(geo);

        Defibrillator.Properties prop = new Defibrillator.Properties();
        prop.setDefibrillatorId("101");
        prop.setLocationObjectName("Test Location");
        prop.setLocationStreet("Marszałkowska");
        prop.setLocationBuilding("1");
        prop.setLocationPostcode("00-001");
        prop.setLocationCity("Warszawa");
        prop.setDeviceAvailability("Całodobowy");
        def.setProperties(prop);
        def.setFavorite(true);

        AedEntity entity = AedEntity.fromDefibrillator(def);
        assertNotNull(entity);
        assertEquals("101", entity.getDefibrillatorId());
        assertEquals("Test Location", entity.getLocationObjectName());
        assertEquals("Marszałkowska", entity.getLocationStreet());
        assertEquals(52.2086, entity.getLatitude(), 0.0001);
        assertEquals(21.0148, entity.getLongitude(), 0.0001);
        assertTrue(entity.isFavorite());

        Defibrillator convertedBack = entity.toDefibrillator();
        assertNotNull(convertedBack);
        assertNotNull(convertedBack.getProperties());
        assertEquals("101", convertedBack.getProperties().getDefibrillatorId());
        assertEquals("Test Location", convertedBack.getProperties().getLocationObjectName());
        assertTrue(convertedBack.isFavorite());
    }

    @Test
    public void testSetFavoriteStatusInRepository() {
        Defibrillator def = new Defibrillator();
        Defibrillator.Properties prop = new Defibrillator.Properties();
        prop.setDefibrillatorId("202");
        def.setProperties(prop);

        AtomicBoolean completed = new AtomicBoolean(false);
        repository.setFavoriteStatus(def, true, () -> completed.set(true));

        assertTrue(def.isFavorite());
        assertTrue(completed.get());
    }

    @Test
    public void testViewModelFavoriteFilterToggle() {
        assertFalse(Boolean.TRUE.equals(viewModel.getIsFavoritesFilterActiveLiveData().getValue()));

        viewModel.toggleFavoritesFilter();
        assertTrue(Boolean.TRUE.equals(viewModel.getIsFavoritesFilterActiveLiveData().getValue()));

        viewModel.toggleFavoritesFilter();
        assertFalse(Boolean.TRUE.equals(viewModel.getIsFavoritesFilterActiveLiveData().getValue()));
    }
}
