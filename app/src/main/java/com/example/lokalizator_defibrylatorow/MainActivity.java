package com.example.lokalizator_defibrylatorow;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

/**
 * Główna aktywność widoku mapy prezentująca lokalizacje defibrylatorów AED na mapie Google Maps.
 * <p>
 * Odpowiada za:
 * <ul>
 *     <li>Inicjalizację fragmentu mapy {@link SupportMapFragment}.</li>
 *     <li>Wywoływanie asynchronicznego pobierania danych przez {@link DefibrillatorRepository}.</li>
 *     <li>Obsługę automatycznego ponawiania prób pobrania danych w przypadku awarii sieci.</li>
 *     <li>Przybliżanie widoku kamery na wybraną dzielnicę Warszawy przekazaną z {@link StartActivity}.</li>
 *     <li>Obsługę kliknięcia w marker urządzenia i przejście do {@link DefibrillatorDetailsActivity}.</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "MainActivity";
    private DefibrillatorRepository defibrillatorRepository;
    private GoogleMap mMap;
    private List<Defibrillator> downloadedDefibrillators;

    private final Handler autoRetryHandler = new Handler();
    private Runnable retryRunnable;

    private static final String API_TOKEN = BuildConfig.WARSAW_API_KEY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        defibrillatorRepository = new DefibrillatorRepository();

        Log.d(TAG, "Aplikacja wystartowała, inicjalizacja pobierania danych...");
        fetchDefibrillatorsData();
    }

    /**
     * Inicjalizuje pobieranie danych defibrylatorów z API Warszawy.
     */
    private void fetchDefibrillatorsData() {
        defibrillatorRepository.fetchAllDefibrillators(API_TOKEN, new DefibrillatorRepository.OnDataReadyCallback() {
            @Override
            public void onSuccess(List<Defibrillator> defibrillators) {
                stopAutomaticRetry();

                downloadedDefibrillators = defibrillators;
                Toast.makeText(MainActivity.this, "Pomyślnie załadowano " + defibrillators.size() + " urządzeń z API", Toast.LENGTH_SHORT).show();

                if (mMap != null) {
                    displayDefibrillatorsOnMap();
                }
            }

            @Override
            public void onError(String errorMessage) {
                Log.e(TAG, "Błąd pobierania danych: " + errorMessage);

                if (downloadedDefibrillators == null || downloadedDefibrillators.isEmpty()) {
                    defibrillatorRepository.fetchMockData(new DefibrillatorRepository.OnDataReadyCallback() {
                        @Override
                        public void onSuccess(List<Defibrillator> mockDefibrillators) {
                            downloadedDefibrillators = mockDefibrillators;
                            if (mMap != null) {
                                displayDefibrillatorsOnMap();
                            }
                        }

                        @Override
                        public void onError(String error) {
                        }
                    });
                }

                Toast.makeText(MainActivity.this, "Błąd API Warszawy. Ponawiam za 10s...", Toast.LENGTH_LONG).show();
                startAutomaticRetry();
            }
        });
    }

    /**
     * Uruchamia automatyczne ponawianie zapytania co 10 sekund w przypadku błędu pobierania.
     */
    private void startAutomaticRetry() {
        stopAutomaticRetry();

        retryRunnable = () -> {
            Log.d(TAG, "Minęło 10 sekund! Uruchamiam ponowne zapytanie do serwera...");
            fetchDefibrillatorsData();
        };

        autoRetryHandler.postDelayed(retryRunnable, 10000);
    }

    /**
     * Zatrzymuje harmonogram ponawiania zapytań w Handlera.
     */
    private void stopAutomaticRetry() {
        if (retryRunnable != null) {
            autoRetryHandler.removeCallbacks(retryRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutomaticRetry();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        mMap.setOnMarkerClickListener(marker -> {
            Defibrillator def = (Defibrillator) marker.getTag();

            if (def != null && def.getProperties() != null) {
                Intent intent = new Intent(MainActivity.this, DefibrillatorDetailsActivity.class);
                Defibrillator.Properties props = def.getProperties();

                intent.putExtra("aed_id", props.getDefibrillatorId());
                intent.putExtra("aed_name", props.getLocationObjectName());
                intent.putExtra("aed_street", props.getLocationStreet());
                intent.putExtra("aed_building", props.getLocationBuilding());
                intent.putExtra("aed_postcode", props.getLocationPostcode());
                intent.putExtra("aed_city", props.getLocationCity());
                intent.putExtra("aed_avail", props.getDeviceAvailability());
                intent.putExtra("aed_access_desc", props.getDeviceAccessDescription());
                intent.putExtra("aed_device_location", props.getDeviceLocation());
                intent.putExtra("aed_loc_desc", props.getLocationDescription());
                intent.putExtra("aed_public_access", props.getDevicePublicAccess());
                intent.putExtra("aed_manufacturer", props.getDeviceManufacturer());
                intent.putExtra("aed_desc", props.getDeviceDescription());

                startActivity(intent);
            }
            return true;
        });

        if (downloadedDefibrillators != null) {
            displayDefibrillatorsOnMap();
        }

        // Obsługa wybranej dzielnicy przekazanej ze StartActivity
        String district = getIntent().getStringExtra("SELECTED_DISTRICT");

        if (district != null) {
            LatLng targetLocation;
            float zoomLevel = 13.0f;

            switch (district) {
                case "Bemowo":
                    targetLocation = new LatLng(52.2546, 20.9084);
                    break;
                case "Białołęka":
                    targetLocation = new LatLng(52.3344, 20.9872);
                    break;
                case "Bielany":
                    targetLocation = new LatLng(52.2898, 20.9358);
                    break;
                case "Mokotów":
                    targetLocation = new LatLng(52.1939, 21.0315);
                    break;
                case "Ochota":
                    targetLocation = new LatLng(52.2206, 20.9734);
                    break;
                case "Praga-Północ":
                    targetLocation = new LatLng(52.2551, 21.0368);
                    break;
                case "Praga-Południe":
                    targetLocation = new LatLng(52.2393, 21.0845);
                    break;
                case "Rembertów":
                    targetLocation = new LatLng(52.2587, 21.1638);
                    break;
                case "Śródmieście":
                    targetLocation = new LatLng(52.2319, 21.0067);
                    break;
                case "Targówek":
                    targetLocation = new LatLng(52.2910, 21.0485);
                    break;
                case "Ursus":
                    targetLocation = new LatLng(52.1976, 20.8833);
                    break;
                case "Ursynów":
                    targetLocation = new LatLng(52.1485, 21.0453);
                    break;
                case "Wawer":
                    targetLocation = new LatLng(52.1960, 21.1777);
                    break;
                case "Wesoła":
                    targetLocation = new LatLng(52.2548, 21.2238);
                    break;
                case "Wilanów":
                    targetLocation = new LatLng(52.1657, 21.0909);
                    break;
                case "Włochy":
                    targetLocation = new LatLng(52.1884, 20.9485);
                    break;
                case "Wola":
                    targetLocation = new LatLng(52.2361, 20.9575);
                    break;
                case "Żoliborz":
                    targetLocation = new LatLng(52.2685, 20.9822);
                    break;
                default:
                    targetLocation = new LatLng(52.237049, 21.017532);
                    zoomLevel = 11.0f;
                    break;
            }

            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(targetLocation, zoomLevel));
        } else {
            LatLng warszawa = new LatLng(52.237049, 21.017532);
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(warszawa, 11f));
        }
    }

    /**
     * Czyści obecne punkty na mapie i nakłada aktualnie pobrane defibrylatory AED.
     */
    private void displayDefibrillatorsOnMap() {
        if (mMap == null || downloadedDefibrillators == null) return;

        mMap.clear();

        for (Defibrillator def : downloadedDefibrillators) {
            if (def != null && def.getGeometry() != null &&
                    def.getGeometry().getCoordinates() != null &&
                    !def.getGeometry().getCoordinates().isEmpty()) {

                List<Double> coords = def.getGeometry().getCoordinates().get(0);

                if (coords != null && coords.size() >= 2) {
                    double lon = coords.get(0);
                    double lat = coords.get(1);

                    LatLng position = new LatLng(lat, lon);

                    Defibrillator.Properties props = def.getProperties();
                    String title = "AED";
                    String snippet = "";
                    if (props != null) {
                        if (props.getLocationObjectName() != null && !props.getLocationObjectName().trim().isEmpty()) {
                            title = props.getLocationObjectName();
                        } else if (props.getLocationStreet() != null && !props.getLocationStreet().trim().isEmpty()) {
                            title = "AED ul. " + props.getLocationStreet();
                        }
                        if (props.getDeviceLocation() != null) {
                            snippet = props.getDeviceLocation();
                        }
                    }

                    Marker marker = mMap.addMarker(new MarkerOptions()
                            .position(position)
                            .title(title)
                            .snippet(snippet));

                    if (marker != null) {
                        marker.setTag(def);
                    }
                }
            }
        }
    }
}