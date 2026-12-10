package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class DefibrillatorRepositoryTest {

    @Test
    public void testSingletonInstance() {
        DefibrillatorRepository instance1 = DefibrillatorRepository.getInstance();
        DefibrillatorRepository instance2 = DefibrillatorRepository.getInstance();
        assertNotNull(instance1);
        assertSame(instance1, instance2);
    }

    @Test
    public void testPendingToastConsumption() {
        DefibrillatorRepository repository = DefibrillatorRepository.getInstance();
        repository.setPendingToastMessage("Test Toast Message");

        String consumed = repository.consumePendingToastMessage();
        assertEquals("Test Toast Message", consumed);

        String secondConsumed = repository.consumePendingToastMessage();
        assertNull(secondConsumed);
    }

    @Test
    public void testFetchMockData() {
        DefibrillatorRepository repository = DefibrillatorRepository.getInstance();
        AtomicBoolean successCalled = new AtomicBoolean(false);

        repository.fetchMockData(new DefibrillatorRepository.OnDataReadyCallback() {
            @Override
            public void onSuccess(List<Defibrillator> defibrillators) {
                successCalled.set(true);
                assertNotNull(defibrillators);
                assertFalse(defibrillators.isEmpty());
            }

            @Override
            public void onError(String errorMessage) {
                fail("Should not fail mock data fetch");
            }
        });

        assertTrue(successCalled.get());
    }
}