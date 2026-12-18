package com.example.defibrillatorlocator.ui.map;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.data.util.Resource;
import com.example.defibrillatorlocator.util.Event;
import com.google.android.gms.maps.model.CameraPosition;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/**
 * ViewModel for main map UI implementing MVVM architecture pattern.
 * Manages UI state via {@link Resource}, data loading, single-shot Toast events,
 * and automatic retry countdowns with Hilt dependency injection.
 */
@HiltViewModel
public class MainViewModel extends ViewModel {

    private static final String TAG = "MainViewModel";
    private static final int RETRY_INTERVAL_SECONDS = 10;

    private final DefibrillatorRepository repository;
    private final MutableLiveData<Resource<List<Defibrillator>>> defibrillatorsResourceLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Defibrillator>> defibrillatorsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> toastEventLiveData = new MutableLiveData<>();
    private final MutableLiveData<Integer> retryCountdownLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> isFavoritesFilterActiveLiveData = new MutableLiveData<>(false);

    private CameraPosition lastCameraPosition = null;

    private Handler retryTickerHandler;
    private Runnable countdownRunnable;
    private int currentCountdownSeconds = 0;

    private static final String API_TOKEN = BuildConfig.WARSAW_API_KEY;

    public MainViewModel() {
        this(DefibrillatorRepository.getInstance());
    }

    @Inject
    public MainViewModel(DefibrillatorRepository repository) {
        this.repository = repository != null ? repository : DefibrillatorRepository.getInstance();
    }

    private Handler getRetryTickerHandler() {
        if (retryTickerHandler == null) {
            try {
                if (Looper.getMainLooper() != null) {
                    retryTickerHandler = new Handler(Looper.getMainLooper());
                }
            } catch (Exception ignored) {
            }
        }
        return retryTickerHandler;
    }

    private <T> void setLiveDataValue(MutableLiveData<T> liveData, T value) {
        try {
            liveData.setValue(value);
        } catch (Exception e) {
            liveData.postValue(value);
        }
    }

    public CameraPosition getLastCameraPosition() {
        return lastCameraPosition;
    }

    public void setLastCameraPosition(CameraPosition cameraPosition) {
        this.lastCameraPosition = cameraPosition;
    }

    public LiveData<Resource<List<Defibrillator>>> getDefibrillatorsResourceLiveData() {
        return defibrillatorsResourceLiveData;
    }

    public LiveData<List<Defibrillator>> getDefibrillatorsLiveData() {
        return defibrillatorsLiveData;
    }

    public LiveData<Boolean> getIsLoadingLiveData() {
        return isLoadingLiveData;
    }

    public LiveData<String> getErrorMessageLiveData() {
        return errorMessageLiveData;
    }

    public LiveData<Event<String>> getToastEventLiveData() {
        return toastEventLiveData;
    }

    public LiveData<Integer> getRetryCountdownLiveData() {
        return retryCountdownLiveData;
    }

    public LiveData<Boolean> getIsFavoritesFilterActiveLiveData() {
        return isFavoritesFilterActiveLiveData;
    }

    public void toggleFavoritesFilter() {
        boolean current = Boolean.TRUE.equals(isFavoritesFilterActiveLiveData.getValue());
        setLiveDataValue(isFavoritesFilterActiveLiveData, !current);
    }

    public void setFavoritesFilterActive(boolean active) {
        setLiveDataValue(isFavoritesFilterActiveLiveData, active);
    }

    public void toggleFavorite(Defibrillator def) {
        if (def == null) return;
        boolean newFavState = !def.isFavorite();
        repository.setFavoriteStatus(def, newFavState, () -> {
            List<Defibrillator> cached = repository.getCachedDefibrillators();
            setLiveDataValue(defibrillatorsLiveData, cached);
            setLiveDataValue(defibrillatorsResourceLiveData, Resource.success(cached));
            String toastMsg = newFavState ? "Dodano lokalizację AED do ulubionych ⭐" : "Usunięto z ulubionych";
            setLiveDataValue(toastEventLiveData, new Event<>(toastMsg));
        });
    }

