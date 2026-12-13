package com.example.doingcheck.ui.settings;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.doingcheck.R;
import com.example.doingcheck.reminder.ReminderScheduler;
import com.example.doingcheck.ui.category.CategoryManageActivity;
import com.example.doingcheck.util.PrefsManager;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * SettingsFragment: Global reminder toggle, dynamic font scale (SharedPreferences + BaseActivity),
 * and Implicit Intent to system notification settings (Chapter 109 & 201).
 */
public class SettingsFragment extends Fragment {

    private PrefsManager prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new PrefsManager(requireContext());

        MaterialSwitch switchGlobalReminder = view.findViewById(R.id.switch_global_reminder);
        switchGlobalReminder.setChecked(prefs.isGlobalReminderEnabled());
        switchGlobalReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setGlobalReminderEnabled(isChecked);
            ReminderScheduler.rescheduleAll(requireContext());
        });

        RadioGroup rgFontSize = view.findViewById(R.id.rg_font_size);
        float currentScale = prefs.getFontScale();
        if (currentScale < 0.95f) {
            rgFontSize.check(R.id.rb_font_small);
        } else if (currentScale > 1.05f) {
            rgFontSize.check(R.id.rb_font_large);
        } else {
            rgFontSize.check(R.id.rb_font_normal);
        }

        rgFontSize.setOnCheckedChangeListener((group, checkedId) -> {
            float newScale = PrefsManager.FONT_NORMAL;
            if (checkedId == R.id.rb_font_small) {
                newScale = PrefsManager.FONT_SMALL;
            } else if (checkedId == R.id.rb_font_large) {
                newScale = PrefsManager.FONT_LARGE;
            }
            if (Math.abs(newScale - prefs.getFontScale()) > 0.01f) {
                prefs.setFontScale(newScale);
                requireActivity().recreate();
            }
        });

        // Implicit Intent to system notification settings (Chapter 109)
        view.findViewById(R.id.btn_open_system_notif).setOnClickListener(v -> {
            Intent intent = new Intent();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
            } else {
                intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            }
            startActivity(intent);
        });

        // Explicit Intent to standalone CategoryManageActivity (Chapter 102)
        view.findViewById(R.id.btn_manage_categories).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CategoryManageActivity.class)));

        // Replay interactive onboarding tour anytime
        view.findViewById(R.id.btn_replay_onboarding).setOnClickListener(v -> {
            if (getActivity() instanceof com.example.doingcheck.ui.MainActivity) {
                ((com.example.doingcheck.ui.MainActivity) getActivity()).startOnboardingTour();
            }
        });
    }
}
