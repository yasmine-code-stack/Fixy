package com.example.fixy.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.fixy.model.User;

public class SessionManager {

    private static final String PREFS = "fixy_session";
    private static final String KEY_ID = "user_id";
    private static final String KEY_ROLE = "role";
    private static final String KEY_NOM = "nom";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void creerSession(User u) {
        prefs.edit()
                .putLong(KEY_ID, u.getId())
                .putString(KEY_ROLE, u.getRole())
                .putString(KEY_NOM, u.getNom())
                .apply();
    }

    public boolean estConnecte() {
        return prefs.getLong(KEY_ID, -1) != -1;
    }

    public long getUserId() { return prefs.getLong(KEY_ID, -1); }

    public String getRole() { return prefs.getString(KEY_ROLE, null); }

    public String getNom() { return prefs.getString(KEY_NOM, null); }

    public void deconnecter() {
        prefs.edit().clear().apply();
    }
}