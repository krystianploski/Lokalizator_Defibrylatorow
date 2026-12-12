package com.example.defibrillatorlocator.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.defibrillatorlocator.data.local.entity.AedEntity;

import java.util.List;

/**
 * Data Access Object (DAO) for managing AED locations in Room database.
 */
@Dao
public interface AedDao {

    @Query("SELECT * FROM aed_locations")
    List<AedEntity> getAllAedsSync();

    @Query("SELECT * FROM aed_locations")
    LiveData<List<AedEntity>> getAllAedsLiveData();

    @Query("SELECT * FROM aed_locations WHERE isFavorite = 1")
    List<AedEntity> getFavoriteAedsSync();

    @Query("SELECT * FROM aed_locations WHERE isFavorite = 1")
    LiveData<List<AedEntity>> getFavoriteAedsLiveData();

    @Query("SELECT defibrillatorId FROM aed_locations WHERE isFavorite = 1")
    List<String> getFavoriteIdsSync();

    @Query("SELECT * FROM aed_locations WHERE defibrillatorId = :id LIMIT 1")
    AedEntity getAedById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<AedEntity> aeds);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(AedEntity aed);

    @Update
    void update(AedEntity aed);

    @Query("UPDATE aed_locations SET isFavorite = :isFavorite WHERE defibrillatorId = :id")
    void updateFavoriteStatus(String id, boolean isFavorite);

    @Query("DELETE FROM aed_locations")
    void deleteAll();
}
