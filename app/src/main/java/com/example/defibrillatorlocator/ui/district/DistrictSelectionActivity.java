package com.example.defibrillatorlocator.ui.district;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.ui.map.MarkedMapActivity;
import com.example.defibrillatorlocator.util.CustomToast;
import com.example.defibrillatorlocator.util.DistrictUtils;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

/**
 * Entry activity allowing district selection with an interactive live map preview.
 */
public class DistrictSelectionActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "DistrictSelection";

    private GoogleMap previewMap;
    private Spinner districtSpinner;
    private Button btnStartMap;
    private ScrollView scrollViewDistrict;
    private View mapTouchOverlay;
    private BitmapDescriptor customMarkerIcon;
    private List<Defibrillator> cachedDefibrillators;
    private String currentSelectedDistrict;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_district_selection);

        scrollViewDistrict = findViewById(R.id.scrollViewDistrict);
        mapTouchOverlay = findViewById(R.id.mapTouchOverlay);
        districtSpinner = findViewById(R.id.spinnerDistrict);
        btnStartMap = findViewById(R.id.btnStartMap);

        if (mapTouchOverlay != null) {
            mapTouchOverlay.setOnTouchListener((v, event) -> {
                int action = event.getAction();
                if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                    if (scrollViewDistrict != null) {
                        scrollViewDistrict.requestDisallowInterceptTouchEvent(true);
                    }
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    if (scrollViewDistrict != null) {
                        scrollViewDistrict.requestDisallowInterceptTouchEvent(false);
                    }
                }
                return false;
            });
        }

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.warsaw_districts,
                R.layout.spinner_item
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        districtSpinner.setAdapter(adapter);

        btnStartMap.setEnabled(false);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.previewMapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        districtSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean isValidSelection = position > 0;
                btnStartMap.setEnabled(isValidSelection);

                if (parent.getItemAtPosition(position) != null) {
                    currentSelectedDistrict = parent.getItemAtPosition(position).toString();
                    updatePreviewMapForDistrict(currentSelectedDistrict);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                btnStartMap.setEnabled(false);
            }
        });

        btnStartMap.setOnClickListener(v -> {
            if (districtSpinner.getSelectedItem() == null) {
                CustomToast.show(DistrictSelectionActivity.this, "Proszę wybrać dzielnicę");
                return;
            }

            String selectedDistrict = districtSpinner.getSelectedItem().toString();

            if (selectedDistrict.equals("Wybierz dzielnicę...")) {
                CustomToast.show(DistrictSelectionActivity.this, "Proszę wybrać dzielnicę");
                return;
            }

            Intent intent = new Intent(DistrictSelectionActivity.this, MarkedMapActivity.class);
            intent.putExtra("SELECTED_DISTRICT", selectedDistrict);

            if (previewMap != null) {
                CameraPosition cameraPosition = previewMap.getCameraPosition();
                intent.putExtra("HAS_CUSTOM_CAMERA", true);
                intent.putExtra("CAMERA_LAT", cameraPosition.target.latitude);
                intent.putExtra("CAMERA_LNG", cameraPosition.target.longitude);
                intent.putExtra("CAMERA_ZOOM", cameraPosition.zoom);
            }

            startActivity(intent);
        });

        loadDefibrillatorDataForPreview();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        previewMap = googleMap;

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

        previewMap.getUiSettings().setZoomControlsEnabled(true);
        previewMap.getUiSettings().setZoomGesturesEnabled(true);
        previewMap.getUiSettings().setScrollGesturesEnabled(true);
        previewMap.getUiSettings().setRotateGesturesEnabled(true);
        previewMap.getUiSettings().setTiltGesturesEnabled(true);
        previewMap.getUiSettings().setMapToolbarEnabled(false);

        LatLng initialCenter = DistrictUtils.getDistrictCenter(currentSelectedDistrict);
        float zoomLevel = DistrictUtils.getDistrictZoom(currentSelectedDistrict);
        previewMap.moveCamera(CameraUpdateFactory.newLatLngZoom(initialCenter, zoomLevel));

        updatePreviewMapForDistrict(currentSelectedDistrict);
    }

    private void loadDefibrillatorDataForPreview() {
        DefibrillatorRepository repo = DefibrillatorRepository.getInstance();
        if (repo.hasCachedData()) {
            cachedDefibrillators = repo.getCachedDefibrillators();
            updatePreviewMapForDistrict(currentSelectedDistrict);
        } else {
            repo.fetchAllDefibrillators(BuildConfig.WARSAW_API_KEY, new DefibrillatorRepository.OnDataReadyCallback() {
                @Override
                public void onSuccess(List<Defibrillator> defibrillators) {
                    cachedDefibrillators = defibrillators;
                    runOnUiThread(() -> updatePreviewMapForDistrict(currentSelectedDistrict));
                }

                @Override
                public void onError(String errorMessage) {
                    Log.e(TAG, "Preview data load error: " + errorMessage);
                }
            });
        }
    }

    private void updatePreviewMapForDistrict(String district) {
        if (previewMap == null) return;

        LatLng targetLocation = DistrictUtils.getDistrictCenter(district);
        float zoomLevel = DistrictUtils.getDistrictZoom(district);

        previewMap.animateCamera(CameraUpdateFactory.newLatLngZoom(targetLocation, zoomLevel));

        if (cachedDefibrillators == null || cachedDefibrillators.isEmpty()) {
            return;
        }

        previewMap.clear();

        List<Defibrillator> previewList = DistrictUtils.filterDefibrillatorsForDistrict(cachedDefibrillators, district, 15);
        BitmapDescriptor icon = getCustomMarkerIcon();

        for (Defibrillator def : previewList) {
            if (def != null && def.getGeometry() != null &&
                    def.getGeometry().getCoordinates() != null &&
                    !def.getGeometry().getCoordinates().isEmpty()) {

                List<Double> coords = def.getGeometry().getCoordinates().get(0);
                if (coords != null && coords.size() >= 2) {
                    double lon = coords.get(0);
                    double lat = coords.get(1);

                    LatLng position = new LatLng(lat, lon);

                    String title = "AED";
                    if (def.getProperties() != null) {
                        if (def.getProperties().getLocationObjectName() != null &&
                                !def.getProperties().getLocationObjectName().trim().isEmpty()) {
                            title = def.getProperties().getLocationObjectName();
                        } else if (def.getProperties().getLocationStreet() != null &&
                                !def.getProperties().getLocationStreet().trim().isEmpty()) {
                            title = "AED ul. " + def.getProperties().getLocationStreet();
                        }
                    }

                    MarkerOptions options = new MarkerOptions()
                            .position(position)
                            .title(title);

                    if (icon != null) {
                        options.icon(icon);
                    }

                    previewMap.addMarker(options);
                }
            }
        }
    }

    private BitmapDescriptor getCustomMarkerIcon() {
        if (customMarkerIcon == null) {
            try {
                Bitmap rawBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.aed_on_map_icon);
                if (rawBitmap != null) {
                    int sizePx = (int) (36 * getResources().getDisplayMetrics().density);
                    Bitmap scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true);
                    customMarkerIcon = BitmapDescriptorFactory.fromBitmap(scaledBitmap);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading marker icon: " + e.getMessage());
            }
        }
        return customMarkerIcon;
    }
}