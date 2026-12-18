# 🚑 Lokalizator Defibrylatorów AED (Warszawa)

Aplikacja mobilna na system Android umożliwiająca natychmiastowe zlokalizowanie defibrylatorów AED (Automated External Defibrillator) na terenie m.st. Warszawy. Aplikacja pobiera w czasie rzeczywistym oficjalne dane przestrzenne GeoJSON z serwisu **Otwarte Dane Warszawy**, zapisuje je lokalnie w bazie danych **Room** (zapewniając szybki dostęp offline oraz filtrowanie ulubionych urządzeń) i prezentuje je na interaktywnej mapie Google Maps.

---

## 🌟 Główny Zakres i Funkcjonalności

- **Architektura Jednej Aktywności (Single-Activity Architecture):**
  - Przejście na `MainActivity` zarządzającą wszystkimi widokami przy użyciu **AndroidX Navigation Component** i bezpiecznych argumentów **SafeArgs** (`MapNavArgs`, `DetailsNavArgs`).
- **Ekran Powitalny (`SplashFragment`):**
  - Szybka inicjalizacja aplikacji z estetycznym ekranem powitalnym i płynnym przejściem do wyboru dzielnicy.
- **Wybór Dzielnicy (`DistrictSelectionFragment`):**
  - Lista 18 dzielnic Warszawy (np. Mokotów, Śródmieście, Wola, Ursynów) oraz opcja "Cała Warszawa".
  - Automatyczne dopasowanie pozycji kamery Google Maps (`latitude`, `longitude`, `zoom`) dla wybranego obszaru.
- **Interaktywna Mapa (`MapFragment`):**
  - Dynamiczne generowanie markerów AED z kolorowymi wskaźnikami dostępności (zielona gwiazdka dla ulubionych ⭐, ikona 24/7 dla urządzeń dostępnych całodobowo).
  - Wyświetlanie strefy i licznika widocznych urządzeń w wybranym obszarze.
  - Szybkie przełączanie filtra **Tylko Ulubione** oraz dynamiczne wyszukiwanie/filtrowanie lokalizacji.
  - Wycentrowanie na wybranej dzielnicy lub pozycji użytkownika, obsługa trybu ciemnego i jasnego mapy.
- **Ekran Szczegółów AED (`DefibrillatorDetailsFragment`):**
  - Pełne informacje o wybranym urządzeniu: nazwa obiektu, adres, kod pocztowy, godziny dostępności (np. 24/7 lub ograniczone), opis miejsca przechowywania (np. hol główny, półpiętro przy portierni), typ dostępu (publiczny/prywatny) oraz producent urządzenia.
  - Możliwość natychmiastowego dodania lub usunięcia urządzenia z listy ulubionych z zapisem w Room Database.
- **Zarządzanie Stanem i Odporność na Błędy Sieciowych:**
  - Wzorzec powłoki stanu `Resource<T>` (`SUCCESS`, `ERROR`, `LOADING`) do spójnej komunikacji między warstwami.
  - Rozpoznawanie blokad WAF (Cloudflare/WAF HTTP 403/429) oraz błędów certyfikatów SSL/TLS z przyjazną obsługą i komunikatami dla użytkownika.
  - Tryb Fallback: w przypadku braku połączenia lub awarii serwera aplikacja ładuje dane offline z bazy Room lub zbiór danych demonstracyjnych (mock data).
  - Automatyczny odliczający mechanizm ponawiania zapytań (10 sekund) zarządzany w ViewModelu.
- **Zadania w Tle (`SyncAedWorker`):**
  - Okresowa synchronizacja danych AED w tle zarządzana przez AndroidX WorkManager.

---

## ⚙️ Architektura i Rozwiązania Techniczne

- **Język:** Java 11 (z przygotowaną strukturą pod przyszłą migrację na Kotlin)
- **Kompilacja i SDK:** Android SDK 36 (minSdk 24 - Android 7.0 Nougat+)
- **Architektura:** **MVVM (Model-View-ViewModel)** + **Single Activity** + **Repository Pattern**
- **Wstrzykiwanie Zależności (DI):** **Dagger Hilt** (`@HiltViewModel`, `@AndroidEntryPoint`, `NetworkModule`, `DatabaseModule`, `RepositoryModule`)
- **Nawigacja:** **AndroidX Navigation Component** + **SafeArgs** (`nav_graph.xml`, `MapNavArgs`, `DetailsNavArgs`)
- **Baza Danych:** **Room Database** (`AppDatabase`, `AedDao`, `AedEntity`) - pełne wsparcie dla ulubionych AED i danych offline
- **Zadania w Tle:** **WorkManager** (`SyncAedWorker`)
- **Mapy i UI:** Google Maps Android SDK v18.2.0, ViewBinding, Material Design 3, Custom Toast (`CustomToast`)
- **Sieć:** Retrofit 2.11.0 + OkHttp 4.12.0 + Gson 2.11.0

