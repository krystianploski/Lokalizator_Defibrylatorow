package com.example.defibrillatorlocator.ui.map;

import android.content.res.ColorStateList;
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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.navigation.DetailsNavArgs;
import com.example.defibrillatorlocator.navigation.MapNavArgs;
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

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Fragment presenting main AED interactive map using MVVM architecture and SafeArgs navigation with Hilt injection.
 */
@AndroidEntryPoint
public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "MapFragment";

    private MainViewModel viewModel;
    private GoogleMap mMap;
    private List<Defibrillator> downloadedDefibrillators;
    private BitmapDescriptor customMarkerIcon;
    private BitmapDescriptor favoriteMarkerIcon;
    private Button btnFilterFavorites;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        btnFilterFavorites = view.findViewById(R.id.btnFilterFavorites);

        if (btnFilterFavorites != null) {
            btnFilterFavorites.setOnClickListener(v -> viewModel.toggleFavoritesFilter());
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.mapFragmentContainer);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        viewModel.getDefibrillatorsLiveData().observe(getViewLifecycleOwner(), defibrillators -> {
            if (defibrillators != null) {
                downloadedDefibrillators = defibrillators;
                if (mMap != null) {
                    displayDefibrillatorsOnMap();
                }
            }
        });

        viewModel.getIsFavoritesFilterActiveLiveData().observe(getViewLifecycleOwner(), filterActive -> {
            boolean active = Boolean.TRUE.equals(filterActive);
            if (btnFilterFavorites != null && getContext() != null) {
                if (active) {
                    btnFilterFavorites.setText(R.string.filter_favorites);
                    btnFilterFavorites.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E65100")));
                } else {
                    btnFilterFavorites.setText(R.string.filter_all);
                    btnFilterFavorites.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(getContext(), R.color.aed_green)));
                }
            }

            if (active && downloadedDefibrillators != null) {
                boolean hasFavorites = false;
                for (Defibrillator def : downloadedDefibrillators) {
                    if (def != null && def.isFavorite()) {
                        hasFavorites = true;
                        break;
                    }
                }
                if (!hasFavorites && getContext() != null) {
                    CustomToast.show(getContext(), "Brak ulubionych lokalizacji AED. Dodaj je w szczegółach.", Toast.LENGTH_LONG);
                }
            }

            if (mMap != null) {
                displayDefibrillatorsOnMap();
            }
        });

        viewModel.getToastEventLiveData().observe(getViewLifecycleOwner(), event -> {
            if (event != null) {
                String message = event.getContentIfNotHandled();
                if (message != null && !message.isEmpty() && getContext() != null) {
                    CustomToast.show(getContext(), message, Toast.LENGTH_LONG);
                }
            }
        });

        Log.d(TAG, "MapFragment onViewCreated. Fetching defibrillators...");
        viewModel.fetchDefibrillators();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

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

        mMap.setOnMarkerClickListener(marker -> {
            Defibrillator def = (Defibrillator) marker.getTag();
            if (def != null) {
                DetailsNavArgs navArgs = new DetailsNavArgs(def);
                NavHostFragment.findNavController(MapFragment.this)
                        .navigate(R.id.action_mapFragment_to_defibrillatorDetailsFragment, navArgs.toBundle());
            }
            return true;
        });

        if (downloadedDefibrillators != null) {
            displayDefibrillatorsOnMap();
        }

        MapNavArgs args = MapNavArgs.fromBundle(getArguments());
        LatLng targetLocation;
        float zoomLevel;

        if (args.isHasCustomCamera()) {
            targetLocation = new LatLng(args.getCameraLat(), args.getCameraLng());
            zoomLevel = args.getCameraZoom();
        } else {
            String district = args.getSelectedDistrict();
            targetLocation = DistrictUtils.getDistrictCenter(district);
            zoomLevel = DistrictUtils.getDistrictZoom(district);
        }

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(targetLocation, zoomLevel));
    }

    private BitmapDescriptor getCustomMarkerIcon(boolean isFavorite) {
        if (isFavorite) {
            if (favoriteMarkerIcon == null && getContext() != null) {
                favoriteMarkerIcon = createMarkerBitmap(true);
            }
            return favoriteMarkerIcon;
        } else {
            if (customMarkerIcon == null && getContext() != null) {
                customMarkerIcon = createMarkerBitmap(false);
            }
            return customMarkerIcon;
        }
    }

    private BitmapDescriptor createMarkerBitmap(boolean isFavorite) {
        try {
            Bitmap rawBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.aed_on_map_icon);
            if (rawBitmap != null) {
                int sizePx = (int) (48 * getResources().getDisplayMetrics().density);
                Bitmap scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true);

                if (!isFavorite) {
                    return BitmapDescriptorFactory.fromBitmap(scaledBitmap);
                }

                Bitmap resultBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(resultBitmap);
                canvas.drawBitmap(scaledBitmap, 0, 0, null);

                int badgeRadius = (int) (10 * getResources().getDisplayMetrics().density);
                int badgeCenterX = sizePx - badgeRadius;
                int badgeCenterY = badgeRadius;

                Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                circlePaint.setColor(Color.parseColor("#FFD700"));
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, circlePaint);

                Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                borderPaint.setStyle(Paint.Style.STROKE);
                borderPaint.setColor(Color.WHITE);
                borderPaint.setStrokeWidth(3f);
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, borderPaint);

                Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                starPaint.setColor(Color.BLACK);
                starPaint.setTextSize(badgeRadius * 1.3f);
                starPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("★", badgeCenterX, badgeCenterY + (badgeRadius * 0.4f), starPaint);

                return BitmapDescriptorFactory.fromBitmap(resultBitmap);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating marker icon: " + e.getMessage());
        }
        return BitmapDescriptorFactory.defaultMarker(isFavorite ? BitmapDescriptorFactory.HUE_YELLOW : BitmapDescriptorFactory.HUE_RED);
    }

    private void displayDefibrillatorsOnMap() {
        if (mMap == null || downloadedDefibrillators == null) return;

        mMap.clear();
        boolean isFilterFavoritesOnly = Boolean.TRUE.equals(viewModel.getIsFavoritesFilterActiveLiveData().getValue());

        for (Defibrillator def : downloadedDefibrillators) {
            if (def == null) continue;
            if (isFilterFavoritesOnly && !def.isFavorite()) {
                continue;
            }

            if (def.getGeometry() != null &&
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

                    if (def.isFavorite()) {
                        title = "⭐ " + title;
                    }

                    BitmapDescriptor icon = getCustomMarkerIcon(def.isFavorite());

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
