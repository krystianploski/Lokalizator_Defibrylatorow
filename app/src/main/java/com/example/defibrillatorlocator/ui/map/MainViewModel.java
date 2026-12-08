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

import java.util.List;

/**
 * ViewModel for {@link MarkedMapActivity} implementing MVVM architecture pattern.
 */
public class MainViewModel extends ViewModel {

    private static final String TAG = "MainViewModel";

    private final DefibrillatorRepository repository;
    private final MutableLiveData<List<Defibrillator>> defibrillatorsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> toastMessageLiveData = new MutableLiveData<>();

    private final Handler autoRetryHandler = new Handler(Looper.getMainLooper());
    private Runnable retryRunnable;

    private static final String API_TOKEN = BuildConfig.WARSAW_API_KEY;

    public MainViewModel() {
        this.repository = new DefibrillatorRepository();
    }

    public MainViewModel(DefibrillatorRepository repository) {
        this.repository = repository;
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

    public LiveData<String> getToastMessageLiveData() {
        return toastMessageLiveData;
    }

    public void fetchDefibrillators() {
        if (Boolean.TRUE.equals(isLoadingLiveData.getValue())) {
            return;
        }

        isLoadingLiveData.setValue(true);
        Log.d(TAG, "Starting AED data fetching from repository...");

        repository.fetchAllDefibrillators(API_TOKEN, new DefibrillatorRepository.OnDataReadyCallback() {
            @Override
            public void onSuccess(List<Defibrillator> defibrillators) {
                stopAutomaticRetry();
                isLoadingLiveData.setValue(false);
                defibrillatorsLiveData.setValue(defibrillators);
                toastMessageLiveData.setValue("Pomyślnie załadowano " + defibrillators.size() + " urządzeń z API");
            }

            @Override
            public void onError(String errorMessage) {
                Log.e(TAG, "Data fetching error in ViewModel: " + errorMessage);
                isLoadingLiveData.setValue(false);
                errorMessageLiveData.setValue(errorMessage);

                List<Defibrillator> currentList = defibrillatorsLiveData.getValue();
                if (currentList == null || currentList.isEmpty()) {
                    repository.fetchMockData(new DefibrillatorRepository.OnDataReadyCallback() {
                        @Override
                        public void onSuccess(List<Defibrillator> mockDefibrillators) {
                            defibrillatorsLiveData.setValue(mockDefibrillators);
                        }

                        @Override
                        public void onError(String error) {
                        }
                    });
                }

                toastMessageLiveData.setValue("Błąd API Warszawy. Ponawiam za 10s...");
                startAutomaticRetry();
            }
        });
    }

    private void startAutomaticRetry() {
        stopAutomaticRetry();

        retryRunnable = () -> {
            Log.d(TAG, "10 seconds passed! Retrying request to server...");
            fetchDefibrillators();
        };

        autoRetryHandler.postDelayed(retryRunnable, 10000);
    }

    public void stopAutomaticRetry() {
        if (retryRunnable != null) {
            autoRetryHandler.removeCallbacks(retryRunnable);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        stopAutomaticRetry();
        Log.d(TAG, "MainViewModel onCleared - cleared Handler tasks.");
    }
}