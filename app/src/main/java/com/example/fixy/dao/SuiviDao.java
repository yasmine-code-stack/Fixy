package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;
import com.example.fixy.model.SuiviInfo;

import java.util.ArrayList;
import java.util.List;

public class SuiviDao {

    public static final int OK = 0;
    public static final int INTROUVABLE = 1;
    public static final int FERME = 2;
    public static final int OCCUPE = 3;
    public static final int DEJA_TERMINEE = 4;

    private final DatabaseHelper helper;

    public SuiviDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static String s(long v) {
        return String.valueOf(v);
    }

    private static final String SELECT_DEMANDE =
            "SELECT d.id, d.client_id, cu.id, cu.nom, d.metier_id, m.nom, d.description, " +
                    "d.photo_chemin, d.urgence, d.adresse, d.latitude, d.longitude, d.etat, d.date_creation, " +
                    "(SELECT COUNT(*) FROM devis x WHERE x.demande_id = d.id) " +
                    "FROM demande d " +
                    "JOIN client c ON c.id = d.client_id " +
                    "JOIN utilisateur cu ON cu.id = c.utilisateur_id " +
                    "JOIN metier m ON m.id = d.metier_id ";

    // ---------- Côté client ----------
    public List<DemandeInfo> listerDemandesClient(long clientId) {
        List<DemandeInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_DEMANDE + "WHERE d.client_id = ? ORDER BY d.id DESC",
                new String[]{s(clientId)})) {
            while (c.moveToNext()) liste.add(versDemande(c));
        }
        return liste;
    }

    public DemandeInfo getDemandeClient(long demandeId, long clientId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_DEMANDE + "WHERE d.id = ? AND d.client_id = ?",
                new String[]{s(demandeId), s(clientId)})) {
            return c.moveToFirst() ? versDemande(c) : null;
        }
    }

    // C8 : tous les devis d'une demande
    public List<DevisInfo> listerDevis(long demandeId) {
        List<DevisInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT v.id, v.artisan_id, u.nom, a.score, a.verifie, a.latitude, a.longitude, " +
                        "v.prix, v.duree_estimee, v.date_proposee, v.message, v.etat " +
                        "FROM devis v " +
                        "JOIN artisan a ON a.id = v.artisan_id " +
                        "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                        "WHERE v.demande_id = ? ORDER BY v.id",
                new String[]{s(demandeId)})) {
            while (c.moveToNext()) {
                DevisInfo d = new DevisInfo();
                d.id = c.getLong(0);
                d.demandeId = demandeId;
                d.artisanId = c.getLong(1);
                d.artisanNom = c.getString(2);
                d.artisanScore = c.getDouble(3);
                d.artisanVerifie = c.getInt(4) == 1;
                d.artisanPosition = !c.isNull(5) && !c.isNull(6);
                if (d.artisanPosition) {
                    d.artisanLat = c.getDouble(5);
                    d.artisanLon = c.getDouble(6);
                }
                d.prix = c.getDouble(7);
                d.duree = c.getString(8);
                d.datePropose = c.getString(9);
                d.message = c.getString(10);
                d.etat = c.getString(11);
                liste.add(d);
            }
        }
        return liste;
    }

    // C9 : choisir un devis. Une seule transaction :
    // devis accepté, autres refusés, demande « Acceptée », alertes à tous les artisans concernés.
    public int choisirDevis(long demandeId, long devisId, long clientId,
                            String msgAccepte, String msgRefuse) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String etat = null;
            try (Cursor c = db.rawQuery(
                    "SELECT etat FROM demande WHERE id = ? AND client_id = ?",
                    new String[]{s(demandeId), s(clientId)})) {
                if (c.moveToFirst()) etat = c.getString(0);
            }
            if (etat == null) return INTROUVABLE;
            if (!Demande.ETAT_ENVOYEE.equals(etat) && !Demande.ETAT_DEVIS_RECUS.equals(etat)) {
                return FERME;
            }

            long artisanUser = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT a.utilisateur_id FROM devis v JOIN artisan a ON a.id = v.artisan_id " +
                            "WHERE v.id = ? AND v.demande_id = ? AND v.etat = 'EN_ATTENTE'",
                    new String[]{s(devisId), s(demandeId)})) {
                if (c.moveToFirst()) artisanUser = c.getLong(0);
            }
            if (artisanUser == 0) return INTROUVABLE;

            List<Long> autres = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT a.utilisateur_id FROM devis v JOIN artisan a ON a.id = v.artisan_id " +
                            "WHERE v.demande_id = ? AND v.id != ? AND v.etat = 'EN_ATTENTE'",
                    new String[]{s(demandeId), s(devisId)})) {
                while (c.moveToNext()) autres.add(c.getLong(0));
            }

            ContentValues accepte = new ContentValues();
            accepte.put("etat", "ACCEPTE");
            db.update("devis", accepte, "id = ?", new String[]{s(devisId)});

            ContentValues refuse = new ContentValues();
            refuse.put("etat", "REFUSE");
            db.update("devis", refuse, "demande_id = ? AND id != ? AND etat = 'EN_ATTENTE'",
                    new String[]{s(demandeId), s(devisId)});

            ContentValues demande = new ContentValues();
            demande.put("etat", Demande.ETAT_ACCEPTEE);
            db.update("demande", demande, "id = ?", new String[]{s(demandeId)});

            AlerteDao.inserer(db, artisanUser, msgAccepte, "IMPORTANT");
            for (long u : autres) AlerteDao.inserer(db, u, msgRefuse, "INFORMATION");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // ---------- Côté artisan ----------
    // Missions : demandes dont le devis de cet artisan a été accepté
    public List<DemandeInfo> listerMissionsArtisan(long artisanId) {
        List<DemandeInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_DEMANDE +
                        "JOIN devis v ON v.demande_id = d.id AND v.artisan_id = ? AND v.etat = 'ACCEPTE' " +
                        "WHERE d.etat IN ('ACCEPTEE','EN_COURS','TERMINEE') " +
                        "ORDER BY CASE d.etat WHEN 'EN_COURS' THEN 0 WHEN 'ACCEPTEE' THEN 1 ELSE 2 END, d.id DESC",
                new String[]{s(artisanId)})) {
            while (c.moveToNext()) liste.add(versDemande(c));
        }
        return liste;
    }

    public DemandeInfo getMissionArtisan(long demandeId, long artisanId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_DEMANDE +
                        "JOIN devis v ON v.demande_id = d.id AND v.artisan_id = ? AND v.etat = 'ACCEPTE' " +
                        "WHERE d.id = ?",
                new String[]{s(artisanId), s(demandeId)})) {
            return c.moveToFirst() ? versDemande(c) : null;
        }
    }

    // ---------- Suivi (client et artisan) ----------
    public SuiviInfo getSuivi(long demandeId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        SuiviInfo suivi = null;

        try (Cursor c = db.rawQuery(
                "SELECT v.id, v.prix, v.duree_estimee, v.date_proposee, a.id, a.utilisateur_id, u.nom " +
                        "FROM devis v " +
                        "JOIN artisan a ON a.id = v.artisan_id " +
                        "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                        "WHERE v.demande_id = ? AND v.etat = 'ACCEPTE' LIMIT 1",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) {
                suivi = new SuiviInfo();
                suivi.devisId = c.getLong(0);
                suivi.prix = c.getDouble(1);
                suivi.duree = c.getString(2);
                suivi.datePropose = c.getString(3);
                suivi.artisanId = c.getLong(4);
                suivi.artisanUserId = c.getLong(5);
                suivi.artisanNom = c.getString(6);
            }
        }
        if (suivi == null) return null;

        try (Cursor c = db.rawQuery("SELECT id, etape FROM intervention WHERE demande_id = ?",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) {
                suivi.interventionId = c.getLong(0);
                suivi.etape = c.getString(1);
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT f.id, f.prix, f.date FROM facture f " +
                        "JOIN intervention i ON i.id = f.intervention_id WHERE i.demande_id = ?",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) {
                suivi.aFacture = true;
                suivi.factureId = c.getLong(0);
                suivi.facturePrix = c.getDouble(1);
                suivi.factureDate = c.getString(2);
            }
        }
        return suivi;
    }

    // A8 : faire avancer l'intervention. Une seule transaction.
    // messages[0..3] : alertes envoyées au client pour EN_ROUTE, SUR_PLACE, EN_COURS, TERMINEE
    public int avancer(long demandeId, long artisanId, String[] messages) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String etatDemande = null;
            long clientUser = 0;
            long devisId = 0;
            double prix = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT d.etat, cu.id, v.id, v.prix FROM demande d " +
                            "JOIN client c ON c.id = d.client_id " +
                            "JOIN utilisateur cu ON cu.id = c.utilisateur_id " +
                            "JOIN devis v ON v.demande_id = d.id AND v.artisan_id = ? AND v.etat = 'ACCEPTE' " +
                            "WHERE d.id = ?",
                    new String[]{s(artisanId), s(demandeId)})) {
                if (c.moveToFirst()) {
                    etatDemande = c.getString(0);
                    clientUser = c.getLong(1);
                    devisId = c.getLong(2);
                    prix = c.getDouble(3);
                }
            }
            if (etatDemande == null) return INTROUVABLE;

            long interId = 0;
            String etape = null;
            try (Cursor c = db.rawQuery("SELECT id, etape FROM intervention WHERE demande_id = ?",
                    new String[]{s(demandeId)})) {
                if (c.moveToFirst()) {
                    interId = c.getLong(0);
                    etape = c.getString(1);
                }
            }

            String nouvelle = null;
            int idx = 0;

            if (interId == 0) {
                // Démarrage : l'artisan se met en route
                if (!Demande.ETAT_ACCEPTEE.equals(etatDemande)) return INTROUVABLE;

                String statut = null;
                try (Cursor c = db.rawQuery("SELECT statut FROM artisan WHERE id = ?",
                        new String[]{s(artisanId)})) {
                    if (c.moveToFirst()) statut = c.getString(0);
                }
                if (Artisan.STATUT_EN_INTERVENTION.equals(statut)) return OCCUPE;

                ContentValues v = new ContentValues();
                v.put("demande_id", demandeId);
                v.put("devis_id", devisId);
                v.put("etape", "EN_ROUTE");
                interId = db.insertOrThrow("intervention", null, v);
                nouvelle = "EN_ROUTE";
                idx = 0;

                ContentValues d = new ContentValues();
                d.put("etat", Demande.ETAT_EN_COURS);
                db.update("demande", d, "id = ?", new String[]{s(demandeId)});

                // S4 : l'artisan passe automatiquement « En intervention »
                ContentValues a = new ContentValues();
                a.put("statut", Artisan.STATUT_EN_INTERVENTION);
                a.putNull("heure_retour");
                db.update("artisan", a, "id = ?", new String[]{s(artisanId)});
            } else {
                if ("EN_ROUTE".equals(etape)) {
                    nouvelle = "SUR_PLACE";
                    idx = 1;
                } else if ("SUR_PLACE".equals(etape)) {
                    nouvelle = "EN_COURS";
                    idx = 2;
                } else if ("EN_COURS".equals(etape)) {
                    nouvelle = "TERMINEE";
                    idx = 3;
                } else {
                    return DEJA_TERMINEE;
                }

                ContentValues v = new ContentValues();
                v.put("etape", nouvelle);
                v.put("date_maj", "CURRENT_TIMESTAMP");
                db.execSQL("UPDATE intervention SET etape = ?, date_maj = CURRENT_TIMESTAMP WHERE id = ?",
                        new Object[]{nouvelle, interId});

                if (idx == 3) {
                    ContentValues d = new ContentValues();
                    d.put("etat", Demande.ETAT_TERMINEE);
                    db.update("demande", d, "id = ?", new String[]{s(demandeId)});

                    // S4 : retour automatique à « Disponible »
                    ContentValues a = new ContentValues();
                    a.put("statut", Artisan.STATUT_DISPONIBLE);
                    a.putNull("heure_retour");
                    db.update("artisan", a, "id = ?", new String[]{s(artisanId)});

                    // S6 : facture générée automatiquement
                    ContentValues f = new ContentValues();
                    f.put("intervention_id", interId);
                    f.put("prix", prix);
                    db.insertOrThrow("facture", null, f);
                }
            }

            ContentValues h = new ContentValues();
            h.put("intervention_id", interId);
            h.put("etape", nouvelle);
            db.insertOrThrow("historique_etape", null, h);

            AlerteDao.inserer(db, clientUser, messages[idx], idx == 3 ? "IMPORTANT" : "INFORMATION");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    private DemandeInfo versDemande(Cursor c) {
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
        return i;
    }
}