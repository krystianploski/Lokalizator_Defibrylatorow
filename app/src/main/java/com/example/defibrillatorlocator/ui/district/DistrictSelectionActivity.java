package com.example.defibrillatorlocator.ui.district;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.ui.map.MarkedMapActivity;
import com.example.defibrillatorlocator.util.CustomToast;

/**
 * Entry activity of the application allowing district selection before displaying the map.
 */
public class DistrictSelectionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_district_selection);

        Spinner districtSpinner = findViewById(R.id.spinnerDistrict);
        Button btnStartMap = findViewById(R.id.btnStartMap);

        btnStartMap.setOnClickListener(v -> {
            String selectedDistrict = districtSpinner.getSelectedItem().toString();

            if (selectedDistrict.equals("Wybierz dzielnicę...")) {
                CustomToast.show(DistrictSelectionActivity.this, "Proszę wybrać dzielnicę");
                return;
            }

            Intent intent = new Intent(DistrictSelectionActivity.this, MarkedMapActivity.class);
            intent.putExtra("SELECTED_DISTRICT", selectedDistrict);
            startActivity(intent);
        });
    }
}