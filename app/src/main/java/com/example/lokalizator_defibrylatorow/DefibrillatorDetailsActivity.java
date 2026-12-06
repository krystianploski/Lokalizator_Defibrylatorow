package com.example.lokalizator_defibrylatorow;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Aktywność prezentująca pełne i szczegółowe informacje o wybranym urządzeniu AED.
 * <p>
 * Odbiera szczegółowe dane przekazane w {@link Bundle} z widoku mapy {@link MarkedMapActivity}
 * i uzupełnia dynamicznie elementy interfejsu użytkownika z widoku {@code activity_defibrillator_details.xml}.
 * </p>
 */
public class DefibrillatorDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_defibrillator_details);

        TextView tvTitle = findViewById(R.id.tvDetailsTitle);
        TextView tvId = findViewById(R.id.tvDetailsId);
        TextView tvAddress = findViewById(R.id.tvDetailsAddress);
        TextView tvCity = findViewById(R.id.tvDetailsCity);
        TextView tvAvailability = findViewById(R.id.tvDetailsAvailability);
        TextView tvAccessDescription = findViewById(R.id.tvDetailsAccessDescription);
        TextView tvDeviceLocation = findViewById(R.id.tvDetailsDeviceLocation);
        TextView tvLocationDescription = findViewById(R.id.tvDetailsLocationDescription);
        TextView tvPublicAccess = findViewById(R.id.tvDetailsPublicAccess);
        TextView tvManufacturer = findViewById(R.id.tvDetailsManufacturer);
        TextView tvDescription = findViewById(R.id.tvDetailsDescription);

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            String id = extras.getString("aed_id", "Brak ID");
            String name = extras.getString("aed_name", "Nieznany obiekt");
            String street = extras.getString("aed_street", "Brak adresu");
            String building = extras.getString("aed_building", "");
            String postcode = extras.getString("aed_postcode", "00-000");
            String city = extras.getString("aed_city", "Warszawa");

            String avail = extras.getString("aed_avail", "Brak danych");
            String accessDesc = extras.getString("aed_access_desc", "Brak szczegółów");
            String devLocation = extras.getString("aed_device_location", "Brak danych");
            String locDesc = extras.getString("aed_loc_desc", "Brak dokładnego opisu");
            String publicAccess = extras.getString("aed_public_access", "Brak danych");
            String manufacturer = extras.getString("aed_manufacturer", "Nieznany");
            String desc = extras.getString("aed_desc", "Brak dodatkowego opisu");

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

        Button btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }
}