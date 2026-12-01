package com.example.fixy;

import android.app.Application;

import com.example.fixy.util.ThemeManager;

public class FixyApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.appliquerSauvegarde(this);
    }
}