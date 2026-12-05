package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.R;
import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Demande;
import com.example.fixy.model.SosInfo;
import com.example.fixy.model.SosSuivi;
import com.example.fixy.util.DistanceUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SosDao {

    // Délai de réponse d'un artisan, en secondes
    // (60 laisse le temps de changer de compte sur un seul téléphone ; 30 pour la démonstration)
    public static final int DELAI_SECONDES = 60;

    // Règle 2 : seuls les artisans Disponibles à moins de 5 km reçoivent un SOS
    public static final double RAYON_KM = 5.0;

    public static final int OK = 0;
    public static final int INTROUVABLE = 1;
    public static final int EXPIRE = 2;

    private final Context ctx;
    private final DatabaseHelper helper;

    public SosDao(Context context) {
        ctx = context.getApplicationContext();
        helper = DatabaseHelper.getInstance(ctx);
    }

    private static String s(long v) {
        return String.valueOf(v);
    }

    // Secondes écoulées depuis l'envoi, calculées par SQLite (date_envoi est en UTC)
    private static final String ECOULE =
            "(CAST(strftime('%s','now') AS INTEGER) - CAST(strftime('%s', s.date_envoi) AS INTEGER))";

    // ---------- C7 : lancer un SOS ----------
    // Crée la demande critique et alerte le plus proche artisan. Renvoie l'id de la demande,
    // ou 0 si aucun artisan n'est disponible (rien n'est alors enregistré).
    public long lancer(long clientId, long metierId, String description, String adresse,
                       double lat, double lon) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("client_id", clientId);
            v.put("metier_id", metierId);
            v.put("description", description);
            v.put("urgence", Demande.URGENCE_CRITIQUE);
            v.put("adresse", adresse);
            v.put("latitude", lat);
            v.put("longitude", lon);
            long id = db.insertOrThrow("demande", null, v);

            // S2 : diffusion
            if (assignerSuivant(db, id, false) == 0) return 0;   // tout est annulé

            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    // S2 / S3 : envoie le SOS à l'artisan suivant (le plus proche qui n'a pas encore été sollicité).
    // Renvoie l'id du compte alerté, ou 0 s'il n'y a plus personne.
    private long assignerSuivant(SQLiteDatabase db, long demandeId, boolean notifierEchec) {
        long metierId = 0;
        long clientUser = 0;
        String metierNom = "";
        double lat = 0;
        double lon = 0;
        try (Cursor c = db.rawQuery(
                "SELECT d.metier_id, m.nom, d.latitude, d.longitude, cu.id FROM demande d " +
                        "JOIN metier m ON m.id = d.metier_id " +
                        "JOIN client cl ON cl.id = d.client_id " +
                        "JOIN utilisateur cu ON cu.id = cl.utilisateur_id WHERE d.id = ?",
                new String[]{s(demandeId)})) {
            if (!c.moveToFirst() || c.isNull(2) || c.isNull(3)) return 0;
            metierId = c.getLong(0);
            metierNom = c.getString(1);
            lat = c.getDouble(2);
            lon = c.getDouble(3);
            clientUser = c.getLong(4);
        }

        long meilleurArtisan = 0;
        long meilleurUser = 0;
        double meilleureDistance = Double.MAX_VALUE;
        try (Cursor c = db.rawQuery(
                "SELECT a.id, a.utilisateur_id, a.latitude, a.longitude FROM artisan a " +
                        "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                        "WHERE a.metier_id = ? AND a.statut = 'DISPONIBLE' AND u.actif = 1 " +
                        "AND a.latitude IS NOT NULL AND a.longitude IS NOT NULL " +
                        "AND a.id NOT IN (SELECT artisan_id FROM sos_envoi WHERE demande_id = ?)",
                new String[]{s(metierId), s(demandeId)})) {
            while (c.moveToNext()) {
                double d = DistanceUtils.km(lat, lon, c.getDouble(2), c.getDouble(3));
                if (d <= RAYON_KM && d < meilleureDistance) {
                    meilleureDistance = d;
                    meilleurArtisan = c.getLong(0);
                    meilleurUser = c.getLong(1);
                }
            }
        }

        if (meilleurArtisan == 0) {
            if (notifierEchec) {
                ContentValues dv = new ContentValues();
                dv.put("etat", Demande.ETAT_ANNULEE);
                db.update("demande", dv, "id = ?", new String[]{s(demandeId)});
                AlerteDao.inserer(db, clientUser, ctx.getString(R.string.alert_sos_none), "URGENT");
            }
            return 0;
        }

        int ordre = 1;
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM sos_envoi WHERE demande_id = ?",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) ordre = c.getInt(0) + 1;
        }

        ContentValues v = new ContentValues();
        v.put("demande_id", demandeId);
        v.put("artisan_id", meilleurArtisan);
        v.put("ordre", ordre);
        v.put("etat", "EN_ATTENTE");
        db.insertOrThrow("sos_envoi", null, v);

        AlerteDao.inserer(db, meilleurUser,
                ctx.getString(R.string.alert_sos_new, metierNom,
                        DistanceUtils.formater(ctx, meilleureDistance)),
                "URGENT");
        return meilleurUser;
    }

    // ---------- S3 : réattribution quand le délai est dépassé ----------
    public void traiterExpirations() {
        SQLiteDatabase db = helper.getWritableDatabase();
        String condition = "s.etat = 'EN_ATTENTE' AND " + ECOULE + " >= " + DELAI_SECONDES;

        boolean aTraiter;
        try (Cursor c = db.rawQuery("SELECT 1 FROM sos_envoi s WHERE " + condition + " LIMIT 1", null)) {
            aTraiter = c.moveToFirst();
        }
        if (!aTraiter) return;

        db.beginTransaction();
        try {
            List<long[]> expirees = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT s.id, s.demande_id, a.utilisateur_id FROM sos_envoi s " +
                            "JOIN artisan a ON a.id = s.artisan_id WHERE " + condition, null)) {
                while (c.moveToNext()) {
                    expirees.add(new long[]{c.getLong(0), c.getLong(1), c.getLong(2)});
                }
            }

            for (long[] e : expirees) {
                ContentValues v = new ContentValues();
                v.put("etat", "EXPIRE");
                db.update("sos_envoi", v, "id = ?", new String[]{s(e[0])});
                AlerteDao.inserer(db, e[2], ctx.getString(R.string.alert_sos_expired), "INFORMATION");

                String etat = null;
                try (Cursor c = db.rawQuery("SELECT etat FROM demande WHERE id = ?",
                        new String[]{s(e[1])})) {
                    if (c.moveToFirst()) etat = c.getString(0);
                }
                if (Demande.ETAT_ENVOYEE.equals(etat)) assignerSuivant(db, e[1], true);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ---------- A6 : le SOS en attente d'un artisan (avec le temps restant) ----------
    public SosInfo getEnAttente(long artisanId) {
        String sql = "SELECT s.id, s.demande_id, m.nom, d.description, d.adresse, d.latitude, " +
                "d.longitude, cu.nom, a.latitude, a.longitude, " +
                DELAI_SECONDES + " - " + ECOULE + " " +
                "FROM sos_envoi s " +
                "JOIN demande d ON d.id = s.demande_id " +
                "JOIN metier m ON m.id = d.metier_id " +
                "JOIN client cl ON cl.id = d.client_id " +
                "JOIN utilisateur cu ON cu.id = cl.utilisateur_id " +
                "JOIN artisan a ON a.id = s.artisan_id " +
                "WHERE s.artisan_id = ? AND s.etat = 'EN_ATTENTE' AND d.etat = 'ENVOYEE' " +
                "ORDER BY s.id LIMIT 1";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{s(artisanId)})) {
            if (!c.moveToFirst()) return null;
            int secondes = c.getInt(10);
            if (secondes <= 0) return null;       // expiré : sera traité par traiterExpirations()

            SosInfo i = new SosInfo();
            i.sosId = c.getLong(0);
            i.demandeId = c.getLong(1);
            i.metier = c.getString(2);
            i.description = c.getString(3);
            i.adresse = c.getString(4);
            i.clientNom = c.getString(7);
            i.secondes = secondes;
            if (!c.isNull(5) && !c.isNull(6) && !c.isNull(8) && !c.isNull(9)) {
                i.distanceKm = DistanceUtils.km(c.getDouble(8), c.getDouble(9),
                        c.getDouble(5), c.getDouble(6));
            }
            return i;
        }
    }

    // ---------- A6 : accepter ----------
    public int accepter(long demandeId, long artisanId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long sosId = 0;
            long clientId = 0;
            boolean expire = false;
            try (Cursor c = db.rawQuery(
                    "SELECT s.id, d.client_id, " + ECOULE + " FROM sos_envoi s " +
                            "JOIN demande d ON d.id = s.demande_id " +
                            "WHERE s.demande_id = ? AND s.artisan_id = ? AND s.etat = 'EN_ATTENTE' " +
                            "AND d.etat = 'ENVOYEE'",
                    new String[]{s(demandeId), s(artisanId)})) {
                if (c.moveToFirst()) {
                    sosId = c.getLong(0);
                    clientId = c.getLong(1);
                    expire = c.getLong(2) >= DELAI_SECONDES;
                }
            }
            if (sosId == 0) return INTROUVABLE;
            if (expire) return EXPIRE;

            long clientUser = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT utilisateur_id FROM client WHERE id = ?", new String[]{s(clientId)})) {
                if (c.moveToFirst()) clientUser = c.getLong(0);
            }

            double tarif = 0;
            String artisanNom = "";
            try (Cursor c = db.rawQuery(
                    "SELECT a.tarif_horaire, u.nom FROM artisan a " +
                            "JOIN utilisateur u ON u.id = a.utilisateur_id WHERE a.id = ?",
                    new String[]{s(artisanId)})) {
                if (c.moveToFirst()) {
                    tarif = c.getDouble(0);
                    artisanNom = c.getString(1);
                }
            }

            ContentValues sv = new ContentValues();
            sv.put("etat", "ACCEPTE");
            db.update("sos_envoi", sv, "id = ?", new String[]{s(sosId)});

            // Devis créé automatiquement (tarif horaire), pour réutiliser le suivi, la facture et l'avis
            ContentValues dv = new ContentValues();
            dv.put("demande_id", demandeId);
            dv.put("artisan_id", artisanId);
            dv.put("prix", tarif);
            dv.put("duree_estimee", "1");
            dv.put("date_proposee", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
            dv.put("message", "SOS");
            dv.put("etat", "ACCEPTE");
            db.insertOrThrow("devis", null, dv);

            ContentValues de = new ContentValues();
            de.put("etat", Demande.ETAT_ACCEPTEE);
            db.update("demande", de, "id = ?", new String[]{s(demandeId)});

            // Règle 3 : les autres SOS du client sont annulés
            List<Long> autres = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT d.id FROM demande d WHERE d.client_id = ? AND d.id != ? " +
                            "AND d.urgence = 'CRITIQUE' AND d.etat = 'ENVOYEE' " +
                            "AND EXISTS (SELECT 1 FROM sos_envoi x WHERE x.demande_id = d.id)",
                    new String[]{s(clientId), s(demandeId)})) {
                while (c.moveToNext()) autres.add(c.getLong(0));
            }
            for (long id : autres) {
                ContentValues ex = new ContentValues();
                ex.put("etat", "EXPIRE");
                db.update("sos_envoi", ex, "demande_id = ? AND etat = 'EN_ATTENTE'",
                        new String[]{s(id)});
                ContentValues an = new ContentValues();
                an.put("etat", Demande.ETAT_ANNULEE);
                db.update("demande", an, "id = ?", new String[]{s(id)});
            }

            AlerteDao.inserer(db, clientUser,
                    ctx.getString(R.string.alert_sos_accepted, artisanNom), "IMPORTANT");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // ---------- A6 : refuser (passage à l'artisan suivant) ----------
    public int refuser(long demandeId, long artisanId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long sosId = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT s.id FROM sos_envoi s JOIN demande d ON d.id = s.demande_id " +
                            "WHERE s.demande_id = ? AND s.artisan_id = ? AND s.etat = 'EN_ATTENTE' " +
                            "AND d.etat = 'ENVOYEE'",
                    new String[]{s(demandeId), s(artisanId)})) {
                if (c.moveToFirst()) sosId = c.getLong(0);
            }
            if (sosId == 0) return INTROUVABLE;

            ContentValues v = new ContentValues();
            v.put("etat", "REFUSE");
            db.update("sos_envoi", v, "id = ?", new String[]{s(sosId)});

            assignerSuivant(db, demandeId, true);

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // ---------- Suivi côté client ----------
    public SosSuivi suivre(long demandeId, long clientId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        SosSuivi r;
        try (Cursor c = db.rawQuery(
                "SELECT d.etat, m.nom FROM demande d JOIN metier m ON m.id = d.metier_id " +
                        "WHERE d.id = ? AND d.client_id = ?",
                new String[]{s(demandeId), s(clientId)})) {
            if (!c.moveToFirst()) return null;
            r = new SosSuivi();
            r.etatDemande = c.getString(0);
            r.metier = c.getString(1);
        }

        try (Cursor c = db.rawQuery(
                "SELECT s.ordre, u.nom, " + DELAI_SECONDES + " - " + ECOULE + " " +
                        "FROM sos_envoi s JOIN artisan a ON a.id = s.artisan_id " +
                        "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                        "WHERE s.demande_id = ? AND s.etat = 'EN_ATTENTE' LIMIT 1",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) {
                r.enAttente = true;
                r.ordre = c.getInt(0);
                r.artisanNom = c.getString(1);
                r.secondes = Math.max(0, c.getInt(2));
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT u.nom FROM sos_envoi s JOIN artisan a ON a.id = s.artisan_id " +
                        "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                        "WHERE s.demande_id = ? AND s.etat = 'ACCEPTE' LIMIT 1",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) {
                r.accepte = true;
                r.artisanAccepteNom = c.getString(0);
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM sos_envoi WHERE demande_id = ? AND etat IN ('REFUSE','EXPIRE')",
                new String[]{s(demandeId)})) {
            if (c.moveToFirst()) r.nbEchecs = c.getInt(0);
        }
        return r;
    }
}