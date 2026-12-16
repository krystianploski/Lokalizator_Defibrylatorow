package com.example.defibrillatorlocator.worker;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.data.api.RetrofitClient;
import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.local.database.AppDatabase;
import com.example.defibrillatorlocator.data.local.entity.AedEntity;
import com.example.defibrillatorlocator.data.model.Defibrillator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.android.EntryPointAccessors;
import dagger.hilt.components.SingletonComponent;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Periodic WorkManager worker responsible for syncing AED defibrillator locations
 * from Warsaw Open Data API every 24 hours in the background and updating local Room database.
 * Uses Hilt {@link EntryPoint} for clean dependency resolution.
 */
public class SyncAedWorker extends Worker {

    public static final String SYNC_WORK_NAME = "SyncAedWorkerPeriodic";
    private static final String TAG = "SyncAedWorker";

    @EntryPoint
    @InstallIn(SingletonComponent.class)
    public interface SyncAedWorkerEntryPoint {
        WarsawOpenDataApi getWarsawOpenDataApi();
        AedDao getAedDao();
    }

    public SyncAedWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "Starting periodic AED background data sync via Hilt EntryPoint...");

        SyncAedWorkerEntryPoint entryPoint = null;
        try {
            entryPoint = EntryPointAccessors.fromApplication(getApplicationContext(), SyncAedWorkerEntryPoint.class);
        } catch (Exception e) {
            Log.w(TAG, "Could not resolve Hilt EntryPoint in worker context, using fallback.");
        }

        WarsawOpenDataApi api = (entryPoint != null) ? entryPoint.getWarsawOpenDataApi() : RetrofitClient.getApiService();
        AedDao dao = (entryPoint != null) ? entryPoint.getAedDao() : AppDatabase.getInstance(getApplicationContext()).aedDao();

        try {
            Call<List<Defibrillator>> call = api.getDefibrillators(BuildConfig.WARSAW_API_KEY);
            Response<List<Defibrillator>> response = call.execute();

            if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                List<Defibrillator> networkList = response.body();

                Set<String> favoriteIds = new HashSet<>();
                try {
                    List<String> favList = dao.getFavoriteIdsSync();
                    if (favList != null) {
                        favoriteIds.addAll(favList);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error querying favorite IDs from Room during background sync: " + e.getMessage());
                }

                List<AedEntity> entitiesToSave = new ArrayList<>();
                for (Defibrillator def : networkList) {
                    if (def != null && def.getProperties() != null) {
                        String id = def.getProperties().getDefibrillatorId();
                        if (id != null && favoriteIds.contains(id)) {
                            def.setFavorite(true);
                        }
                    }
                    AedEntity entity = AedEntity.fromDefibrillator(def);
                    if (entity != null) {
                        entitiesToSave.add(entity);
                    }
                }

                if (!entitiesToSave.isEmpty()) {
                    dao.insertAll(entitiesToSave);
                    Log.d(TAG, "Background sync successful. Updated Room database with " + entitiesToSave.size() + " AED locations.");
                }

                return Result.success();
            } else {
                Log.w(TAG, "Background sync API call failed with response code: " + response.code());
                return Result.retry();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error during periodic AED background sync worker execution: " + e.getMessage(), e);
            return Result.retry();
        }
    }

    /**
     * Schedules periodic 24-hour AED data synchronization with network and battery constraints.
     *
     * @param context application context
     */
    public static void schedulePeriodicSync(Context context) {
        if (context == null) return;

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build();

        PeriodicWorkRequest syncWorkRequest =
                new PeriodicWorkRequest.Builder(SyncAedWorker.class, 24, TimeUnit.HOURS)
                        .setConstraints(constraints)
                        .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(
                        SYNC_WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        syncWorkRequest
                );

        Log.d(TAG, "Enqueued periodic AED background sync worker with 24h interval and constraints (Connected Network + Battery Not Low).");
    }
}
