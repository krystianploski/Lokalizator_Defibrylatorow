package com.example.defibrillatorlocator.ui.details;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.model.Defibrillator;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.navigation.DetailsNavArgs;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Fragment presenting detailed information about a selected AED device using SafeArgs and Hilt injection.
 */
@AndroidEntryPoint
public class DefibrillatorDetailsFragment extends Fragment {

    @Inject
    DefibrillatorRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_defibrillator_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View headerCardView = view.findViewById(R.id.headerCardView);
        NestedScrollView nestedScrollViewDetails = view.findViewById(R.id.nestedScrollViewDetails);
        TextView tvTitle = view.findViewById(R.id.tvDetailsTitle);
        TextView tvId = view.findViewById(R.id.tvDetailsId);
        TextView tvAddress = view.findViewById(R.id.tvDetailsAddress);
        TextView tvCity = view.findViewById(R.id.tvDetailsCity);
        TextView tvAvailability = view.findViewById(R.id.tvDetailsAvailability);
        TextView tvAccessDescription = view.findViewById(R.id.tvDetailsAccessDescription);
        TextView tvDeviceLocation = view.findViewById(R.id.tvDetailsDeviceLocation);
        TextView tvLocationDescription = view.findViewById(R.id.tvDetailsLocationDescription);
        TextView tvPublicAccess = view.findViewById(R.id.tvDetailsPublicAccess);
        TextView tvManufacturer = view.findViewById(R.id.tvDetailsManufacturer);
        TextView tvDescription = view.findViewById(R.id.tvDetailsDescription);
        Button btnToggleFavorite = view.findViewById(R.id.btnToggleFavorite);
        Button btnBack = view.findViewById(R.id.btnBack);

        setupRubberBouncingEffect(headerCardView, btnBack, nestedScrollViewDetails);

        DetailsNavArgs args = DetailsNavArgs.fromBundle(getArguments());
        Defibrillator def = args.getDefibrillator();

        if (def != null) {
            updateFavoriteButtonState(btnToggleFavorite, def.isFavorite());

            if (btnToggleFavorite != null) {
                btnToggleFavorite.setOnClickListener(v -> {
                    boolean newFavState = !def.isFavorite();
                    DefibrillatorRepository repo = repository != null ? repository : DefibrillatorRepository.getInstance();
                    repo.setFavoriteStatus(def, newFavState, () -> {
                        if (getContext() != null) {
                            String msg = newFavState ? "Dodano lokalizację AED do ulubionych ⭐" : "Usunięto z ulubionych";
                            com.example.defibrillatorlocator.util.CustomToast.show(getContext(), msg);
                        }
                        updateFavoriteButtonState(btnToggleFavorite, newFavState);
                    });
                });
            }
        }

