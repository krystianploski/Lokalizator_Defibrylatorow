package com.example.defibrillatorlocator.ui.main;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.defibrillatorlocator.R;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Single host Activity for the application managing Navigation Component graph with Hilt DI entry point.
 */
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
