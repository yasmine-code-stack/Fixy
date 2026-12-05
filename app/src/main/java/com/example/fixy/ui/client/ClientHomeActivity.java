package com.example.fixy.ui.client;

import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ClientHomeActivity extends BaseHomeActivity {

    @Override protected String roleAttendu() { return User.ROLE_CLIENT; }
    @Override protected int titreRole() { return R.string.home_client; }
    @Override protected int layoutId() { return R.layout.activity_home_client; }

    @Override
    protected void onAccueilPret() {
        // C1 : un métier ouvre la liste des artisans de ce métier
        ouvrirParMetier(R.id.cardPlomberie, "Plomb", R.string.metier_plomberie);
        ouvrirParMetier(R.id.cardElectricite, "Électric", R.string.metier_electricite);
        ouvrirParMetier(R.id.cardMecanique, "Mécan", R.string.metier_mecanique);
        ouvrirParMetier(R.id.cardPeinture, "Peint", R.string.metier_peinture);

        View tous = findViewById(R.id.btnAllArtisans);
        if (tous != null) {
            tous.setOnClickListener(v -> ouvrirListe(0, getString(R.string.all_artisans)));
        }

        View favoris = findViewById(R.id.btnFavoris);
        if (favoris != null) {
            favoris.setOnClickListener(v -> startActivity(
                    new Intent(this, ArtisansListeActivity.class)
                            .putExtra(ArtisansListeActivity.EXTRA_FAVORIS, true)
                            .putExtra(ArtisansListeActivity.EXTRA_TITRE,
                                    getString(R.string.my_favorites))));
        }

        // C5 : nouvelle demande
        View nouvelle = findViewById(R.id.btnNewRequest);
        if (nouvelle != null) {
            nouvelle.setOnClickListener(v ->
                    startActivity(new Intent(this, NouvelleDemandeActivity.class)));
        }
        // C7 : SOS
        View sos = findViewById(R.id.btnSos);
        if (sos != null) {
            sos.setOnClickListener(v -> startActivity(new Intent(this, SosActivity.class)));
        }

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_home);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_requests) {
                startActivity(new Intent(this, MesDemandesActivity.class));
                return false;                      // l'onglet reste sur « Accueil »
            }
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, com.example.fixy.ui.HistoriqueMenuActivity.class));
                return false;                      // l'onglet reste sur « Accueil »
            }
            return true;
        });
    }

    private void ouvrirParMetier(int cardId, String racine, int titreRes) {
        findViewById(cardId).setOnClickListener(v -> {
            long id = new MetierDao(this).getIdParRacine(racine);
            // -1 : métier renommé ou supprimé -> liste vide plutôt que tous les artisans
            ouvrirListe(id > 0 ? id : -1, getString(titreRes));
        });
    }

    private void ouvrirListe(long metierId, String titre) {
        startActivity(new Intent(this, ArtisansListeActivity.class)
                .putExtra(ArtisansListeActivity.EXTRA_METIER_ID, metierId)
                .putExtra(ArtisansListeActivity.EXTRA_TITRE, titre));
    }

    private void messageBientot() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}