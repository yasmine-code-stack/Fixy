package com.example.fixy.ui.admin;

import android.content.Intent;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;

public class AdminHomeActivity extends BaseHomeActivity {

    @Override protected String roleAttendu() { return User.ROLE_ADMIN; }
    @Override protected int titreRole() { return R.string.home_admin; }
    @Override protected int layoutId() { return R.layout.activity_home_admin; }

    @Override
    protected void onAccueilPret() {
        ouvrir(R.id.cardArtisans, AdminListeActivity.MODE_ARTISANS);
        ouvrir(R.id.cardComptes, AdminListeActivity.MODE_COMPTES);
        ouvrir(R.id.cardMetiers, AdminListeActivity.MODE_METIERS);
        findViewById(R.id.cardReclamations).setOnClickListener(v ->
                startActivity(new Intent(this, ReclamationsAdminActivity.class)));
        findViewById(R.id.cardStats).setOnClickListener(v ->
                startActivity(new Intent(this, StatsAdminActivity.class)));
    }

    private void ouvrir(int cardId, String mode) {
        findViewById(cardId).setOnClickListener(v ->
                startActivity(new Intent(this, AdminListeActivity.class)
                        .putExtra(AdminListeActivity.EXTRA_MODE, mode)));
    }
}