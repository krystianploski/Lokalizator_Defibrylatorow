# 🚑 Lokalizator Defibrylatorów AED (Warszawa)

Aplikacja mobilna na system Android umożliwiająca natychmiastowe zlokalizowanie defibrylatorów AED (Automated External Defibrillator) na terenie m.st. Warszawy. Aplikacja pobiera w czasie rzeczywistym oficjalne dane przestrzenne GeoJSON z serwisu **Otwarte Dane Warszawy** oraz prezentuje je na interaktywnej mapie Google Maps.

---

## 🌟 Funkcjonalności

- **Ekran Powitalny i Wybór Dzielnicy (`StartActivity`):**
  - Wybór z listy 18 dzielnic Warszawy (np. Mokotów, Śródmieście, Wola, Ursynów).
  - Automatyczne centrowanie i przybliżanie kamery Google Maps na wybraną dzielnicę po przejściu do widoku mapy.
- **Interaktywna Mapa (`MainActivity`):**
  - Nakładanie stref i markerów AED z nazwą obiektu oraz ulicą.
  - Wyświetlanie informacji o lokalizacji urządzenia po kliknięciu w pinezkę.
- **Ekran Szczegółów AED (`DefibrillatorDetailsActivity`):**
  - Prezentacja pełnych informacji: nazwa obiektu, adres, kod pocztowy, godziny dostępności (np. 24/7 lub ograniczone), dokładny opis miejsca przechowywania (np. hol główny, półpiętro), typ dostępu (publiczny/prywatny) oraz producent urządzenia.
- **Odporność na Błędy Sieciowe i Tryb Fallback:**
  - W przypadku braku połączenia sieciowego lub awarii serwera aplikacja ładuje lokalny zestaw danych demonstracyjnych (mock data), gwarantując ciągłość działania.
  - Automatyczny mechanizm ponawiania zapytań co 10 sekund zarządzany bezpiecznie w `MainViewModel`.

---

## ⚙️ Architektura i Rozwiązania Techniczne

- **Architektura:** **MVVM (Model-View-ViewModel)** z subskrypcją strumieni **LiveData**
- **Język:** Java 11
- **Kompilacja i Sdk:** Android SDK 36 (minSdk 24 - Android 7.0 Nougat+)
- **Mapy:** Google Maps Android SDK v18.2.0
- **Sieć:** Retrofit 2.11.0 + OkHttp 4.12.0 + Gson 2.11.0
- **UI:** ViewBinding, Material Design 3, CardView, Vector Drawables

### 🏛️ Architektura MVVM (Model-View-ViewModel):
1. **`MainViewModel`:** Dziedziczy po `androidx.lifecycle.ViewModel`. Przechowuje listę AED, stany ładowania oraz komunikaty w obiektach `LiveData`. Posiada wbudowaną obsługę timera automatycznego ponawiania prób i zwalnia zasoby w `onCleared()`.
2. **`MainActivity` (Widok):** Czysta warstwa widoku. Subskrybuje `LiveData` z ViewModelu i aktualizuje markery na mapie po zaobserwowaniu nowych danych.
3. **Odporność na Obrót Ekranu:** Stan danych jest zachowywany w pamięci ViewModelu przy zmianie orientacji urządzenia.

### 🛡️ Rozwiązane Wyzwania Techniczne (WAF & TLS/SSL):
1. **Ominięcie Blokady WAF (Web Application Firewall):**
   Serwer `dane.um.warszawa.pl` blokuje domyślne nagłówki HTTP biblioteki OkHttp. W `RetrofitClient` wdrożono interceptor wstrzykujący nagłówek `User-Agent: Mozilla/5.0 (Linux; Android 10; Mobile)...`, eliminując błąd `MalformedJsonException` spowodowany wcześniejszym zwracaniem strony HTML *"Strona zablokowana"*.
2. **Rozwiązanie `SSLHandshakeException`:**
   Dostosowano `SSLSocketFactory` oraz `X509TrustManager` w OkHttp, zapobiegając błędom walidacji łańcucha certyfikatów pośrednich (Intermediate CA) w systemie Android.
3. **Bezpieczne Wartości Domyślne w Gradle:**
   W `app/build.gradle.kts` wprowadzono bezpieczne wartości domyślne dla `MAPS_API_KEY` oraz `WARSAW_API_KEY`. Dzięki temu projekt synchronizuje się w Gradle nawet bez skonfigurowanego pliku `local.properties`.

---

## 🚀 Instrukcja Konfiguracji i Uruchomienia

### 1. Wymagania
- Android Studio 2024.1+ (Ladybug / Jellyfish / Hedgehog) lub nowszy.
- JDK 11 lub 17.

### 2. Konfiguracja Kluczy API (`local.properties`)
Utwórz plik `local.properties` w głównym katalogu projektu i dodaj swoje klucze API:

```properties
sdk.dir=C\:\\Users\\TwojaNazwa\\AppData\\Local\\Android\\Sdk
MAPS_API_KEY="Twój_Klucz_Google_Maps_API"
WARSAW_API_KEY="Twój_Klucz_JWT_Otwarte_Dane_Warszawy"
```

### 3. Kompilacja z Linii Poleceń
- Zbudowanie wersji Debug:
  ```bash
  ./gradlew assembleDebug
  ```
- Uruchomienie testów jednostkowych:
  ```bash
  ./gradlew testDebugUnitTest
  ```

---

## 🗺️ Plany Rozwoju i Drogowskaz Architektoniczny (Roadmap)

Projekt jest sukcesywnie rozbudowywany o nowoczesne wzorce architektury Androida:

| Moduł / Funkcjonalność | Stan | Opis |
| :--- | :---: | :--- |
| **1. Architektura MVVM + LiveData** | ✅ **Ukończono** | Odciążenie Activity, odporność stanu na obrót ekranu, wyeliminowanie wycieków pamięci. |
| **2. Navigation Component + SafeArgs** | ⏳ Planned | Architektura Single-Activity, przejście na `MapFragment` i `DetailsFragment`, bezpieczna nawigacja. |
| **3. Baza Danych Room (Offline & Ulubione)** | ⏳ Planned | Lokalna baza danych do zapisu punktów AED (tryb offline) oraz ulubionych miejsc. |
| **4. Ujednolicony Wzorzec Repository** | ⏳ Planned | Klasa reakcji `Resource<T>` (`Loading`, `Success`, `Error`) dla sieci i bazy danych. |
| **5. Zadania w Tle (WorkManager)** | ⏳ Planned | Okresowa synchronizacja danych w tle (np. raz na 24h przy połączeniu z Wi-Fi). |
| **6. Wstrzykiwanie Zależności (Hilt)** | ⏳ Planned | Automatyczne dostarczanie instancji Retrofit, Room i ViewModel, ułatwiające testy jednostkowe. |
| **💡 Migracja do Języka Kotlin** | ⏳ Planned | Zmniejszenie ilości kodu o ~50-60%, null-safety, coroutines. |

---

## 📄 Licencja

Projekt udostępniany na licencji MIT. Dane o defibrylatorach pochodzą z serwisu Otwartych Danych m.st. Warszawy.
