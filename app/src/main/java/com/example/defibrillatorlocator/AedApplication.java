package com.example.defibrillatorlocator;

import android.app.Application;

import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;

/**
 * Application class initializing global application state and local Room database.
 */
public class AedApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DefibrillatorRepository.getInstance().init(this);
    }
}