        if (def != null && def.getProperties() != null) {
            Defibrillator.Properties props = def.getProperties();

            String id = props.getDefibrillatorId() != null ? props.getDefibrillatorId() : "Brak ID";
            String name = props.getLocationObjectName() != null ? props.getLocationObjectName() : "Nieznany obiekt";
            String street = props.getLocationStreet() != null ? props.getLocationStreet() : "Brak adresu";
            String building = props.getLocationBuilding() != null ? props.getLocationBuilding() : "";
            String postcode = props.getLocationPostcode() != null ? props.getLocationPostcode() : "00-000";
            String city = props.getLocationCity() != null ? props.getLocationCity() : "Warszawa";

            String avail = props.getDeviceAvailability() != null ? props.getDeviceAvailability() : "Brak danych";
            String accessDesc = props.getDeviceAccessDescription() != null ? props.getDeviceAccessDescription() : "Brak szczegółów";
            String devLocation = props.getDeviceLocation() != null ? props.getDeviceLocation() : "Brak danych";
            String locDesc = props.getLocationDescription() != null ? props.getLocationDescription() : "Brak dokładnego opisu";
            String publicAccess = props.getDevicePublicAccess() != null ? props.getDevicePublicAccess() : "Brak danych";
            String manufacturer = props.getDeviceManufacturer() != null ? props.getDeviceManufacturer() : "Nieznany";
            String desc = props.getDeviceDescription() != null ? props.getDeviceDescription() : "Brak dodatkowego opisu";

            if (tvTitle != null) tvTitle.setText(name);
            if (tvId != null) tvId.setText(getString(R.string.id_urzadzenia_format, id));

            if (tvAddress != null) {
                tvAddress.setText(building.isEmpty() ? "ul. " + street : "ul. " + street + " " + building);
            }

            if (tvCity != null) tvCity.setText(String.format("%s %s", postcode, city));

            if (tvAvailability != null) {
                boolean is24h = avail.toLowerCase().contains("całodob") || avail.contains("24");
                if (is24h) {
                    tvAvailability.setText(String.format("✓ %s", getString(R.string.dostepny_calodobowo)));
                    tvAvailability.setTextColor(Color.parseColor("#2E7D32"));
                    tvAvailability.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
                } else {
                    tvAvailability.setText(String.format("⏰ %s (%s)", getString(R.string.dostepnosc_ograniczona), avail));
                    tvAvailability.setTextColor(Color.parseColor("#E65100"));
                    tvAvailability.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
                }
            }

            if (tvAccessDescription != null) tvAccessDescription.setText(accessDesc);
            if (tvDeviceLocation != null) tvDeviceLocation.setText(devLocation);
            if (tvLocationDescription != null) tvLocationDescription.setText(locDesc);
            if (tvPublicAccess != null) tvPublicAccess.setText(publicAccess);
            if (tvManufacturer != null) tvManufacturer.setText(manufacturer);
            if (tvDescription != null) tvDescription.setText(desc);
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> NavHostFragment.findNavController(DefibrillatorDetailsFragment.this).navigateUp());
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupRubberBouncingEffect(View headerCard, View btnBack, NestedScrollView scrollView) {
        if (scrollView == null) return;

        final float[] initialY = {0f};

        scrollView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialY[0] = event.getRawY();
                    break;
                case MotionEvent.ACTION_MOVE:
                    float deltaY = event.getRawY() - initialY[0];

                    boolean canScrollUp = scrollView.canScrollVertically(-1);
                    boolean canScrollDown = scrollView.canScrollVertically(1);

                    if (!canScrollUp && deltaY > 0) {
                        float elasticOffset = Math.min(deltaY * 0.25f, 60f);
                        if (headerCard != null) {
                            headerCard.setTranslationY(elasticOffset);
                            headerCard.setScaleX(1f + (elasticOffset / 600f));
                            headerCard.setScaleY(1f + (elasticOffset / 600f));
                        }
                    } else if (!canScrollDown && deltaY < 0) {
                        float elasticOffset = Math.max(deltaY * 0.25f, -60f);
                        if (btnBack != null) {
                            btnBack.setTranslationY(elasticOffset);
                            btnBack.setScaleX(1f - (elasticOffset / 600f));
                        }
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (headerCard != null) {
                        headerCard.animate()
                                .translationY(0f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(350)
                                .setInterpolator(new OvershootInterpolator(2.5f))
                                .start();
                    }
                    if (btnBack != null) {
                        btnBack.animate()
                                .translationY(0f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(350)
                                .setInterpolator(new OvershootInterpolator(2.5f))
                                .start();
                    }
                    break;
            }
            return false;
        });
    }

    private void updateFavoriteButtonState(Button btn, boolean isFavorite) {
        if (btn == null) return;
        if (getContext() == null) return;

        if (isFavorite) {
            btn.setText(R.string.remove_from_favorites);
            btn.setTextColor(Color.parseColor("#D32F2F"));
        } else {
            btn.setText(R.string.add_to_favorites);
            btn.setTextColor(ContextCompat.getColor(getContext(), R.color.aed_green));
        }
    }
}