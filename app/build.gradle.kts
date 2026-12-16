import java.util.Properties

// Wtyczka aplikacji Android (com.android.application)
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.hilt.android)
}

// Wczytanie pliku local.properties
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use {
        localProperties.load(it)
    }
}

// Główna konfiguracja modułu aplikacji
android {
    // Identyfikator przestrzeni nazw dla wygenerowanych klas (R, BuildConfig, itp.)
    namespace = "com.example.defibrillatorlocator"

    // Poziom API używany do kompilacji (Android 15 / SDK 36)
    compileSdk = 36

    // Domyślna konfiguracja wspólna dla wszystkich wariantów builda (debug i release)
    defaultConfig {
        // Unikalny identyfikator aplikacji w Google Play
        applicationId = "com.example.defibrillatorlocator"

        // Minimalna wersja Androida: API 24 (Android 7.0 Nougat)
        minSdk = 24

        // Docelowa wersja Androida, na której aplikacja była testowana (SDK 36)
        targetSdk = 36

        // Wewnętrzny numer wersji
        versionCode = 1

        // Nazwa wersji wyświetlana użytkownikowi
        versionName = "1.0"

        // Runner uruchamiający testy instrumentacyjne (UI tests)
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Wstrzyknięcie klucza API Google Maps do manifestu jako placeholder ${MAPS_API_KEY}
        val mapsApiKey = localProperties.getProperty("MAPS_API_KEY")?.trim('"') ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey

        // Wstrzyknięcie klucza API Warszawy do kodu Javy
        val warsawApiKey = localProperties.getProperty("WARSAW_API_KEY")?.trim('"') ?: ""
        buildConfigField("String", "WARSAW_API_KEY", "\"$warsawApiKey\"")
    }

    // Włączenie dodatkowych funkcji builda
    buildFeatures {
        // ViewBinding: bezpieczne, kompilowane odwołania do widoków zamiast findViewById
        viewBinding = true

        // Pozwalam na generację klasy BuildConfig
        buildConfig = true
    }

    // Konfiguracja wariantów builda (debug / release)
    buildTypes {
        // Ustawienia dla wersji produkcyjnej (release)
        release {
            // Wyłączenie minifikacji kodu (ProGuard/R8) – false = szybszy build, większy APK
            isMinifyEnabled = false

            // Pliki konfiguracyjne ProGuard: domyślne reguły Androida + własne reguły projektu
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Wersja języka Java używana do kompilacji (źródło i cel)
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Zależności (biblioteki zewnętrzne) – zdefiniowane w Version Catalog (libs.versions.toml)
dependencies {

    // Podstawowe biblioteki AndroidX (UI, kompatybilność, layouty)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // AndroidX Navigation Component
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Testy jednostkowe (JUnit)
    testImplementation(libs.junit)
    testImplementation("androidx.arch.core:core-testing:2.2.0")

    // Testy instrumentacyjne (UI tests na urządzeniu / emulatorze)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // Retrofit + OkHttp – komunikacja HTTP z API Warszawy
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)

    // Kotlin Coroutines – asynchroniczne operacje (np. zapytania sieciowe)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // AndroidX Lifecycle – ViewModel, LiveData, lifecycle-aware components
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.livedata.ktx)

    // Google Maps SDK – wyświetlanie mapy z lokalizacją defibrylatorów
    implementation(libs.play.services.maps)

    // Room Database – baza danych dla punktów AED (offline cache + ulubione)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // WorkManager – okresowa synchronizacja danych AED w tle
    implementation(libs.work.runtime)

    // Hilt Dependency Injection
    implementation(libs.hilt.android)
    annotationProcessor(libs.hilt.compiler)
}