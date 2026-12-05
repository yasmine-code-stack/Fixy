package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;

import java.util.ArrayList;
import java.util.List;

public class DemandeDao {

    public static final int DEVIS_OK = 0;
    public static final int DEVIS_INTROUVABLE = 1;
    public static final int DEVIS_FERME = 2;
    public static final int DEVIS_EXISTE = 3;

    private final DatabaseHelper helper;

    public DemandeDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static final String COLONNES =
            "SELECT d.id, d.client_id, cu.id, cu.nom, d.metier_id, m.nom, d.description, " +
                    "d.photo_chemin, d.urgence, d.adresse, d.latitude, d.longitude, d.etat, d.date_creation, " +
                    "(SELECT COUNT(*) FROM devis x WHERE x.demande_id = d.id), ";

    private static final String MON_DEVIS =
            "(SELECT v.etat FROM devis v WHERE v.demande_id = d.id AND v.artisan_id = ? LIMIT 1)";

    private static final String JOINTURES =
            " FROM demande d " +
                    "JOIN client c ON c.id = d.client_id " +
                    "JOIN utilisateur cu ON cu.id = c.utilisateur_id " +
                    "JOIN metier m ON m.id = d.metier_id ";

    // ---------- C5 / C6 : créer une demande + alerter les artisans du métier (une seule transaction) ----------
    public long creerAvecAlertes(long clientId, long metierId, String description, String photo,
                                 String urgence, String adresse, boolean aPosition,
                                 double lat, double lon, String messageAlerte, String niveauAlerte) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("client_id", clientId);
            v.put("metier_id", metierId);
            v.put("description", description);
            v.put("urgence", urgence);
            v.put("adresse", adresse);
            if (photo != null) v.put("photo_chemin", photo);
            if (aPosition) {
                v.put("latitude", lat);
                v.put("longitude", lon);
            }
            long id = db.insertOrThrow("demande", null, v);

            List<Long> destinataires = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT a.utilisateur_id FROM artisan a " +
                            "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                            "WHERE a.metier_id = ? AND u.actif = 1",
                    new String[]{String.valueOf(metierId)})) {
                while (c.moveToNext()) destinataires.add(c.getLong(0));
            }
            for (long uid : destinataires) {
                AlerteDao.inserer(db, uid, messageAlerte, niveauAlerte);
            }

            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    // ---------- A4 : demandes visibles par un artisan ----------
    // Demandes de son métier encore ouvertes + celles où il a déjà envoyé un devis
    public List<DemandeInfo> listerPourArtisan(long artisanId, long metierId) {
        String sql = COLONNES + MON_DEVIS + JOINTURES
                + "WHERE d.metier_id = ? AND cu.actif = 1 "
                + "AND ((d.etat IN ('ENVOYEE','DEVIS_RECUS') AND NOT EXISTS (SELECT 1 FROM sos_envoi sx WHERE sx.demande_id = d.id)) "                + "OR EXISTS (SELECT 1 FROM devis v2 WHERE v2.demande_id = d.id AND v2.artisan_id = ?)) "
                + "ORDER BY CASE d.urgence WHEN 'CRITIQUE' THEN 0 WHEN 'MOYENNE' THEN 1 ELSE 2 END, "
                + "d.date_creation DESC";

        List<DemandeInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(artisanId), String.valueOf(metierId), String.valueOf(artisanId)})) {
            while (c.moveToNext()) liste.add(versInfo(c));
        }
        return liste;
    }

    public DemandeInfo getInfoPourArtisan(long demandeId, long artisanId) {
        String sql = COLONNES + MON_DEVIS + JOINTURES + "WHERE d.id = ? AND cu.actif = 1";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(artisanId), String.valueOf(demandeId)})) {
            return c.moveToFirst() ? versInfo(c) : null;
        }
    }

    // Le devis envoyé par cet artisan pour cette demande (null s'il n'en a pas envoyé)
    public DevisInfo getMonDevis(long demandeId, long artisanId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id, prix, duree_estimee, date_proposee, message, etat FROM devis " +
                        "WHERE demande_id = ? AND artisan_id = ? LIMIT 1",
                new String[]{String.valueOf(demandeId), String.valueOf(artisanId)})) {
            if (!c.moveToFirst()) return null;
            DevisInfo d = new DevisInfo();
            d.id = c.getLong(0);
            d.demandeId = demandeId;
            d.artisanId = artisanId;
            d.prix = c.getDouble(1);
            d.duree = c.getString(2);
            d.datePropose = c.getString(3);
            d.message = c.getString(4);
            d.etat = c.getString(5);
            return d;
        }
    }

    // ---------- A5 : envoyer un devis (une seule transaction) ----------
    // Devis + passage de la demande à « Devis reçus » + alerte au client
    public int creerDevis(long demandeId, long artisanId, double prix, String duree,
                          String datePropose, String message, String messageAlerte) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String etat = null;
            long clientUserId = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT d.etat, cu.id FROM demande d " +
                            "JOIN client c ON c.id = d.client_id " +
                            "JOIN utilisateur cu ON cu.id = c.utilisateur_id WHERE d.id = ?",
                    new String[]{String.valueOf(demandeId)})) {
                if (c.moveToFirst()) {
                    etat = c.getString(0);
                    clientUserId = c.getLong(1);
                }
            }
            if (etat == null) return DEVIS_INTROUVABLE;
            if (!Demande.ETAT_ENVOYEE.equals(etat) && !Demande.ETAT_DEVIS_RECUS.equals(etat)) {
                return DEVIS_FERME;
            }

            try (Cursor c = db.rawQuery(
                    "SELECT 1 FROM devis WHERE demande_id = ? AND artisan_id = ?",
                    new String[]{String.valueOf(demandeId), String.valueOf(artisanId)})) {
                if (c.moveToFirst()) return DEVIS_EXISTE;
            }

            ContentValues v = new ContentValues();
            v.put("demande_id", demandeId);
            v.put("artisan_id", artisanId);
            v.put("prix", prix);
            v.put("duree_estimee", duree);
            v.put("date_proposee", datePropose);
            v.put("message", message);
            db.insertOrThrow("devis", null, v);

            ContentValues maj = new ContentValues();
            maj.put("etat", Demande.ETAT_DEVIS_RECUS);
            db.update("demande", maj, "id = ?", new String[]{String.valueOf(demandeId)});

            AlerteDao.inserer(db, clientUserId, messageAlerte, "IMPORTANT");

            db.setTransactionSuccessful();
            return DEVIS_OK;
        } finally {
            db.endTransaction();
        }
    }

    private DemandeInfo versInfo(Cursor c) {
        DemandeInfo i = new DemandeInfo();
        i.id = c.getLong(0);
        i.clientId = c.getLong(1);
        i.clientUserId = c.getLong(2);
        i.clientNom = c.getString(3);
        i.metierId = c.getLong(4);
        i.metier = c.getString(5);
        i.description = c.getString(6);
        i.photoChemin = c.getString(7);
        i.urgence = c.getString(8);
        i.adresse = c.getString(9);
        i.aPosition = !c.isNull(10) && !c.isNull(11);
        if (i.aPosition) {
            i.latitude = c.getDouble(10);
            i.longitude = c.getDouble(11);
        }
        i.etat = c.getString(12);
        i.date = c.getString(13);
        i.nbDevis = c.getInt(14);
        i.monDevisEtat = c.getString(15);
        return i;
    }
}