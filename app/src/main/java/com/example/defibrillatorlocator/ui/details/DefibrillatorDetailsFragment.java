package com.example.defibrillatorlocator.ui.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
            if (tvId != null) tvId.setText("ID urządzenia: " + id);

            if (tvAddress != null) {
                tvAddress.setText(building.isEmpty() ? "ul. " + street : "ul. " + street + " " + building);
            }

            if (tvCity != null) tvCity.setText(postcode + " " + city);

            if (tvAvailability != null) tvAvailability.setText(avail);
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

    private void updateFavoriteButtonState(Button btn, boolean isFavorite) {
        if (btn == null) return;
        if (isFavorite) {
            btn.setText(R.string.remove_from_favorites);
        } else {
            btn.setText(R.string.add_to_favorites);
        }
    }
}