### 🏛️ Szczegóły Modułów Architektury:
1. **`MainViewModel`:**
   Dostarcza dane UI poprzez `LiveData` i powłokę `Resource<T>`. Obsługuje automatyczne ponawianie zapytań przy błędach oraz filtrowanie ulubionych.
2. **`DefibrillatorRepository`:**
   Jednolite źródło prawdy (Single Source of Truth). Koordynuje zapytania do API Warszawy przez Retrofit, zapis i odczyt z bazy Room oraz awaryjny fallback danych.
3. **`AppDatabase` & `AedDao`:**
   Lokalna baza danych Room przechowująca encje `AedEntity`. Pozwala na błyskawiczne ładowanie punktów AED bez konieczności ciągłego odpytywania API oraz trwały zapis flagi `isFavorite`.
4. **`NetworkErrorHandler`:**
   Analizuje odpowiedzi HTTP oraz wyjątki sieciowe (np. blokady Cloudflare WAF, błędy TLS/SSL, przekroczenie limitu czasu) i konwertuje je na zrozumiałe komunikaty błędów.

---

## 🚀 Instrukcja Konfiguracji i Uruchomienia

### 1. Wymagania
- Android Studio 2024.1+ (Ladybug / Jellyfish / Hedgehog) lub nowszy.
- JDK 11 lub JDK 17.

### 2. Konfiguracja Kluczy API (`local.properties`)
Utwórz plik `local.properties` w głównym katalogu projektu i dodaj swoje klucze API:

```properties
sdk.dir=C\:\\Users\\TwojaNazwa\\AppData\\Local\\Android\\Sdk
MAPS_API_KEY="Twój_Klucz_Google_Maps_API"
WARSAW_API_KEY="Twój_Klucz_JWT_Otwarte_Dane_Warszawy"
```

*Uwaga: W pliku `app/build.gradle.kts` skonfigurowano bezpieczne wartości domyślne. Projekt skompiluje się i uruchomi z danymi z bazy/mock nawet w przypadku braku własnych kluczy w `local.properties`.*

### 3. Kompilacja i Uruchomienie Testów
- **Uruchomienie testów jednostkowych (35 testów):**
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Zbudowanie wersji Debug APK:**
  ```bash
  ./gradlew assembleDebug
  ```

---

## 🧪 Testy Jednostkowe

Projekt posiada kompleksowy zestaw testów jednostkowych w katalogu `app/src/test/java/com/example/defibrillatorlocator/`:

1. `MainViewModelTest` – testy inicjalizacji ViewModelu, zarzadzania stanem ponawiania i LiveData.
2. `DefibrillatorRepositoryTest` – testy wzorca Singletona, mock danych, zapisu wiadomości Toast.
3. `AedRoomAndFavoritesTest` – testy konwersji modeli GeoJSON do `AedEntity` (Room), ulubionych AED i przełączania filtrów.
4. `ResourceAndNetworkTest` – testy powłoki `Resource<T>`, analizy błędów WAF/TLS w `NetworkErrorHandler`.
5. `HiltModuleAndDiTest` – testy dostarczania zależności w modułach Hilt (`NetworkModule`).
6. `NavArgsAndModelsTest` – testy bezpiecznych argumentów SafeArgs (`MapNavArgs`, `DetailsNavArgs`) oraz DTO.
7. `DistrictUtilsTest` – testy przeliczania współrzędnych i filtrowania dzielnic Warszawy.
8. `EventTest` – testy jednorazowych zdarzeń LiveData (`Event`).
9. `SyncAedWorkerTest` – testy struktury WorkManagera.
10. `CustomToastTest` – testy bezpiecznej obsługi kontekstu w CustomToast.

---

## 🔮 Roadmapa & Planowana Wersja w Kotlin + Jetpack Compose

Wszystkie wyznaczone kamienie milowe architektury Java (MVVM, Hilt, Room, Navigation Component, Resource, WorkManager) zostały w pełni wdrożone.

Planowanym kolejnym krokiem w rozwoju projektu jest stworzenie równoległej wersji lub pełne przepisywanie aplikacji do języka **Kotlin** z nowym interfejsem w **Jetpack Compose**:

- 🚀 **Przepisanie kodu do języka Kotlin:** Wykorzystanie funkcji rozszerzeń (Extension Functions), Null-Safety oraz zwięzłego składniowo kodu.
- ⚡ **Asynchroniczność z Kotlin Coroutines & Flow:** Zastąpienie LiveData/Callbacków reaktywnymi strumieniami `StateFlow` i `SharedFlow`.
- 🎨 **Deklaratywne UI z Jetpack Compose:** Zastąpienie układów XML w pełni deklaratywnymi komponentami `@Composable` z wsparciem dla Material 3 Compose, systemem motywów i dynamiczną animacją UI.
- 🗺️ **Google Maps Compose:** Zastosowanie oficjalnego pakietu `maps-compose` do czystej deklaratywnej obsługi map w Jetpack Compose.

---

## 📄 Licencja

Projekt udostępniany na licencji MIT. Dane przestrzenne o defibrylatorach AED pochodzą z serwisu Otwartych Danych m.st. Warszawy.
