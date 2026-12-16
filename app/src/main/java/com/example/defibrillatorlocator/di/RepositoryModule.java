package com.example.defibrillatorlocator.di;

import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

/**
 * Hilt module providing single source of truth DefibrillatorRepository instance.
 */
@Module
@InstallIn(SingletonComponent.class)
public class RepositoryModule {

    @Provides
    @Singleton
    public DefibrillatorRepository provideDefibrillatorRepository(WarsawOpenDataApi api, AedDao aedDao) {
        return new DefibrillatorRepository(api, aedDao);
    }
}
