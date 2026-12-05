package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.R;
import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.CreneauInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendrierDao {

    public static final int OK = 0;
    public static final int INTROUVABLE = 1;
    public static final int ETAT = 2;
    public static final int URGENT = 3;
    public static final int DEJA = 4;
    public static final int PRIS = 5;
    public static final int RESERVE_JOUR = 6;
    public static final int CONGE = -1;      // renvoyé par ajouterCreneaux

    private final Context ctx;
    private final DatabaseHelper helper;

    public CalendrierDao(Context context) {
        ctx = context.getApplicationContext();
        helper = DatabaseHelper.getInstance(ctx);
    }

    private static String s(long v) {
        return String.valueOf(v);
    }

    private static final String SELECT =
            "SELECT c.id, c.artisan_id, c.date, c.heure_debut, c.heure_fin, c.etat, c.demande_id, " +
                    "m.nom, cu.nom FROM creneau c " +
                    "LEFT JOIN demande d ON d.id = c.demande_id " +
                    "LEFT JOIN metier m ON m.id = d.metier_id " +
                    "LEFT JOIN client cl ON cl.id = d.client_id " +
                    "LEFT JOIN utilisateur cu ON cu.id = cl.utilisateur_id ";

    private List<CreneauInfo> lister(String suite, String[] args) {
        List<CreneauInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(SELECT + suite, args)) {
            while (c.moveToNext()) {
                CreneauInfo i = new CreneauInfo();
                i.id = c.getLong(0);
                i.artisanId = c.getLong(1);
                i.date = c.getString(2);
                i.heureDebut = c.getString(3);
                i.heureFin = c.getString(4);
                i.etat = c.getString(5);
                i.demandeId = c.getLong(6);
                i.metier = c.getString(7);
                i.clientNom = c.getString(8);
                liste.add(i);
            }
        }
        return liste;
    }

    // Calendrier de l'artisan à partir d'une date
    public List<CreneauInfo> listerArtisan(long artisanId, String depuis) {
        return lister("WHERE c.artisan_id = ? AND c.date >= ? ORDER BY c.date, c.heure_debut",
                new String[]{s(artisanId), depuis});
    }

    // C10 / règle 4 : seulement les créneaux libres et futurs
    public List<CreneauInfo> listerLibres(long artisanId, String aujourdhui, String heure) {
        return lister("WHERE c.artisan_id = ? AND c.etat = 'LIBRE' " +
                        "AND (c.date > ? OR (c.date = ? AND c.heure_debut > ?)) " +
                        "ORDER BY c.date, c.heure_debut",
                new String[]{s(artisanId), aujourdhui, aujourdhui, heure});
    }

    public CreneauInfo getReservation(long demandeId) {
        List<CreneauInfo> l = lister("WHERE c.demande_id = ? AND c.etat = 'RESERVE' LIMIT 1",
                new String[]{s(demandeId)});
        return l.isEmpty() ? null : l.get(0);
    }

    public List<CreneauInfo> listerReservesProches(long artisanId, String jour1, String jour2) {
        return lister("WHERE c.artisan_id = ? AND c.etat = 'RESERVE' AND c.date IN (?, ?) " +
                        "ORDER BY c.date, c.heure_debut",
                new String[]{s(artisanId), jour1, jour2});
    }

    // A7 : ajoute des créneaux d'une heure entre deux heures. Renvoie le nombre créé, ou CONGE (-1).
    public int ajouterCreneaux(long artisanId, String date, int debut, int fin) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try (Cursor c = db.rawQuery(
                    "SELECT 1 FROM creneau WHERE artisan_id = ? AND date = ? AND etat = 'CONGE'",
                    new String[]{s(artisanId), date})) {
                if (c.moveToFirst()) return CONGE;
            }
            int n = 0;
            for (int h = debut; h < fin; h++) {
                ContentValues v = new ContentValues();
                v.put("artisan_id", artisanId);
                v.put("date", date);
                v.put("heure_debut", String.format(Locale.US, "%02d:00", h));
                v.put("heure_fin", String.format(Locale.US, "%02d:00", h + 1));
                v.put("etat", "LIBRE");
                // UNIQUE(artisan_id, date, heure_debut) : un doublon est ignoré
                if (db.insertWithOnConflict("creneau", null, v,
                        SQLiteDatabase.CONFLICT_IGNORE) != -1) n++;
            }
            db.setTransactionSuccessful();
            return n;
        } finally {
            db.endTransaction();
        }
    }

    // A7 : congé sur une journée entière (impossible si un rendez-vous est réservé ce jour-là)
    public int poserConge(long artisanId, String date) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try (Cursor c = db.rawQuery(
                    "SELECT 1 FROM creneau WHERE artisan_id = ? AND date = ? AND etat = 'RESERVE'",
                    new String[]{s(artisanId), date})) {
                if (c.moveToFirst()) return RESERVE_JOUR;
            }
            db.delete("creneau", "artisan_id = ? AND date = ? AND etat = 'LIBRE'",
                    new String[]{s(artisanId), date});

            ContentValues v = new ContentValues();
            v.put("artisan_id", artisanId);
            v.put("date", date);
            v.put("heure_debut", "00:00");
            v.put("heure_fin", "23:59");
            v.put("etat", "CONGE");
            db.insertWithOnConflict("creneau", null, v, SQLiteDatabase.CONFLICT_IGNORE);

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // On peut supprimer un créneau libre ou un congé, jamais un créneau réservé
    public boolean supprimer(long creneauId, long artisanId) {
        return helper.getWritableDatabase().delete("creneau",
                "id = ? AND artisan_id = ? AND etat != 'RESERVE'",
                new String[]{s(creneauId), s(artisanId)}) > 0;
    }

    // C10 : réserver un créneau. Une seule transaction, sans double réservation possible.
    public int reserver(long creneauId, long demandeId, long clientId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String etat = null;
            String urgence = null;
            String clientNom = "";
            try (Cursor c = db.rawQuery(
                    "SELECT d.etat, d.urgence, cu.nom FROM demande d " +
                            "JOIN client cl ON cl.id = d.client_id " +
                            "JOIN utilisateur cu ON cu.id = cl.utilisateur_id " +
                            "WHERE d.id = ? AND d.client_id = ?",
                    new String[]{s(demandeId), s(clientId)})) {
                if (c.moveToFirst()) {
                    etat = c.getString(0);
                    urgence = c.getString(1);
                    clientNom = c.getString(2);
                }
            }
            if (etat == null) return INTROUVABLE;
            if (!"ACCEPTEE".equals(etat)) return ETAT;
            if ("CRITIQUE".equals(urgence)) return URGENT;          // règle 5

            long artisanId = 0;
            long artisanUser = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT a.id, a.utilisateur_id FROM devis v " +
                            "JOIN artisan a ON a.id = v.artisan_id " +
                            "WHERE v.demande_id = ? AND v.etat = 'ACCEPTE'",
                    new String[]{s(demandeId)})) {
                if (c.moveToFirst()) {
                    artisanId = c.getLong(0);
                    artisanUser = c.getLong(1);
                }
            }
            if (artisanId == 0) return ETAT;

            try (Cursor c = db.rawQuery(
                    "SELECT 1 FROM creneau WHERE demande_id = ? AND etat = 'RESERVE'",
                    new String[]{s(demandeId)})) {
                if (c.moveToFirst()) return DEJA;
            }

            String date = null;
            String debut = null;
            String fin = null;
            try (Cursor c = db.rawQuery(
                    "SELECT date, heure_debut, heure_fin FROM creneau WHERE id = ? AND artisan_id = ?",
                    new String[]{s(creneauId), s(artisanId)})) {
                if (c.moveToFirst()) {
                    date = c.getString(0);
                    debut = c.getString(1);
                    fin = c.getString(2);
                }
            }
            if (date == null) return INTROUVABLE;

            // Règle 4 : la mise à jour ne réussit que si le créneau est encore libre
            ContentValues v = new ContentValues();
            v.put("etat", "RESERVE");
            v.put("demande_id", demandeId);
            if (db.update("creneau", v, "id = ? AND etat = 'LIBRE'",
                    new String[]{s(creneauId)}) == 0) {
                return PRIS;
            }

            AlerteDao.inserer(db, artisanUser,
                    ctx.getString(R.string.alert_slot_booked, clientNom, date, debut, fin),
                    "IMPORTANT");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // Rappel de rendez-vous : une alerte identique n'est créée qu'une seule fois
    public void ajouterAlerteUnique(long utilisateurId, String message, String niveau) {
        SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT 1 FROM alerte WHERE utilisateur_id = ? AND message = ?",
                new String[]{s(utilisateurId), message})) {
            if (c.moveToFirst()) return;
        }
        AlerteDao.inserer(db, utilisateurId, message, niveau);
    }
}