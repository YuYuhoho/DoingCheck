package com.example.doingcheck.ui;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatActivity;

import com.example.doingcheck.util.PrefsManager;

/**
 * BaseActivity applying dynamic fontScale from SharedPreferences via attachBaseContext.
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        PrefsManager prefs = new PrefsManager(newBase);
        float scale = prefs.getFontScale();
        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.fontScale = scale;
        Context scaledContext = newBase.createConfigurationContext(config);
        super.attachBaseContext(scaledContext);
    }
}
