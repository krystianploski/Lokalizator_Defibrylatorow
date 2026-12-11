package com.example.defibrillatorlocator.ui.map;

import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.ui.details.DefibrillatorDetailsActivity;
import com.example.defibrillatorlocator.util.CustomToast;
import com.example.defibrillatorlocator.util.DistrictUtils;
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
 * Main map Activity presenting AED locations using MVVM pattern.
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
        setContentView(R.layout.activity_marked_map);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        viewModel.getDefibrillatorsLiveData().observe(this, defibrillators -> {
            if (defibrillators != null) {
                downloadedDefibrillators = defibrillators;
                if (mMap != null) {
                    displayDefibrillatorsOnMap();
                }
            }
        });

        viewModel.getToastEventLiveData().observe(this, event -> {
            if (event != null) {
                String message = event.getContentIfNotHandled();
                if (message != null && !message.isEmpty()) {
                    CustomToast.show(MarkedMapActivity.this, message);
                }
            }
        });

        Log.d(TAG, "MarkedMapActivity created. Initiating data fetch in ViewModel...");
        viewModel.fetchDefibrillators();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (currentNightMode == Configuration.UI_MODE_NIGHT_YES) {
            try {
                boolean success = googleMap.setMapStyle(
                        MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark));
                if (!success) {
                    Log.e(TAG, "Parsing dark map style failed.");
                }
            } catch (Resources.NotFoundException e) {
                Log.e(TAG, "Dark map style resource not found", e);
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

        Intent intent = getIntent();
        boolean hasCustomCamera = intent != null && intent.getBooleanExtra("HAS_CUSTOM_CAMERA", false);

        LatLng targetLocation;
        float zoomLevel;

        if (hasCustomCamera) {
            double lat = intent.getDoubleExtra("CAMERA_LAT", 52.237049);
            double lng = intent.getDoubleExtra("CAMERA_LNG", 21.017532);
            zoomLevel = intent.getFloatExtra("CAMERA_ZOOM", 13.0f);
            targetLocation = new LatLng(lat, lng);
        } else {
            String district = intent != null ? intent.getStringExtra("SELECTED_DISTRICT") : null;
            targetLocation = DistrictUtils.getDistrictCenter(district);
            zoomLevel = DistrictUtils.getDistrictZoom(district);
        }

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(targetLocation, zoomLevel));
    }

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
                Log.e(TAG, "Error loading AED marker icon: " + e.getMessage());
            }
        }
        return customMarkerIcon;
    }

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