    public void checkAndConsumePendingToast() {
        String pending = repository.consumePendingToastMessage();
        if (pending != null && !pending.isEmpty()) {
            setLiveDataValue(toastEventLiveData, new Event<>(pending));
        }
    }

    public void fetchDefibrillators() {
        if (Boolean.TRUE.equals(isLoadingLiveData.getValue())) {
            return;
        }

        if (repository.hasCachedData()) {
            Log.d(TAG, "Loading AED data from repository cache...");
            List<Defibrillator> cached = repository.getCachedDefibrillators();
            Resource<List<Defibrillator>> successRes = Resource.success(cached);
            setLiveDataValue(defibrillatorsResourceLiveData, successRes);
            setLiveDataValue(isLoadingLiveData, false);
            setLiveDataValue(defibrillatorsLiveData, cached);
            checkAndConsumePendingToast();
            return;
        }

        setLiveDataValue(isLoadingLiveData, true);
        setLiveDataValue(defibrillatorsResourceLiveData, Resource.loading(defibrillatorsLiveData.getValue()));
        Log.d(TAG, "Starting AED data fetching from repository via Resource flow...");

        repository.fetchAllDefibrillators(API_TOKEN, (DefibrillatorRepository.OnResourceReadyCallback) resource -> {
            setLiveDataValue(defibrillatorsResourceLiveData, resource);
            setLiveDataValue(isLoadingLiveData, resource.isLoading());

            if (resource.isSuccess()) {
                stopAutomaticRetry();
                setLiveDataValue(defibrillatorsLiveData, resource.getData());
                checkAndConsumePendingToast();
            } else if (resource.isError()) {
                Log.e(TAG, "Data fetching error in ViewModel (Type: " + resource.getErrorType() + "): " + resource.getMessage());
                setLiveDataValue(errorMessageLiveData, resource.getMessage());
                if (resource.getData() != null && !resource.getData().isEmpty()) {
                    setLiveDataValue(defibrillatorsLiveData, resource.getData());
                } else {
                    List<Defibrillator> currentList = defibrillatorsLiveData.getValue();
                    if (currentList == null || currentList.isEmpty()) {
                        repository.fetchMockData(new DefibrillatorRepository.OnDataReadyCallback() {
                            @Override
                            public void onSuccess(List<Defibrillator> mockDefibrillators) {
                                setLiveDataValue(defibrillatorsLiveData, mockDefibrillators);
                                setLiveDataValue(defibrillatorsResourceLiveData, Resource.success(mockDefibrillators));
                                checkAndConsumePendingToast();
                            }

                            @Override
                            public void onError(String error) {
                            }
                        });
                    }
                }
                checkAndConsumePendingToast();
                startAutomaticRetry();
            }
        });
    }

    private void startAutomaticRetry() {
        stopAutomaticRetry();
        currentCountdownSeconds = RETRY_INTERVAL_SECONDS;
        setLiveDataValue(retryCountdownLiveData, currentCountdownSeconds);

        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                currentCountdownSeconds--;
                if (currentCountdownSeconds > 0) {
                    setLiveDataValue(retryCountdownLiveData, currentCountdownSeconds);
                    Handler handler = getRetryTickerHandler();
                    if (handler != null) {
                        handler.postDelayed(this, 1000);
                    }
                } else {
                    setLiveDataValue(retryCountdownLiveData, 0);
                    Log.d(TAG, "Countdown finished! Retrying request to server...");
                    fetchDefibrillators();
                }
            }
        };

        Handler handler = getRetryTickerHandler();
        if (handler != null) {
            handler.postDelayed(countdownRunnable, 1000);
        }
    }

    public void stopAutomaticRetry() {
        if (countdownRunnable != null) {
            Handler handler = getRetryTickerHandler();
            if (handler != null) {
                handler.removeCallbacks(countdownRunnable);
            }
            countdownRunnable = null;
        }
        currentCountdownSeconds = 0;
        setLiveDataValue(retryCountdownLiveData, 0);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        stopAutomaticRetry();
        Log.d(TAG, "MainViewModel onCleared - cleared Handler tasks.");
    }
}