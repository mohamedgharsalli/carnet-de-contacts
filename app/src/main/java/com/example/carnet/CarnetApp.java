package com.example.carnet;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class CarnetApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        boolean dark = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("dark", false);
        AppCompatDelegate.setDefaultNightMode(
                dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
