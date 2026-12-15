package com.example.defibrillatorlocator;

import android.app.Application;

import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.worker.SyncAedWorker;

/**
 * Application class initializing global application state, local Room database,
 * and scheduling background periodic WorkManager sync tasks.
 */
public class AedApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DefibrillatorRepository.getInstance().init(this);
        SyncAedWorker.schedulePeriodicSync(this);
    }
}
