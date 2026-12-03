package com.example.fixy.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Map;

// Demande la permission puis lit la position. À créer dans onCreate de l'écran.
public class LocationHelper {

    public interface Callback {
        void onPosition(double latitude, double longitude);
        void onEchec();
    }

    private static final String FINE = Manifest.permission.ACCESS_FINE_LOCATION;
    private static final String COARSE = Manifest.permission.ACCESS_COARSE_LOCATION;

    private final AppCompatActivity activity;
    private final ActivityResultLauncher<String[]> demandePermission;
    private Callback enAttente;

    public LocationHelper(AppCompatActivity activity) {
        this.activity = activity;
        this.demandePermission = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                (Map<String, Boolean> resultat) -> {
                    boolean accorde = Boolean.TRUE.equals(resultat.get(FINE))
                            || Boolean.TRUE.equals(resultat.get(COARSE));
                    if (enAttente == null) return;
                    if (accorde) lire(enAttente); else enAttente.onEchec();
                });
    }

    public void demander(Callback callback) {
        enAttente = callback;
        if (permissionAccordee()) {
            lire(callback);
        } else {
            demandePermission.launch(new String[]{FINE, COARSE});
        }
    }

    private boolean permissionAccordee() {
        return ContextCompat.checkSelfPermission(activity, FINE) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(activity, COARSE) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")   // la permission est vérifiée avant l'appel
    private void lire(Callback callback) {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(activity);
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener(loc -> {
                    if (loc != null) callback.onPosition(loc.getLatitude(), loc.getLongitude());
                    else dernierePosition(client, callback);
                })
                .addOnFailureListener(e -> dernierePosition(client, callback));
    }

    // Plan B : la dernière position connue du téléphone
    @SuppressLint("MissingPermission")
    private void dernierePosition(FusedLocationProviderClient client, Callback callback) {
        client.getLastLocation()
                .addOnSuccessListener(loc -> {
                    if (loc != null) callback.onPosition(loc.getLatitude(), loc.getLongitude());
                    else callback.onEchec();
                })
                .addOnFailureListener(e -> callback.onEchec());
    }
}