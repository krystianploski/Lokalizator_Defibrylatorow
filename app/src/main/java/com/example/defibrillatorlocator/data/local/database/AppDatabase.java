package com.example.defibrillatorlocator.data.local.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.local.entity.AedEntity;

/**
 * Main Room Database class for the AED locator application.
 */
@Database(entities = {AedEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "aed_database";
    private static volatile AppDatabase instance;

    public abstract AedDao aedDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            DATABASE_NAME
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return instance;
    }
}
