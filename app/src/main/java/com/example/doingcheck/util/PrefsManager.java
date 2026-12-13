package com.example.doingcheck.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.doingcheck.R;

/**
 * SharedPreferences manager (Chapter 201).
 * Stores global reminder toggle, font scale, local profile info, and list preferences.
 */
public class PrefsManager {
    private static final String PREFS_NAME = "doing_check_prefs";
    private static final String KEY_GLOBAL_REMINDER = "global_reminder_enabled";
    private static final String KEY_FONT_SCALE = "font_scale";
    private static final String KEY_NICKNAME = "user_nickname";
    private static final String KEY_AVATAR_INDEX = "user_avatar_index";
    private static final String KEY_SORT_ORDER = "list_sort_order";
    private static final String KEY_SHOW_PAUSED = "show_paused_habits";
    private static final String KEY_ONBOARDING_COMPLETED = "onboarding_completed";

    public static final float FONT_SMALL = 0.85f;
    public static final float FONT_NORMAL = 1.0f;
    public static final float FONT_LARGE = 1.15f;

    private final SharedPreferences prefs;
    private final Context appContext;

    public PrefsManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isGlobalReminderEnabled() {
        return prefs.getBoolean(KEY_GLOBAL_REMINDER, true);
    }

    public void setGlobalReminderEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_GLOBAL_REMINDER, enabled).apply();
    }

    public float getFontScale() {
        return prefs.getFloat(KEY_FONT_SCALE, FONT_NORMAL);
    }

    public void setFontScale(float scale) {
        prefs.edit().putFloat(KEY_FONT_SCALE, scale).apply();
    }

    public String getNickname() {
        return prefs.getString(KEY_NICKNAME, appContext.getString(R.string.default_nickname));
    }

    public void setNickname(String nickname) {
        prefs.edit().putString(KEY_NICKNAME, nickname).apply();
    }

    public int getAvatarIndex() {
        return prefs.getInt(KEY_AVATAR_INDEX, 0);
    }

    public void setAvatarIndex(int index) {
        prefs.edit().putInt(KEY_AVATAR_INDEX, index).apply();
    }

    public int getAvatarDrawableRes() {
        int idx = getAvatarIndex();
        if (idx == 1) return R.drawable.ic_avatar_2;
        if (idx == 2) return R.drawable.ic_avatar_3;
        return R.drawable.ic_avatar_1;
    }

    public int getListSortOrder() {
        return prefs.getInt(KEY_SORT_ORDER, 0);
    }

    public void setListSortOrder(int sortOrder) {
        prefs.edit().putInt(KEY_SORT_ORDER, sortOrder).apply();
    }

    public boolean isShowPausedHabits() {
        return prefs.getBoolean(KEY_SHOW_PAUSED, true);
    }

    public void setShowPausedHabits(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_PAUSED, show).apply();
    }

    public boolean isOnboardingCompleted() {
        return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false);
    }

    public void setOnboardingCompleted(boolean completed) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply();
    }
}
