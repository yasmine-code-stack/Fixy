package com.example.fixy.ui.client;

import android.view.View;
import android.widget.Toast;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ClientHomeActivity extends BaseHomeActivity {

    @Override protected String roleAttendu() { return User.ROLE_CLIENT; }
    @Override protected int titreRole() { return R.string.home_client; }
    @Override protected int layoutId() { return R.layout.activity_home_client; }

    @Override
    protected void onAccueilPret() {
        // Pour l'instant, ces éléments ne sont pas encore branchés (Sprint 4)
        int[] bientot = {R.id.btnNewRequest, R.id.btnBell,
                R.id.cardPlomberie, R.id.cardElectricite,
                R.id.cardMecanique, R.id.cardPeinture};
        for (int id : bientot) {
            View v = findViewById(id);
            if (v != null) v.setOnClickListener(x -> messageBientot());
        }

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_home);
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() != R.id.nav_home) messageBientot();
            return item.getItemId() == R.id.nav_home;
        });
    }

    private void messageBientot() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}