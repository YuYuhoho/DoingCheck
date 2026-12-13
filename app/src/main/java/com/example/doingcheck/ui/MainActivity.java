package com.example.doingcheck.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.doingcheck.R;
import com.example.doingcheck.ui.detail.HabitDetailActivity;
import com.example.doingcheck.ui.edit.HabitEditActivity;
import com.example.doingcheck.ui.home.HomeFragment;
import com.example.doingcheck.ui.list.HabitListFragment;
import com.example.doingcheck.ui.onboarding.OnboardingOverlayController;
import com.example.doingcheck.ui.settings.SettingsFragment;
import com.example.doingcheck.util.PrefsManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Main container Activity hosting BottomNavigationView (Home, Habit List, Settings)
 * and launching HabitDetailActivity / HabitEditActivity via ActivityResultLauncher.
 */
public class MainActivity extends BaseActivity {

    private static final String STATE_SELECTED_TAB = "state_selected_tab";
    private static final long SPLASH_TOTAL_DURATION_MS = 2750L;
    private static final long SPLASH_FADE_OUT_MS = 280L;
    private static final long SPLASH_SKIP_FADE_OUT_MS = 180L;

    private static boolean hasPlayedLaunchAnimation = false;

    private BottomNavigationView bottomNav;
    private View splashOverlay;
    private OnboardingOverlayController onboardingController;
    private boolean isInternalTabSwitch = false;
    private int currentTabId = R.id.nav_home;
    private boolean splashDismissed = false;
    private final Handler splashHandler = new Handler(Looper.getMainLooper());
    private final Runnable dismissSplashRunnable = () -> dismissSplashOverlay(false);

    private final ActivityResultLauncher<Intent> habitFlowLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshCurrentFragment();
                }
            });

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // Permission result handled silently; reminders check permission before posting
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            if (onboardingController != null && onboardingController.isShowing() && !isInternalTabSwitch) {
                return false;
            }
            int id = item.getItemId();
            if (id == currentTabId && getSupportFragmentManager().findFragmentById(R.id.fragment_container) != null) {
                return true;
            }
            switchTab(id);
            return true;
        });

        View onboardingOverlay = findViewById(R.id.onboarding_overlay);
        if (onboardingOverlay != null) {
            onboardingController = new OnboardingOverlayController(this, onboardingOverlay);
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (onboardingController != null && onboardingController.handleBackPressed()) {
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_home);
            bottomNav.setSelectedItemId(currentTabId);
        } else {
            switchTab(R.id.nav_home);
        }

        splashOverlay = findViewById(R.id.splash_overlay);
        if (!hasPlayedLaunchAnimation) {
            hasPlayedLaunchAnimation = true;
            playLaunchSplash();
        } else {
            onLaunchReady();
        }
    }

    @Override
    protected void onDestroy() {
        splashHandler.removeCallbacks(dismissSplashRunnable);
        if (splashOverlay != null) {
            splashOverlay.animate().cancel();
        }
        if (onboardingController != null) {
            onboardingController.destroy();
        }
        super.onDestroy();
    }

    private void playLaunchSplash() {
        if (splashOverlay == null) {
            requestNotificationPermissionIfNeeded();
            return;
        }
        splashDismissed = false;
        splashOverlay.setVisibility(View.VISIBLE);
        splashOverlay.setAlpha(1f);
        splashOverlay.setOnClickListener(v -> dismissSplashOverlay(true));

        ImageView penguinView = findViewById(R.id.iv_splash_penguin);
        if (penguinView != null) {
            penguinView.setAlpha(0f);
            penguinView.animate().alpha(1f).setDuration(200L).start();
            Drawable drawable = penguinView.getDrawable();
            if (drawable instanceof Animatable) {
                ((Animatable) drawable).start();
            }
        }

        splashHandler.postDelayed(dismissSplashRunnable, SPLASH_TOTAL_DURATION_MS);
    }

    private void dismissSplashOverlay(boolean skippedByUser) {
        if (splashDismissed || splashOverlay == null) {
            return;
        }
        splashDismissed = true;
        splashHandler.removeCallbacks(dismissSplashRunnable);
        splashOverlay.setOnClickListener(null);

        long fadeDuration = skippedByUser ? SPLASH_SKIP_FADE_OUT_MS : SPLASH_FADE_OUT_MS;
        View penguinView = findViewById(R.id.iv_splash_penguin);
        if (penguinView != null && !skippedByUser) {
            penguinView.animate()
                    .scaleX(1.22f)
                    .scaleY(1.22f)
                    .setDuration(fadeDuration)
                    .start();
        }
        splashOverlay.animate()
                .alpha(0f)
                .setDuration(fadeDuration)
                .withEndAction(() -> {
                    if (splashOverlay != null) {
                        splashOverlay.setVisibility(View.GONE);
                    }
                    if (!isFinishing() && !isDestroyed()) {
                        onLaunchReady();
                    }
                })
                .start();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_TAB, currentTabId);
    }

    private void onLaunchReady() {
        requestNotificationPermissionIfNeeded();
        PrefsManager prefs = new PrefsManager(this);
        if (!prefs.isOnboardingCompleted() && onboardingController != null) {
            onboardingController.startTour();
        }
    }

    public void startOnboardingTour() {
        if (onboardingController != null) {
            onboardingController.startTour();
        }
    }

    public void navigateToTab(int menuItemId) {
        if (onboardingController != null && onboardingController.isShowing()) {
            return;
        }
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(menuItemId);
        }
    }

    public void navigateToTabInternal(int menuItemId) {
        if (bottomNav != null) {
            isInternalTabSwitch = true;
            bottomNav.setSelectedItemId(menuItemId);
            isInternalTabSwitch = false;
        }
    }

    private void switchTab(int menuItemId) {
        currentTabId = menuItemId;
        Fragment target;
        if (menuItemId == R.id.nav_list) {
            target = new HabitListFragment();
        } else if (menuItemId == R.id.nav_settings) {
            target = new SettingsFragment();
        } else {
            target = new HomeFragment();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, target)
                .commit();
    }

    public void openAddHabit() {
        Intent intent = new Intent(this, HabitEditActivity.class);
        habitFlowLauncher.launch(intent);
    }

    public void openEditHabit(long habitId) {
        Intent intent = new Intent(this, HabitEditActivity.class);
        intent.putExtra(HabitEditActivity.EXTRA_HABIT_ID, habitId);
        habitFlowLauncher.launch(intent);
    }

    public void openHabitDetail(long habitId) {
        Intent intent = new Intent(this, HabitDetailActivity.class);
        intent.putExtra(HabitDetailActivity.EXTRA_HABIT_ID, habitId);
        habitFlowLauncher.launch(intent);
    }

    private void refreshCurrentFragment() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current instanceof Refreshable) {
            ((Refreshable) current).refreshData();
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    public interface Refreshable {
        void refreshData();
    }
}
