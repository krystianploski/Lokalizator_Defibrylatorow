package com.example.defibrillatorlocator.ui.map;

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
import android.widget.Toast;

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
import com.google.android.material.chip.Chip;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Fragment presenting main AED interactive map using MVVM architecture and SafeArgs navigation with Hilt injection.
 */
@AndroidEntryPoint
public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "MapFragment";
    private static final Map<String, BitmapDescriptor> STATIC_MARKER_CACHE = new HashMap<>();

    private MainViewModel viewModel;
    private GoogleMap mMap;
    private List<Defibrillator> downloadedDefibrillators;

    private Chip chipAvailableNow;
    private Chip chipFilterFavorites;
    private Chip chipFilter24h;
    private Chip chipFilterOutside;
    private Chip chipFilterInside;
    private Chip chipFilterPublic;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        chipAvailableNow = view.findViewById(R.id.chipAvailableNow);
        chipFilterFavorites = view.findViewById(R.id.chipFilterFavorites);
        chipFilter24h = view.findViewById(R.id.chipFilter24h);
        chipFilterOutside = view.findViewById(R.id.chipFilterOutside);
        chipFilterInside = view.findViewById(R.id.chipFilterInside);
        chipFilterPublic = view.findViewById(R.id.chipFilterPublic);

        View.OnClickListener filterClickListener = v -> {
            if (mMap != null) {
                displayDefibrillatorsOnMap();
            }
        };

        if (chipAvailableNow != null) chipAvailableNow.setOnClickListener(filterClickListener);
        if (chipFilterFavorites != null) chipFilterFavorites.setOnClickListener(filterClickListener);
        if (chipFilter24h != null) chipFilter24h.setOnClickListener(filterClickListener);
        if (chipFilterOutside != null) chipFilterOutside.setOnClickListener(filterClickListener);
        if (chipFilterInside != null) chipFilterInside.setOnClickListener(filterClickListener);
        if (chipFilterPublic != null) chipFilterPublic.setOnClickListener(filterClickListener);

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
            boolean active = Objects.equals(Boolean.TRUE, filterActive);
            if (chipFilterFavorites != null && chipFilterFavorites.isChecked() != active) {
                chipFilterFavorites.setChecked(active);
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

        mMap.setOnCameraIdleListener(() -> {
            if (mMap != null && viewModel != null) {
                viewModel.setLastCameraPosition(mMap.getCameraPosition());
            }
        });

        mMap.setOnMarkerClickListener(marker -> {
            if (mMap != null && viewModel != null) {
                viewModel.setLastCameraPosition(mMap.getCameraPosition());
            }
            Defibrillator def = (Defibrillator) marker.getTag();
            if (def != null) {
                DetailsNavArgs navArgs = new DetailsNavArgs(def);
                NavHostFragment.findNavController(MapFragment.this)
                        .navigate(R.id.action_mapFragment_to_defibrillatorDetailsFragment, navArgs.toBundle());
            }
            return true;
        });

        mMap.setOnInfoWindowClickListener(marker -> {
            if (mMap != null && viewModel != null) {
                viewModel.setLastCameraPosition(mMap.getCameraPosition());
            }
            Defibrillator def = (Defibrillator) marker.getTag();
            if (def != null) {
                DetailsNavArgs navArgs = new DetailsNavArgs(def);
                NavHostFragment.findNavController(MapFragment.this)
                        .navigate(R.id.action_mapFragment_to_defibrillatorDetailsFragment, navArgs.toBundle());
            }
        });

        if (downloadedDefibrillators != null) {
            displayDefibrillatorsOnMap();
        }

        CameraPosition savedCameraPos = viewModel != null ? viewModel.getLastCameraPosition() : null;
        if (savedCameraPos != null) {
            mMap.moveCamera(CameraUpdateFactory.newCameraPosition(savedCameraPos));
        } else {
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
            if (viewModel != null) {
                viewModel.setLastCameraPosition(mMap.getCameraPosition());
            }
        }
    }

    private boolean matchesFilters(Defibrillator def) {
        if (def == null) return false;

        boolean isFav = chipFilterFavorites != null && chipFilterFavorites.isChecked();
        if (isFav && !def.isFavorite()) {
            return false;
        }

        boolean is24hFilter = chipFilter24h != null && chipFilter24h.isChecked();
        boolean is24hDev = is24hAvailable(def);
        if (is24hFilter && !is24hDev) {
            return false;
        }

        boolean isAvailNow = chipAvailableNow != null && chipAvailableNow.isChecked();
        if (isAvailNow && !isAvailableNow(def)) {
            return false;
        }

        Defibrillator.Properties props = def.getProperties();
        String loc = props != null && props.getDeviceLocation() != null ? props.getDeviceLocation().toLowerCase() : "";
        String pub = props != null && props.getDevicePublicAccess() != null ? props.getDevicePublicAccess().toLowerCase() : "";

        boolean isOutside = chipFilterOutside != null && chipFilterOutside.isChecked();
        if (isOutside && !(loc.contains("zewnątrz") || loc.contains("outdoor"))) {
            return false;
        }

        boolean isInside = chipFilterInside != null && chipFilterInside.isChecked();
        if (isInside && !(loc.contains("wewnątrz") || loc.contains("wewn") || loc.contains("indoor"))) {
            return false;
        }

        boolean isPublic = chipFilterPublic != null && chipFilterPublic.isChecked();
        if (isPublic && !pub.contains("publiczn") && !pub.contains("ogólnodostępn")) {
            return false;
        }

        return true;
    }

    private boolean is24hAvailable(Defibrillator def) {
        if (def == null || def.getProperties() == null) return false;
        String avail = def.getProperties().getDeviceAvailability();
        if (avail == null) return false;
        String lower = avail.toLowerCase();
        return lower.contains("całodob") || lower.contains("24");
    }

    private boolean isAvailableNow(Defibrillator def) {
        if (def == null || def.getProperties() == null) return false;
        if (is24hAvailable(def)) return true;

        String desc = def.getProperties().getDeviceAccessDescription();
        if (desc == null || desc.trim().isEmpty()) {
            Calendar cal = Calendar.getInstance();
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
            return dayOfWeek != Calendar.SATURDAY && dayOfWeek != Calendar.SUNDAY && hour >= 8 && hour < 18;
        }

        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);

        String lowerDesc = desc.toLowerCase();
        if ((dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY)
                && (lowerDesc.contains("pn-pt") || lowerDesc.contains("poniedziałek-piątek") || lowerDesc.contains("poniedzialek-piatek"))) {
            return false;
        }

        try {
            Pattern pattern = Pattern.compile("(\\d{1,2})[:.]\\d{2}\\s*-\\s*(\\d{1,2})[:.]\\d{2}");
            Matcher matcher = pattern.matcher(desc);
            if (matcher.find()) {
                int startHour = Integer.parseInt(Objects.requireNonNull(matcher.group(1)));
                int endHour = Integer.parseInt(Objects.requireNonNull(matcher.group(2)));
                return hour >= startHour && hour < endHour;
            }
        } catch (Exception ignored) {
        }

        return hour >= 8 && hour < 18;
    }

    private BitmapDescriptor getCustomMarkerIcon(boolean isFavorite, boolean is24h) {
        String cacheKey = (isFavorite ? "fav_" : "norm_") + (is24h ? "24h" : "lim");
        if (!STATIC_MARKER_CACHE.containsKey(cacheKey) && getContext() != null) {
            BitmapDescriptor descriptor = createMarkerBitmap(isFavorite, is24h);
            if (descriptor != null) {
                STATIC_MARKER_CACHE.put(cacheKey, descriptor);
            }
        }
        return STATIC_MARKER_CACHE.get(cacheKey);
    }

    private BitmapDescriptor createMarkerBitmap(boolean isFavorite, boolean is24h) {
        try {
            Bitmap rawBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.aed_on_map_icon);
            if (rawBitmap != null) {
                float density = getResources().getDisplayMetrics().density;
                int sizePx = (int) (48 * density);
                int paddingPx = (int) (4 * density);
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
                bgBorderPaint.setStrokeWidth(3f * density);
                canvas.drawCircle(centerX, centerY, (sizePx / 2f) + paddingPx - (1.5f * density), bgBorderPaint);

                Bitmap scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true);
                canvas.drawBitmap(scaledBitmap, paddingPx, paddingPx, null);

                if (isFavorite) {
                    float starRadius = 9f * density;
                    float starCenterX = totalWidth - starRadius;
                    float starCenterY = starRadius;

                    Paint starBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starBgPaint.setColor(Color.parseColor("#FFD700"));
                    canvas.drawCircle(starCenterX, starCenterY, starRadius, starBgPaint);

                    Paint starBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starBorderPaint.setStyle(Paint.Style.STROKE);
                    starBorderPaint.setColor(Color.WHITE);
                    starBorderPaint.setStrokeWidth(2f * density);
                    canvas.drawCircle(starCenterX, starCenterY, starRadius, starBorderPaint);

                    Paint starTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    starTextPaint.setColor(Color.BLACK);
                    starTextPaint.setTextSize(starRadius * 1.3f);
                    starTextPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("★", starCenterX, starCenterY + (starRadius * 0.4f), starTextPaint);
                }

                float badgeRadius = 8f * density;
                float badgeCenterX = badgeRadius;
                float badgeCenterY = totalHeight - badgeRadius;

                Paint availBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availBgPaint.setColor(is24h ? Color.parseColor("#2E7D32") : Color.parseColor("#E65100"));
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, availBgPaint);

                Paint availBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availBorderPaint.setStyle(Paint.Style.STROKE);
                availBorderPaint.setColor(Color.WHITE);
                availBorderPaint.setStrokeWidth(2f * density);
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, availBorderPaint);

                Paint availTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                availTextPaint.setColor(Color.WHITE);
                availTextPaint.setTextSize(badgeRadius * 1.1f);
                availTextPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(is24h ? "24h" : "⏰", badgeCenterX, badgeCenterY + (badgeRadius * 0.35f), availTextPaint);

                return BitmapDescriptorFactory.fromBitmap(resultBitmap);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating marker icon: " + e.getMessage());
        }
        return BitmapDescriptorFactory.defaultMarker(isFavorite ? BitmapDescriptorFactory.HUE_YELLOW : (is24h ? BitmapDescriptorFactory.HUE_GREEN : BitmapDescriptorFactory.HUE_RED));
    }

    private void displayDefibrillatorsOnMap() {
        if (mMap == null || downloadedDefibrillators == null) return;

        mMap.clear();
        int matchedCount = 0;

        for (Defibrillator def : downloadedDefibrillators) {
            if (def == null) continue;
            if (!matchesFilters(def)) {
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
                    boolean is24h = is24hAvailable(def);

                    if (props != null) {
                        if (props.getLocationObjectName() != null && !props.getLocationObjectName().trim().isEmpty()) {
                            title = props.getLocationObjectName();
                        } else if (props.getLocationStreet() != null && !props.getLocationStreet().trim().isEmpty()) {
                            title = "AED ul. " + props.getLocationStreet();
                        }

                        String locText = props.getDeviceLocation() != null ? props.getDeviceLocation() : "";
                        String availTag = is24h ? "[24/7 🟢]" : "[Godziny ograniczone 🟠]";
                        snippet = locText.isEmpty() ? availTag : availTag + " " + locText;
                    }

                    if (def.isFavorite()) {
                        title = "⭐ " + title;
                    }

                    BitmapDescriptor icon = getCustomMarkerIcon(def.isFavorite(), is24h);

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
                    matchedCount++;
                }
            }
        }

        if (matchedCount == 0 && getContext() != null && isAnyFilterActive()) {
            CustomToast.show(getContext(), "Brak defibrylatorów AED spełniających wybrane kryteria.");
        }
    }

    private boolean isAnyFilterActive() {
        return (chipAvailableNow != null && chipAvailableNow.isChecked()) ||
                (chipFilterFavorites != null && chipFilterFavorites.isChecked()) ||
                (chipFilter24h != null && chipFilter24h.isChecked()) ||
                (chipFilterOutside != null && chipFilterOutside.isChecked()) ||
                (chipFilterInside != null && chipFilterInside.isChecked()) ||
                (chipFilterPublic != null && chipFilterPublic.isChecked());
    }
}