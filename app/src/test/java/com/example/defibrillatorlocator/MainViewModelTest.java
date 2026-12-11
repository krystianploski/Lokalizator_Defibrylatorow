package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.ui.map.MainViewModel;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class MainViewModelTest {

    private MainViewModel viewModel;

    @Before
    public void setUp() {
        viewModel = new MainViewModel(DefibrillatorRepository.getInstance());
    }

    @Test
    public void testViewModelInitialization() {
        assertNotNull(viewModel.getDefibrillatorsLiveData());
        assertNotNull(viewModel.getIsLoadingLiveData());
        assertNotNull(viewModel.getErrorMessageLiveData());
        assertNotNull(viewModel.getToastEventLiveData());
        assertNotNull(viewModel.getRetryCountdownLiveData());
    }

    @Test
    public void testStopAutomaticRetryResetsCountdown() {
        viewModel.stopAutomaticRetry();
        Integer countdown = viewModel.getRetryCountdownLiveData().getValue();
        assertNotNull(countdown);
        assertEquals(0, countdown.intValue());
    }
}