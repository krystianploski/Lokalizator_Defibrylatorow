package com.example.defibrillatorlocator.navigation;

import android.os.Bundle;

import com.example.defibrillatorlocator.data.model.Defibrillator;

/**
 * Type-safe SafeArgs arguments wrapper for navigation to DefibrillatorDetailsFragment.
 */
public class DetailsNavArgs {

    public static final String ARG_DEFIBRILLATOR = "defibrillator";

    private final Defibrillator defibrillator;

    public DetailsNavArgs(Defibrillator defibrillator) {
        this.defibrillator = defibrillator;
    }

    public static DetailsNavArgs fromBundle(Bundle bundle) {
        if (bundle == null) {
            return new DetailsNavArgs(null);
        }
        Defibrillator def = (Defibrillator) bundle.getSerializable(ARG_DEFIBRILLATOR);
        return new DetailsNavArgs(def);
    }

    public Bundle toBundle() {
        Bundle bundle = new Bundle();
        if (defibrillator != null) {
            bundle.putSerializable(ARG_DEFIBRILLATOR, defibrillator);
        }
        return bundle;
    }

    public Defibrillator getDefibrillator() {
        return defibrillator;
    }
}