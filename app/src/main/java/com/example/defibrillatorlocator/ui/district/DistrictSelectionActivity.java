package com.example.defibrillatorlocator.ui.district;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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

        // Configure custom adapter to ensure proper contrast and styling in both light and dark modes
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.warsaw_districts,
                R.layout.spinner_item
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        districtSpinner.setAdapter(adapter);

        // Initially disable the start button until a valid district is selected
        btnStartMap.setEnabled(false);

        districtSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Position 0 is the default placeholder ("Wybierz dzielnicę...")
                boolean isValidSelection = position > 0;
                btnStartMap.setEnabled(isValidSelection);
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
            startActivity(intent);
        });
    }
}