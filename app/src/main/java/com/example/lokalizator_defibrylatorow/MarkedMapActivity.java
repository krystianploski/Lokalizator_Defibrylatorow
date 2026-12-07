package com.example.lokalizator_defibrylatorow;

import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

/**
 * Główna aktywność widoku mapy prezentująca lokalizacje defibrylatorów AED w zaimplementowanej architekturze MVVM.
 * <p>
 * Widok (View) odpowiada wyłącznie za:
 * <ul>
 *     <li>Inicjalizację komponentów interfejsu (Google Maps).</li>
 *     <li>Subskrybowanie strumieni {@link androidx.lifecycle.LiveData} z {@link MainViewModel}.</li>
 *     <li>Odrysowywanie markerów z własną ikoną aed_on_map_icon na mapie.</li>
 *     <li>Obsługę interakcji użytkownika (kliknięcie w marker, nawigacja do szczegółów).</li>
 * </ul>
 * Logika pobierania danych, retrying oraz stan obrotu ekranu są w całości zarządzane przez {@link MainViewModel}.
 */
public class MarkedMapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "MarkedMapActivity";

    private MainViewModel viewModel;
    private GoogleMap mMap;
    private List<Defibrillator> downloadedDefibrillators;
    private BitmapDescriptor customMarkerIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicjalizacja ViewModelu w oparciu o ViewModelProvider
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Subskrypcja LiveData dla danych defibrylatorów
        viewModel.getDefibrillatorsLiveData().observe(this, defibrillators -> {
            if (defibrillators != null) {
                downloadedDefibrillators = defibrillators;
                if (mMap != null) {
                    displayDefibrillatorsOnMap();
                }
            }
        });

        // Subskrypcja komunikatów Toast z ViewModelu z własną ikoną AED
        viewModel.getToastMessageLiveData().observe(this, message -> {
            if (message != null && !message.isEmpty()) {
                CustomToast.show(MarkedMapActivity.this, message);
            }
        });

        Log.d(TAG, "MarkedMapActivity utworzona. Inicjalizacja pobierania danych w ViewModel...");
        viewModel.fetchDefibrillators();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Dostosowanie stylu mapy w przypadku włączonego ciemnego motywu
        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (currentNightMode == Configuration.UI_MODE_NIGHT_YES) {
            try {
                boolean success = googleMap.setMapStyle(
                        MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark));
                if (!success) {
                    Log.e(TAG, "Parsowanie stylu mapy ciemnej nie powiodło się.");
                }
            } catch (Resources.NotFoundException e) {
                Log.e(TAG, "Nie znaleziono pliku stylu ciemnego motywu mapy", e);
            }
        }

        mMap.setOnMarkerClickListener(marker -> {
            Defibrillator def = (Defibrillator) marker.getTag();

            if (def != null && def.getProperties() != null) {
                Intent intent = new Intent(MarkedMapActivity.this, DefibrillatorDetailsActivity.class);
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

        // Obsługa wybranej dzielnicy przekazanej ze DistrictSelectionActivity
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
     * Zwraca lub tworzy przeskalowaną ikonę markerów z pliku aed_on_map_icon.png.
     */
    private BitmapDescriptor getCustomMarkerIcon() {
        if (customMarkerIcon == null) {
            try {
                Bitmap rawBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.aed_on_map_icon);
                if (rawBitmap != null) {
                    int sizePx = (int) (48 * getResources().getDisplayMetrics().density);
                    Bitmap scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true);
                    customMarkerIcon = BitmapDescriptorFactory.fromBitmap(scaledBitmap);
                }
            } catch (Exception e) {
                Log.e(TAG, "Błąd podczas wczytywania ikony markera AED: " + e.getMessage());
            }
        }
        return customMarkerIcon;
    }

    /**
     * Czyści obecne punkty na mapie i nakłada aktualnie pobrane defibrylatory AED z własną ikoną aed_on_map_icon.
     */
    private void displayDefibrillatorsOnMap() {
        if (mMap == null || downloadedDefibrillators == null) return;

        mMap.clear();

        BitmapDescriptor icon = getCustomMarkerIcon();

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

                    MarkerOptions markerOptions = new MarkerOptions()
                            .position(position)
                            .title(title)
                            .snippet(snippet);

                    if (icon != null) {
                        markerOptions.icon(icon);
                    }

                    Marker marker = mMap.addMarker(markerOptions);

                    if (marker != null) {
                        marker.setTag(def);
                    }
                }
            }
        }
    }
}