package com.example.defibrillatorlocator.ui.splash;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.ui.district.DistrictSelectionActivity;

/**
 * Welcome Splash Screen Activity with subtle entrance animation and background AED data pre-fetching.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 2000L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable navigateRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView imgLogo = findViewById(R.id.imgSplashLogo);
        TextView tvTitle = findViewById(R.id.tvSplashTitle);
        TextView tvSubtitle = findViewById(R.id.tvSplashSubtitle);

        // Set initial invisible state for animation
        if (imgLogo != null) {
            imgLogo.setScaleX(0.7f);
            imgLogo.setScaleY(0.7f);
            imgLogo.setAlpha(0.0f);
        }
        if (tvTitle != null) {
            tvTitle.setAlpha(0.0f);
        }
        if (tvSubtitle != null) {
            tvSubtitle.setAlpha(0.0f);
        }

        // Start entrance animations
        if (imgLogo != null && tvTitle != null && tvSubtitle != null) {
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(imgLogo, "scaleX", 0.7f, 1.0f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(imgLogo, "scaleY", 0.7f, 1.0f);
            ObjectAnimator alphaLogo = ObjectAnimator.ofFloat(imgLogo, "alpha", 0.0f, 1.0f);
            ObjectAnimator alphaTitle = ObjectAnimator.ofFloat(tvTitle, "alpha", 0.0f, 1.0f);
            ObjectAnimator alphaSubtitle = ObjectAnimator.ofFloat(tvSubtitle, "alpha", 0.0f, 1.0f);

            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playTogether(scaleX, scaleY, alphaLogo, alphaTitle, alphaSubtitle);
            animatorSet.setDuration(1200);
            animatorSet.setInterpolator(new AccelerateDecelerateInterpolator());
            animatorSet.start();
        }

        // Initiate background AED data pre-fetch
        DefibrillatorRepository.getInstance().fetchAllDefibrillators(BuildConfig.WARSAW_API_KEY, null);

        // Schedule smooth transition to District Selection Screen
        navigateRunnable = () -> {
            Intent intent = new Intent(SplashActivity.this, DistrictSelectionActivity.class);
            startActivity(intent);
            finish();
        };

        handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (navigateRunnable != null) {
            handler.removeCallbacks(navigateRunnable);
        }
    }
}