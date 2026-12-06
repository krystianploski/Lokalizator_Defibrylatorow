package com.example.lokalizator_defibrylatorow;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

/**
 * ViewModel dla {@link MarkedMapActivity} realizujący wzorzec architektoniczny MVVM (Model-View-ViewModel).
 * <p>
 * Klasa odpowiada za zarządzanie stanem interfejsu użytkownika, przechowywanie listy defibrylatorów AED
 * w obiektach {@link LiveData} oraz sterowanie logiką pobierania danych i automatycznego ponawiania prób (retry).
 * </p>
 * <p>
 * Korzyści z zastosowania {@link ViewModel}:
 * <ul>
 *     <li>Przetrwanie stanu danych przy zmianie konfiguracji (np. obrót ekranu).</li>
 *     <li>Brak wycieków pamięci związanych ze słuchaczami Handlera po zniszczeniu widoku.</li>
 *     <li>Jasny podział odpowiedzialności – widok (Activity) odpowiada wyłącznie za wyświetlanie mapy.</li>
 * </ul>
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

    /**
     * Domyślny konstruktor inicjalizujący repozytorium danych.
     */
    public MainViewModel() {
        this.repository = new DefibrillatorRepository();
    }

    /**
     * Konstruktor umożliwiający wstrzyknięcie własnej instancji repozytorium (przydatny przy testach).
     *
     * @param repository instancja {@link DefibrillatorRepository}
     */
    public MainViewModel(DefibrillatorRepository repository) {
        this.repository = repository;
    }

    /**
     * Zwraca strumień {@link LiveData} zawierający aktualną listę pobranych defibrylatorów AED.
     *
     * @return obserwowalna lista {@link Defibrillator}
     */
    public LiveData<List<Defibrillator>> getDefibrillatorsLiveData() {
        return defibrillatorsLiveData;
    }

    /**
     * Zwraca strumień {@link LiveData} sygnalizujący stan ładowania danych.
     *
     * @return {@code true} jeśli trwa pobieranie danych, {@code false} w przeciwnym razie
     */
    public LiveData<Boolean> getIsLoadingLiveData() {
        return isLoadingLiveData;
    }

    /**
     * Zwraca strumień {@link LiveData} z opisem występujących błędów.
     *
     * @return treść błędu
     */
    public LiveData<String> getErrorMessageLiveData() {
        return errorMessageLiveData;
    }

    /**
     * Zwraca strumień {@link LiveData} emitujący jednorazowe komunikaty tekstowe (Toast).
     *
     * @return treść komunikatu Toast
     */
    public LiveData<String> getToastMessageLiveData() {
        return toastMessageLiveData;
    }

    /**
     * Inicjalizuje asynchroniczne pobieranie danych defibrylatorów z API Warszawy.
     */
    public void fetchDefibrillators() {
        if (Boolean.TRUE.equals(isLoadingLiveData.getValue())) {
            return;
        }

        isLoadingLiveData.setValue(true);
        Log.d(TAG, "Rozpoczynam pobieranie danych AED z repozytorium...");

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
                Log.e(TAG, "Błąd pobierania danych w ViewModel: " + errorMessage);
                isLoadingLiveData.setValue(false);
                errorMessageLiveData.setValue(errorMessage);

                // Jeżeli brak danych zdalnych, wczytujemy dane demonstracyjne (mock data)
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

    /**
     * Uruchamia automatyczne ponawianie zapytania co 10 sekund.
     */
    private void startAutomaticRetry() {
        stopAutomaticRetry();

        retryRunnable = () -> {
            Log.d(TAG, "Minęło 10 sekund! Uruchamiam ponowne zapytanie do serwera...");
            fetchDefibrillators();
        };

        autoRetryHandler.postDelayed(retryRunnable, 10000);
    }

    /**
     * Zatrzymuje aktywny harmonogram ponawiania prób w Handlera.
     */
    public void stopAutomaticRetry() {
        if (retryRunnable != null) {
            autoRetryHandler.removeCallbacks(retryRunnable);
        }
    }

    /**
     * Metoda wywoływana automatycznie przy niszczeniu ViewModelu.
     * Zwalnia zasoby i czyści wywołania Handlera.
     */
    @Override
    protected void onCleared() {
        super.onCleared();
        stopAutomaticRetry();
        Log.d(TAG, "MainViewModel onCleared - wyczyszczono zadania Handlera.");
    }
}