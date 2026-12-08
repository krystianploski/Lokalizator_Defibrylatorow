package com.example.defibrillatorlocator.data.api;

import com.example.defibrillatorlocator.BuildConfig;

/**
 * Helper class managing API tokens.
 */
public class ApiClient {

    /**
     * Warsaw API Key obtained from BuildConfig.
     */
    public static final String API_TOKEN = BuildConfig.WARSAW_API_KEY;

    private ApiClient() {
    }
}