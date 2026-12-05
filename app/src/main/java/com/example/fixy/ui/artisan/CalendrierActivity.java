package com.example.fixy.ui.artisan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.CreneauInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.CalendrierService;
import com.example.fixy.ui.CalendrierMessages;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CalendrierActivity extends AppCompatActivity {

    private CalendrierService service;
    private SessionManager session;
    private LinearLayout container;
    private TextView tvEmpty;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ARTISAN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_calendrier);

        service = new CalendrierService(this);
        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddSlots).setOnClickListener(v -> choisirDate(false));
        findViewById(R.id.btnAddLeave).setOnClickListener(v -> choisirDate(true));

        pret = true;
        charger();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) charger();
    }

    private void choisirDate(boolean conge) {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialogue = new DatePickerDialog(this, (view, annee, mois, jour) -> {
            String date = String.format(Locale.US, "%04d-%02d-%02d", annee, mois + 1, jour);
            if (conge) poserConge(date); else dialogHeures(date);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialogue.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialogue.show();
    }

    private String[] heures(int de, int a) {
        String[] t = new String[a - de + 1];
        for (int h = de; h <= a; h++) t[h - de] = String.format(Locale.US, "%02d:00", h);
        return t;
    }

    private void dialogHeures(String date) {
        View vue = getLayoutInflater().inflate(R.layout.dialog_creneaux, null);
        Spinner spDebut = vue.findViewById(R.id.spDebut);
        Spinner spFin = vue.findViewById(R.id.spFin);

        spDebut.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, heures(6, 22)));
        spFin.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, heures(7, 23)));
        spDebut.setSelection(2);     // 08:00
        spFin.setSelection(10);      // 17:00

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_slots_title, date))
                .setView(vue)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    int debut = 6 + spDebut.getSelectedItemPosition();
                    int fin = 7 + spFin.getSelectedItemPosition();
                    int r = service.ajouterCreneaux(session.getUserId(), date, debut, fin);
                    if (r == CalendrierService.OK) {
                        Toast.makeText(this, R.string.msg_slots_added, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, CalendrierMessages.get(this, r),
                                Toast.LENGTH_LONG).show();
                    }
                    charger();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void poserConge(String date) {
        int r = service.poserConge(session.getUserId(), date);
        if (r == CalendrierService.OK) {
            Toast.makeText(this, R.string.msg_leave_added, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, CalendrierMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
        charger();
    }

    private void charger() {
        container.removeAllViews();
        List<CreneauInfo> liste = service.getCalendrier(session.getUserId());

        for (CreneauInfo c : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_admin, container, false);

            TextView tvTitre = item.findViewById(R.id.tvTitre);
            TextView tvSous = item.findViewById(R.id.tvSous);
            TextView tvEtat = item.findViewById(R.id.tvEtat);
            MaterialButton btn = item.findViewById(R.id.btnAction);

            int couleur;
            int libelle;
            if (CreneauInfo.RESERVE.equals(c.etat)) {
                libelle = R.string.slot_booked;
                couleur = R.color.fx_primary;
            } else if (CreneauInfo.CONGE.equals(c.etat)) {
                libelle = R.string.slot_leave;
                couleur = R.color.fx_warning;
            } else {
                libelle = R.string.slot_free;
                couleur = R.color.fx_success;
            }

            tvTitre.setText(CreneauInfo.CONGE.equals(c.etat)
                    ? c.date + " · " + getString(R.string.slot_leave_day)
                    : c.date + " · " + c.heureDebut + " - " + c.heureFin);

            if (CreneauInfo.RESERVE.equals(c.etat)) {
                tvSous.setVisibility(View.VISIBLE);
                tvSous.setText(getString(R.string.slot_booked_by,
                        c.clientNom == null ? "" : c.clientNom,
                        c.metier == null ? "" : c.metier));
            } else {
                tvSous.setVisibility(View.GONE);
            }

            tvEtat.setVisibility(View.VISIBLE);
            tvEtat.setText(libelle);
            tvEtat.setTextColor(ContextCompat.getColor(this, couleur));

            // Un créneau réservé ne peut pas être supprimé
            if (CreneauInfo.RESERVE.equals(c.etat)) {
                btn.setVisibility(View.GONE);
            } else {
                btn.setVisibility(View.VISIBLE);
                btn.setText(R.string.btn_delete);
                final long id = c.id;
                btn.setOnClickListener(v -> {
                    service.supprimer(session.getUserId(), id);
                    charger();
                });
            }
            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}