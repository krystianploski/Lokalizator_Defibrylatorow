package com.example.defibrillatorlocator.ui.map;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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

/**
 * Fragment presenting main AED interactive map using MVVM architecture and SafeArgs navigation.
 */
public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "MapFragment";

    private MainViewModel viewModel;
    private GoogleMap mMap;
    private List<Defibrillator> downloadedDefibrillators;
    private BitmapDescriptor customMarkerIcon;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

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

        viewModel.getToastEventLiveData().observe(getViewLifecycleOwner(), event -> {
            if (event != null) {
                String message = event.getContentIfNotHandled();
                if (message != null && !message.isEmpty() && getContext() != null) {
                    CustomToast.show(getContext(), message);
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

    private BitmapDescriptor getCustomMarkerIcon() {
        if (customMarkerIcon == null && getContext() != null) {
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