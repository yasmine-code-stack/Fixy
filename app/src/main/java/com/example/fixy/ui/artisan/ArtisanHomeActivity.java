package com.example.fixy.ui.artisan;

import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ArtisanHomeActivity extends BaseHomeActivity {

    @Override protected String roleAttendu() { return User.ROLE_ARTISAN; }
    @Override protected int titreRole() { return R.string.home_artisan; }
    @Override protected int layoutId() { return R.layout.activity_home_artisan; }

    @Override
    protected void onAccueilPret() {
        String nom = session.getNom() == null ? "" : session.getNom().trim();
        ((TextView) findViewById(R.id.tvInitiales)).setText(initiales(nom));

        // Métier de l'artisan, lu dans la base
        String metier = new MetierDao(this).getNomMetierDeUtilisateur(session.getUserId());
        ((TextView) findViewById(R.id.tvMetier)).setText(
                metier != null ? metier : getString(R.string.role_artisan));

        // Pas encore branchés : Sprint 2 (statut) et Sprint 4 (alertes)
        int[] bientot = {R.id.btnWorking, R.id.btnNotWorking, R.id.btnBell};
        for (int id : bientot) {
            View v = findViewById(id);
            if (v != null) v.setOnClickListener(x -> messageBientot());
        }

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_requests);
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() != R.id.nav_requests) messageBientot();
            return item.getItemId() == R.id.nav_requests;
        });
    }

    // "Karim Mansour" -> "KM"
    private String initiales(String nom) {
        if (nom.isEmpty()) return "?";
        String[] mots = nom.split("\\s+");
        String ini = mots[0].substring(0, 1);
        if (mots.length > 1) ini += mots[1].substring(0, 1);
        return ini.toUpperCase();
    }

    private void messageBientot() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}