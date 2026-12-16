package com.example.defibrillatorlocator.ui.splash;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.defibrillatorlocator.BuildConfig;
import com.example.defibrillatorlocator.R;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Fragment presenting welcome splash screen animation and background data pre-fetching using Hilt injection.
 */
@AndroidEntryPoint
public class SplashFragment extends Fragment {

    private static final long SPLASH_DELAY_MS = 2000L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable navigateRunnable;

    @Inject
    DefibrillatorRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_splash, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageView imgLogo = view.findViewById(R.id.imgSplashLogo);
        TextView tvTitle = view.findViewById(R.id.tvSplashTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvSplashSubtitle);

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

        DefibrillatorRepository repo = repository != null ? repository : DefibrillatorRepository.getInstance();
        repo.fetchAllDefibrillators(BuildConfig.WARSAW_API_KEY, (DefibrillatorRepository.OnResourceReadyCallback) null);

        navigateRunnable = () -> {
            if (isAdded()) {
                NavHostFragment.findNavController(SplashFragment.this)
                        .navigate(R.id.action_splashFragment_to_districtSelectionFragment);
            }
        };

        handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (navigateRunnable != null) {
            handler.removeCallbacks(navigateRunnable);
        }
    }
}
