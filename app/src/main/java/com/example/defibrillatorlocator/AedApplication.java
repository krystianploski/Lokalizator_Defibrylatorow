package com.example.defibrillatorlocator;

import android.app.Application;

import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.worker.SyncAedWorker;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;

/**
 * Application class initializing global application state, local Room database,
 * and scheduling background periodic WorkManager sync tasks with Hilt DI support.
 */
@HiltAndroidApp
public class AedApplication extends Application {

    @Inject
    DefibrillatorRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        if (repository != null) {
            repository.init(this);
        }
        SyncAedWorker.schedulePeriodicSync(this);
    }
}
