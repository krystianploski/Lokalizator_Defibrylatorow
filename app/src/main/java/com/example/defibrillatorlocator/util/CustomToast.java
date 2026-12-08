package com.example.defibrillatorlocator.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.defibrillatorlocator.R;

/**
 * Helper class responsible for displaying custom Toast notifications with an AED icon.
 */
public class CustomToast {

    /**
     * Displays a Toast notification with curved background, AED icon, and message.
     *
     * @param context application or activity context
     * @param message text message to display
     */
    public static void show(Context context, String message) {
        if (context == null || message == null || message.isEmpty()) {
            return;
        }

        try {
            LayoutInflater inflater = LayoutInflater.from(context);
            View layout = inflater.inflate(R.layout.custom_toast, null);

            ImageView icon = layout.findViewById(R.id.imgToastIcon);
            TextView text = layout.findViewById(R.id.tvToastText);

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