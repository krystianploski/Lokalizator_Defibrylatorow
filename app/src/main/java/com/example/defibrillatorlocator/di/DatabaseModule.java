package com.example.defibrillatorlocator.di;

import android.content.Context;

import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.local.database.AppDatabase;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

/**
 * Hilt module providing Room database and DAO instances.
 */
@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideAppDatabase(@ApplicationContext Context context) {
        return AppDatabase.getInstance(context);
    }

    @Provides
    @Singleton
    public AedDao provideAedDao(AppDatabase database) {
        return database.aedDao();
    }
}
