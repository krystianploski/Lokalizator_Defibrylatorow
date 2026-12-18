package com.example.defibrillatorlocator.ui.district;

import android.annotation.SuppressLint;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.navigation.MapNavArgs;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Fragment allowing district selection with live interactive map preview with Hilt injection.
 */
@AndroidEntryPoint
public class DistrictSelectionFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "DistrictSelectionFrag";

    @Inject
    DefibrillatorRepository repository;

    private GoogleMap previewMap;
    private Spinner districtSpinner;
    private Button btnStartMap;
    private ScrollView scrollViewDistrict;
    private View mapTouchOverlay;
    private final Map<String, BitmapDescriptor> markerIconCache = new HashMap<>();
    private List<Defibrillator> cachedDefibrillators;
    private String currentSelectedDistrict;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_district_selection, container, false);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        scrollViewDistrict = view.findViewById(R.id.scrollViewDistrict);
        mapTouchOverlay = view.findViewById(R.id.mapTouchOverlay);
        districtSpinner = view.findViewById(R.id.spinnerDistrict);
        btnStartMap = view.findViewById(R.id.btnStartMap);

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

        if (getContext() != null) {
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                    getContext(),
                    R.array.warsaw_districts,
                    R.layout.spinner_item
            );
            adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
            districtSpinner.setAdapter(adapter);
        }

        btnStartMap.setEnabled(false);

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.previewMapFragmentContainer);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        districtSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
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
                CustomToast.show(getContext(), "Proszę wybrać dzielnicę");
                return;
            }

            String selectedDistrict = districtSpinner.getSelectedItem().toString();
            if (selectedDistrict.equals("Wybierz dzielnicę...")) {
                CustomToast.show(getContext(), "Proszę wybrać dzielnicę");
                return;
            }

            boolean hasCustom = false;
            double lat = 52.237049;
            double lng = 21.017532;
            float zoom = 11.0f;

            if (previewMap != null) {
                CameraPosition cameraPosition = previewMap.getCameraPosition();
                hasCustom = true;
                lat = cameraPosition.target.latitude;
                lng = cameraPosition.target.longitude;
                zoom = cameraPosition.zoom;
            }

            MapNavArgs navArgs = new MapNavArgs(selectedDistrict, hasCustom, lat, lng, zoom);

            NavHostFragment.findNavController(DistrictSelectionFragment.this)
                    .navigate(R.id.action_districtSelectionFragment_to_mapFragment, navArgs.toBundle());
        });

        loadDefibrillatorDataForPreview();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        previewMap = googleMap;

        if (getContext() != null) {
            int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            if (currentNightMode == Configuration.UI_MODE_NIGHT_YES) {
                try {
                    boolean success = googleMap.setMapStyle(
                            MapStyleOptions.loadRawResourceStyle(getContext(), R.raw.map_style_dark));
                    if (!success) {
                        Log.e(TAG, "Parsing dark map style failed.");
                    }
                } catch (Resources.NotFoundException e) {
                    Log.e(TAG, "Dark map style resource not found", e);
                }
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
        DefibrillatorRepository repo = repository != null ? repository : DefibrillatorRepository.getInstance();
        if (repo.hasCachedData()) {
            cachedDefibrillators = repo.getCachedDefibrillators();
            updatePreviewMapForDistrict(currentSelectedDistrict);
        } else {
            repo.fetchAllDefibrillators(BuildConfig.WARSAW_API_KEY, new DefibrillatorRepository.OnDataReadyCallback() {
                @Override
                public void onSuccess(List<Defibrillator> defibrillators) {
                    cachedDefibrillators = defibrillators;
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> updatePreviewMapForDistrict(currentSelectedDistrict));
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    Log.e(TAG, "Preview data load error: " + errorMessage);
                }
            });
        }
    }

    private boolean is24hAvailable(Defibrillator def) {
        if (def == null || def.getProperties() == null) return false;
        String avail = def.getProperties().getDeviceAvailability();
        if (avail == null) return false;
        String lower = avail.toLowerCase();
        return lower.contains("całodob") || lower.contains("24");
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
                    boolean is24h = is24hAvailable(def);

                    if (def.getProperties() != null) {
                        if (def.getProperties().getLocationObjectName() != null &&
                                !def.getProperties().getLocationObjectName().trim().isEmpty()) {
                            title = def.getProperties().getLocationObjectName();
                        } else if (def.getProperties().getLocationStreet() != null &&
                                !def.getProperties().getLocationStreet().trim().isEmpty()) {
                            title = "AED ul. " + def.getProperties().getLocationStreet();
                        }
                    }

                    if (def.isFavorite()) {
                        title = "⭐ " + title;
                    }

                    BitmapDescriptor icon = getCustomMarkerIcon(def.isFavorite(), is24h);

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

    private BitmapDescriptor getCustomMarkerIcon(boolean isFavorite, boolean is24h) {
        String cacheKey = (isFavorite ? "fav_" : "norm_") + (is24h ? "24h" : "lim");
        if (!markerIconCache.containsKey(cacheKey) && getContext() != null) {
            BitmapDescriptor descriptor = createMarkerBitmap(isFavorite, is24h, 36);
            if (descriptor != null) {
                markerIconCache.put(cacheKey, descriptor);
            }
        }
        return markerIconCache.get(cacheKey);
    }

    private BitmapDescriptor createMarkerBitmap(boolean isFavorite, boolean is24h, int sizeDp) {
        try {
            Bitmap rawBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.aed_on_map_icon);
            if (rawBitmap != null) {
                float density = getResources().getDisplayMetrics().density;
                int sizePx = (int) (sizeDp * density);
                int paddingPx = (int) (3 * density);
                int totalWidth = sizePx + paddingPx * 2;
                int totalHeight = sizePx + paddingPx * 2;

                Bitmap resultBitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(resultBitmap);

                float centerX = totalWidth / 2f;
                float centerY = totalHeight / 2f;

                Paint bgCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                bgCirclePaint.setColor(Color.WHITE);
                canvas.drawCircle(centerX, centerY, (sizePx / 2f) + paddingPx, bgCirclePaint);

                Paint bgBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                bgBorderPaint.setStyle(Paint.Style.STROKE);
                bgBorderPaint.setColor(is24h ? Color.parseColor("#0DA858") : Color.parseColor("#FF9800"));
                bgBorderPaint.setStrokeWidth(2.5f * density);
                canvas.drawCircle(centerX, centerY, (sizePx / 2f) + paddingPx - (1.2f * density), bgBorderPaint);

                Bitmap scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true);
                canvas.drawBitmap(scaledBitmap, paddingPx, paddingPx, null);

                if (isFavorite) {
                    float starRadius = 7f * density;
                    float starCenterX = totalWidth - starRadius;
                    float starCenterY = starRadius;

                    Paint starBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starBgPaint.setColor(Color.parseColor("#FFD700"));
                    canvas.drawCircle(starCenterX, starCenterY, starRadius, starBgPaint);

                    Paint starBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starBorderPaint.setStyle(Paint.Style.STROKE);
                    starBorderPaint.setColor(Color.WHITE);
                    starBorderPaint.setStrokeWidth(1.5f * density);
                    canvas.drawCircle(starCenterX, starCenterY, starRadius, starBorderPaint);

                    Paint starTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starTextPaint.setColor(Color.BLACK);
                    starTextPaint.setTextSize(starRadius * 1.3f);
                    starTextPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("★", starCenterX, starCenterY + (starRadius * 0.4f), starTextPaint);
                }

                float badgeRadius = 6.5f * density;
                float badgeCenterX = badgeRadius;
                float badgeCenterY = totalHeight - badgeRadius;

                Paint availBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availBgPaint.setColor(is24h ? Color.parseColor("#2E7D32") : Color.parseColor("#E65100"));
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, availBgPaint);

                Paint availBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availBorderPaint.setStyle(Paint.Style.STROKE);
                availBorderPaint.setColor(Color.WHITE);
                availBorderPaint.setStrokeWidth(1.5f * density);
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, availBorderPaint);

                Paint availTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availTextPaint.setColor(Color.WHITE);
                availTextPaint.setTextSize(badgeRadius * 1.1f);
                availTextPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(is24h ? "24h" : "⏰", badgeCenterX, badgeCenterY + (badgeRadius * 0.35f), availTextPaint);

                return BitmapDescriptorFactory.fromBitmap(resultBitmap);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating preview marker icon: " + e.getMessage());
        }
        return BitmapDescriptorFactory.defaultMarker(isFavorite ? BitmapDescriptorFactory.HUE_YELLOW : (is24h ? BitmapDescriptorFactory.HUE_GREEN : BitmapDescriptorFactory.HUE_RED));
    }
}