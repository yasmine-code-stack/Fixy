package com.example.fixy.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.FactureInfo;

import java.util.ArrayList;
import java.util.List;

public class HistoriqueDao {

    private final DatabaseHelper helper;

    public HistoriqueDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static final String FACTURES_CLIENT =
            "SELECT f.id, f.prix, f.date, m.nom, au.nom, d.id FROM facture f " +
                    "JOIN intervention i ON i.id = f.intervention_id " +
                    "JOIN devis v ON v.id = i.devis_id " +
                    "JOIN artisan a ON a.id = v.artisan_id " +
                    "JOIN utilisateur au ON au.id = a.utilisateur_id " +
                    "JOIN demande d ON d.id = i.demande_id " +
                    "JOIN metier m ON m.id = d.metier_id " +
                    "WHERE d.client_id = ? ORDER BY f.id DESC";

    private static final String FACTURES_ARTISAN =
            "SELECT f.id, f.prix, f.date, m.nom, cu.nom, d.id FROM facture f " +
                    "JOIN intervention i ON i.id = f.intervention_id " +
                    "JOIN devis v ON v.id = i.devis_id " +
                    "JOIN demande d ON d.id = i.demande_id " +
                    "JOIN client cl ON cl.id = d.client_id " +
                    "JOIN utilisateur cu ON cu.id = cl.utilisateur_id " +
                    "JOIN metier m ON m.id = d.metier_id " +
                    "WHERE v.artisan_id = ? ORDER BY f.id DESC";

    public List<FactureInfo> facturesClient(long clientId) {
        return lister(FACTURES_CLIENT, clientId);
    }

    public List<FactureInfo> facturesArtisan(long artisanId) {
        return lister(FACTURES_ARTISAN, artisanId);
    }

    private List<FactureInfo> lister(String sql, long id) {
        List<FactureInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql,
                new String[]{String.valueOf(id)})) {
            while (c.moveToNext()) {
                FactureInfo f = new FactureInfo();
                f.id = c.getLong(0);
                f.prix = c.getDouble(1);
                f.date = c.getString(2);
                f.metier = c.getString(3);
                f.autreNom = c.getString(4);
                f.demandeId = c.getLong(5);
                liste.add(f);
            }
        }
        return liste;
    }

    // A11 : {revenus du mois, nombre d'interventions facturées, revenus totaux}
    public double[] revenusArtisan(long artisanId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String base = "SELECT COALESCE(SUM(f.prix), 0), COUNT(*) FROM facture f " +
                "JOIN intervention i ON i.id = f.intervention_id " +
                "JOIN devis v ON v.id = i.devis_id WHERE v.artisan_id = ?";
        String[] args = {String.valueOf(artisanId)};

        double mois = 0;
        double total = 0;
        int nb = 0;
        try (Cursor c = db.rawQuery(base
                + " AND strftime('%Y-%m', f.date) = strftime('%Y-%m', 'now')", args)) {
            if (c.moveToFirst()) mois = c.getDouble(0);
        }
        try (Cursor c = db.rawQuery(base, args)) {
            if (c.moveToFirst()) {
                total = c.getDouble(0);
                nb = c.getInt(1);
            }
        }
        return new double[]{mois, nb, total};
    }
}