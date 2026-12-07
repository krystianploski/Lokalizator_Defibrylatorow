package com.example.lokalizator_defibrylatorow;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Klasa pomocnicza odpowiedzialna za wyświetlanie spersonalizowanych komunikatów Toast z ikoną AED.
 */
public class CustomToast {

    /**
     * Wyświetla powiadomienie Toast z zakrzywionym tłem, ikoną AED (aed_on_map_icon) oraz podaną treścią.
     *
     * @param context kontekst aplikacji lub aktywności
     * @param message treść komunikatu
     */
    public static void show(Context context, String message) {
        if (context == null || message == null || message.isEmpty()) {
            return;
        }

        try {
            LayoutInflater inflater = LayoutInflater.from(context);
            View layout = inflater.inflate(R.layout.custom_toast, null);

            ImageView icon = layout.findViewById(R.id.toast_icon);
            TextView text = layout.findViewById(R.id.toast_text);

            if (icon != null) {
                icon.setImageResource(R.drawable.aed_on_map_icon);
            }
            if (text != null) {
                text.setText(message);
            }

            Toast toast = new Toast(context.getApplicationContext());
            toast.setDuration(Toast.LENGTH_SHORT);
            toast.setView(layout);
            toast.show();
        } catch (Exception e) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }
}