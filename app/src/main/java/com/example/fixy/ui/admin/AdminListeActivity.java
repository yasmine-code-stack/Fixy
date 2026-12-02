package com.example.fixy.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.model.CompteInfo;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.service.AdminService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

// Un seul écran de liste, trois usages : artisans, comptes, métiers
public class AdminListeActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_ARTISANS = "ARTISANS";
    public static final String MODE_COMPTES = "COMPTES";
    public static final String MODE_METIERS = "METIERS";

    private AdminService service;
    private LinearLayout container;
    private TextView tvEmpty;
    private String mode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ADMIN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);

        service = new AdminService(this);
        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);

        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_ARTISANS;

        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvDesc = findViewById(R.id.tvDesc);
        switch (mode) {
            case MODE_COMPTES:
                tvTitle.setText(R.string.admin_accounts);
                tvDesc.setText(R.string.admin_accounts_desc);
                break;
            case MODE_METIERS:
                tvTitle.setText(R.string.admin_metiers);
                tvDesc.setText(R.string.admin_metiers_desc);
                findViewById(R.id.layoutAdd).setVisibility(View.VISIBLE);
                findViewById(R.id.btnAdd).setOnClickListener(v -> ajouterMetier());
                break;
            default:
                tvTitle.setText(R.string.admin_pending);
                tvDesc.setText(R.string.admin_pending_desc);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        charger();
    }

    private void charger() {
        container.removeAllViews();
        switch (mode) {
            case MODE_COMPTES:  afficherComptes();  break;
            case MODE_METIERS:  afficherMetiers();  break;
            default:            afficherArtisans();
        }
        tvEmpty.setVisibility(container.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    // ---------- AD1 : artisans et badge « Vérifié » ----------
    private void afficherArtisans() {
        List<CompteInfo> liste = service.getArtisans();
        for (CompteInfo a : liste) {
            String metier = a.metier != null ? a.metier : "—";
            String etat = getString(a.verifie ? R.string.badge_verified : R.string.badge_not_verified);
            if (!a.actif) etat += " · " + getString(R.string.status_suspended);

            ajouterItem(a.nom, metier + " · " + a.telephone, etat,
                    a.verifie ? R.string.btn_remove_badge : R.string.btn_validate,
                    v -> {
                        service.setVerifie(a.artisanId, !a.verifie);
                        charger();
                    });
        }
    }

    // ---------- AD2 : suspendre / réactiver ----------
    private void afficherComptes() {
        List<CompteInfo> liste = service.getComptes();
        for (CompteInfo c : liste) {
            String role = getString(User.ROLE_CLIENT.equals(c.role)
                    ? R.string.role_client : R.string.role_artisan);

            ajouterItem(c.nom, role + " · " + c.email + " · " + c.telephone,
                    getString(c.actif ? R.string.status_active : R.string.status_suspended),
                    c.actif ? R.string.btn_suspend : R.string.btn_reactivate,
                    v -> {
                        service.setActif(c.userId, !c.actif);
                        charger();
                    });
        }
    }

    // ---------- AD7 : métiers ----------
    private void afficherMetiers() {
        List<Metier> liste = service.getMetiers();
        for (Metier m : liste) {
            ajouterItem(m.getNom(), null, null, R.string.btn_rename,
                    v -> demanderNouveauNom(m));
        }
    }

    private void ajouterMetier() {
        TextInputEditText et = findViewById(R.id.etMetier);
        int r = service.ajouterMetier(String.valueOf(et.getText()));
        if (r == AdminService.OK) {
            et.setText("");
            charger();
        } else {
            Toast.makeText(this, messageMetier(r), Toast.LENGTH_LONG).show();
        }
    }

    private void demanderNouveauNom(Metier m) {
        EditText input = new EditText(this);
        input.setText(m.getNom());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_rename_title)
                .setView(input)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    int r = service.renommerMetier(m.getId(), input.getText().toString());
                    if (r == AdminService.OK) charger();
                    else Toast.makeText(this, messageMetier(r), Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private String messageMetier(int code) {
        switch (code) {
            case AdminService.ERR_NOM_VIDE:      return getString(R.string.err_metier_vide);
            case AdminService.ERR_METIER_EXISTE: return getString(R.string.err_metier_existe);
            default:                             return getString(R.string.err_inconnue);
        }
    }

    // ---------- Une ligne de la liste ----------
    private void ajouterItem(String titre, String sous, String etat,
                             int texteBouton, View.OnClickListener action) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_admin, container, false);

        ((TextView) item.findViewById(R.id.tvTitre)).setText(titre);

        TextView tvSous = item.findViewById(R.id.tvSous);
        if (sous == null) tvSous.setVisibility(View.GONE); else tvSous.setText(sous);

        TextView tvEtat = item.findViewById(R.id.tvEtat);
        if (etat == null) tvEtat.setVisibility(View.GONE); else tvEtat.setText(etat);

        MaterialButton btn = item.findViewById(R.id.btnAction);
        btn.setText(texteBouton);
        btn.setOnClickListener(action);

        container.addView(item);
    }
}