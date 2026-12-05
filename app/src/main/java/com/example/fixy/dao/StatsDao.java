package com.example.fixy.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.StatsInfo;

public class StatsDao {

    private final DatabaseHelper helper;

    public StatsDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static int entier(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static double reel(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    // AD6 : statistiques de la plateforme
    public StatsInfo lire() {
        SQLiteDatabase db = helper.getReadableDatabase();
        StatsInfo s = new StatsInfo();

        s.clients = entier(db, "SELECT COUNT(*) FROM utilisateur WHERE role = 'CLIENT'");
        s.artisans = entier(db, "SELECT COUNT(*) FROM utilisateur WHERE role = 'ARTISAN'");
        s.artisansVerifies = entier(db, "SELECT COUNT(*) FROM artisan WHERE verifie = 1");
        s.suspendus = entier(db,
                "SELECT COUNT(*) FROM utilisateur WHERE actif = 0 AND role != 'ADMIN'");

        s.demandes = entier(db, "SELECT COUNT(*) FROM demande");
        s.demandesOuvertes = entier(db, "SELECT COUNT(*) FROM demande " +
                "WHERE etat IN ('ENVOYEE','DEVIS_RECUS','ACCEPTEE','EN_COURS')");
        s.demandesTerminees = entier(db, "SELECT COUNT(*) FROM demande WHERE etat = 'TERMINEE'");
        s.demandesAnnulees = entier(db, "SELECT COUNT(*) FROM demande WHERE etat = 'ANNULEE'");
        s.sos = entier(db, "SELECT COUNT(DISTINCT demande_id) FROM sos_envoi");

        s.missions = entier(db, "SELECT COUNT(*) FROM intervention");
        s.missionsTerminees = entier(db,
                "SELECT COUNT(*) FROM intervention WHERE etape = 'TERMINEE'");
        s.chiffreAffaires = reel(db, "SELECT COALESCE(SUM(prix), 0) FROM facture");

        s.avis = entier(db, "SELECT COUNT(*) FROM avis");
        s.noteMoyenne = reel(db, "SELECT COALESCE(AVG(note), 0) FROM avis");
        s.reclamations = entier(db, "SELECT COUNT(*) FROM reclamation");
        s.reclamationsOuvertes = entier(db,
                "SELECT COUNT(*) FROM reclamation WHERE etat != 'CLOTUREE'");
        return s;
    }
}