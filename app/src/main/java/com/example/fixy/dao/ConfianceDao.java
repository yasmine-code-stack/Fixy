package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.AvisInfo;
import com.example.fixy.model.ReclamationInfo;

import java.util.ArrayList;
import java.util.List;

public class ConfianceDao {

    public static final int OK = 0;
    public static final int INTROUVABLE = 1;
    public static final int NON_TERMINEE = 2;
    public static final int DEJA = 3;
    public static final int ETAT_INVALIDE = 4;

    private final DatabaseHelper helper;

    public ConfianceDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static String s(long v) {
        return String.valueOf(v);
    }

    // ---------- S5 : score de fiabilité ----------
    // Moyenne des notes x 20, moins les pénalités des réclamations justifiées (bornée de 0 à 100)
    static void recalculerScore(SQLiteDatabase db, long artisanId) {
        int nb = 0;
        double moyenne = 0;
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*), AVG(av.note) FROM avis av " +
                        "JOIN intervention i ON i.id = av.intervention_id " +
                        "JOIN devis v ON v.id = i.devis_id WHERE v.artisan_id = ?",
                new String[]{s(artisanId)})) {
            if (c.moveToFirst()) {
                nb = c.getInt(0);
                if (nb > 0) moyenne = c.getDouble(1);
            }
        }

        double penalite = 0;
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(CASE r.decision WHEN 'AVERTISSEMENT' THEN 5 " +
                        "WHEN 'BAISSE_SCORE' THEN 15 WHEN 'RETRAIT_BADGE' THEN 10 " +
                        "WHEN 'SUSPENSION' THEN 20 ELSE 0 END), 0) " +
                        "FROM reclamation r " +
                        "JOIN intervention i ON i.id = r.intervention_id " +
                        "JOIN devis v ON v.id = i.devis_id " +
                        "WHERE v.artisan_id = ? AND r.etat IN ('DECIDEE','CLOTUREE')",
                new String[]{s(artisanId)})) {
            if (c.moveToFirst()) penalite = c.getDouble(0);
        }

        double base = nb > 0 ? moyenne * 20 : 100;
        double score = Math.max(0, Math.min(100, base - penalite));
        score = Math.round(score * 10) / 10.0;

        ContentValues v = new ContentValues();
        v.put("score", score);
        db.update("artisan", v, "id = ?", new String[]{s(artisanId)});
    }

    private static void alerterAdmins(SQLiteDatabase db, String message) {
        List<Long> admins = new ArrayList<>();
        try (Cursor c = db.rawQuery(
                "SELECT id FROM utilisateur WHERE role = 'ADMIN' AND actif = 1", null)) {
            while (c.moveToNext()) admins.add(c.getLong(0));
        }
        for (long id : admins) AlerteDao.inserer(db, id, message, "IMPORTANT");
    }

    // ================= AVIS =================
    // C13 : un seul avis par mission, seulement après la fin de l'intervention (règle 7)
    public int creerAvis(long demandeId, long clientId, int note, String commentaire,
                         String messageAlerte) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long interId = 0;
            long artisanId = 0;
            long artisanUser = 0;
            String etape = null;
            try (Cursor c = db.rawQuery(
                    "SELECT i.id, i.etape, a.id, a.utilisateur_id FROM intervention i " +
                            "JOIN demande d ON d.id = i.demande_id " +
                            "JOIN devis v ON v.id = i.devis_id " +
                            "JOIN artisan a ON a.id = v.artisan_id " +
                            "WHERE i.demande_id = ? AND d.client_id = ?",
                    new String[]{s(demandeId), s(clientId)})) {
                if (c.moveToFirst()) {
                    interId = c.getLong(0);
                    etape = c.getString(1);
                    artisanId = c.getLong(2);
                    artisanUser = c.getLong(3);
                }
            }
            if (interId == 0) return INTROUVABLE;
            if (!"TERMINEE".equals(etape)) return NON_TERMINEE;

            try (Cursor c = db.rawQuery("SELECT 1 FROM avis WHERE intervention_id = ?",
                    new String[]{s(interId)})) {
                if (c.moveToFirst()) return DEJA;
            }

            ContentValues v = new ContentValues();
            v.put("intervention_id", interId);
            v.put("note", note);
            v.put("commentaire", commentaire);
            db.insertOrThrow("avis", null, v);

            recalculerScore(db, artisanId);
            AlerteDao.inserer(db, artisanUser, messageAlerte, "INFORMATION");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    private static final String SELECT_AVIS =
            "SELECT av.id, av.note, av.commentaire, av.date, cu.nom FROM avis av " +
                    "JOIN intervention i ON i.id = av.intervention_id " +
                    "JOIN demande d ON d.id = i.demande_id " +
                    "JOIN client c ON c.id = d.client_id " +
                    "JOIN utilisateur cu ON cu.id = c.utilisateur_id ";

    public AvisInfo getAvisParDemande(long demandeId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_AVIS + "WHERE i.demande_id = ?", new String[]{s(demandeId)})) {
            return c.moveToFirst() ? versAvis(c) : null;
        }
    }

    public List<AvisInfo> listerAvisArtisan(long artisanId) {
        List<AvisInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_AVIS + "JOIN devis v ON v.id = i.devis_id " +
                        "WHERE v.artisan_id = ? ORDER BY av.id DESC",
                new String[]{s(artisanId)})) {
            while (c.moveToNext()) liste.add(versAvis(c));
        }
        return liste;
    }

    // {score, moyenne, nombre d'avis}
    public double[] statsArtisan(long artisanId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        double score = 100;
        double moyenne = 0;
        int nb = 0;
        try (Cursor c = db.rawQuery("SELECT score FROM artisan WHERE id = ?",
                new String[]{s(artisanId)})) {
            if (c.moveToFirst()) score = c.getDouble(0);
        }
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*), AVG(av.note) FROM avis av " +
                        "JOIN intervention i ON i.id = av.intervention_id " +
                        "JOIN devis v ON v.id = i.devis_id WHERE v.artisan_id = ?",
                new String[]{s(artisanId)})) {
            if (c.moveToFirst()) {
                nb = c.getInt(0);
                if (nb > 0) moyenne = c.getDouble(1);
            }
        }
        return new double[]{score, moyenne, nb};
    }

    private AvisInfo versAvis(Cursor c) {
        AvisInfo a = new AvisInfo();
        a.id = c.getLong(0);
        a.note = c.getInt(1);
        a.commentaire = c.getString(2);
        a.date = c.getString(3);
        a.clientNom = c.getString(4);
        return a;
    }

    // ================= RÉCLAMATIONS =================
    private static final String SELECT_RECLAMATION =
            "SELECT r.id, r.intervention_id, i.demande_id, r.type, r.description, " +
                    "r.solution_souhaitee, r.reponse_artisan, r.decision, r.etat, r.date, " +
                    "cu.id, cu.nom, au.id, au.nom, a.id, m.nom, v.prix " +
                    "FROM reclamation r " +
                    "JOIN intervention i ON i.id = r.intervention_id " +
                    "JOIN devis v ON v.id = i.devis_id " +
                    "JOIN artisan a ON a.id = v.artisan_id " +
                    "JOIN utilisateur au ON au.id = a.utilisateur_id " +
                    "JOIN demande d ON d.id = i.demande_id " +
                    "JOIN client c ON c.id = d.client_id " +
                    "JOIN utilisateur cu ON cu.id = c.utilisateur_id " +
                    "JOIN metier m ON m.id = d.metier_id ";

    private ReclamationInfo lire(SQLiteDatabase db, String suite, String arg) {
        try (Cursor c = db.rawQuery(SELECT_RECLAMATION + suite, new String[]{arg})) {
            return c.moveToFirst() ? versReclamation(c) : null;
        }
    }

    public ReclamationInfo getReclamation(long id) {
        return lire(helper.getReadableDatabase(), "WHERE r.id = ?", s(id));
    }

    public ReclamationInfo getParDemande(long demandeId) {
        return lire(helper.getReadableDatabase(),
                "WHERE i.demande_id = ? ORDER BY r.id DESC LIMIT 1", s(demandeId));
    }

    public List<ReclamationInfo> listerToutes() {
        List<ReclamationInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_RECLAMATION +
                        "ORDER BY CASE r.etat WHEN 'REPONDUE' THEN 0 WHEN 'ENVOYEE' THEN 1 " +
                        "WHEN 'EN_EXAMEN' THEN 2 WHEN 'DECIDEE' THEN 3 ELSE 4 END, r.id DESC", null)) {
            while (c.moveToNext()) liste.add(versReclamation(c));
        }
        return liste;
    }

    // C14 : créer une réclamation sur une mission réelle (règle 7)
    public int creerReclamation(long demandeId, long clientId, String type, String description,
                                String solution, String msgArtisan, String msgAdmin) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long interId = 0;
            long artisanUser = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT i.id, a.utilisateur_id FROM intervention i " +
                            "JOIN demande d ON d.id = i.demande_id " +
                            "JOIN devis v ON v.id = i.devis_id " +
                            "JOIN artisan a ON a.id = v.artisan_id " +
                            "WHERE i.demande_id = ? AND d.client_id = ?",
                    new String[]{s(demandeId), s(clientId)})) {
                if (c.moveToFirst()) {
                    interId = c.getLong(0);
                    artisanUser = c.getLong(1);
                }
            }
            if (interId == 0) return INTROUVABLE;

            try (Cursor c = db.rawQuery("SELECT 1 FROM reclamation WHERE intervention_id = ?",
                    new String[]{s(interId)})) {
                if (c.moveToFirst()) return DEJA;
            }

            ContentValues v = new ContentValues();
            v.put("intervention_id", interId);
            v.put("type", type);
            v.put("description", description);
            v.put("solution_souhaitee", solution);
            db.insertOrThrow("reclamation", null, v);

            AlerteDao.inserer(db, artisanUser, msgArtisan, "IMPORTANT");
            alerterAdmins(db, msgAdmin);

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // AD3 : l'admin ouvre la réclamation -> « En examen » (le client est informé)
    public void examiner(long id, String msgClient) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ReclamationInfo r = lire(db, "WHERE r.id = ?", s(id));
            if (r == null || !ReclamationInfo.ETAT_ENVOYEE.equals(r.etat)) return;

            ContentValues v = new ContentValues();
            v.put("etat", ReclamationInfo.ETAT_EN_EXAMEN);
            db.update("reclamation", v, "id = ?", new String[]{s(id)});
            AlerteDao.inserer(db, r.clientUserId, msgClient, "INFORMATION");

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // A9 : l'artisan donne sa version
    public int repondre(long id, long artisanUserId, String texte,
                        String msgClient, String msgAdmin) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ReclamationInfo r = lire(db, "WHERE r.id = ?", s(id));
            if (r == null || r.artisanUserId != artisanUserId) return INTROUVABLE;
            if (!ReclamationInfo.ETAT_ENVOYEE.equals(r.etat)
                    && !ReclamationInfo.ETAT_EN_EXAMEN.equals(r.etat)) return ETAT_INVALIDE;

            ContentValues v = new ContentValues();
            v.put("reponse_artisan", texte);
            v.put("etat", ReclamationInfo.ETAT_REPONDUE);
            db.update("reclamation", v, "id = ?", new String[]{s(id)});

            AlerteDao.inserer(db, r.clientUserId, msgClient, "IMPORTANT");
            alerterAdmins(db, msgAdmin);

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // AD4 : décision (avec ses conséquences, dans une seule transaction)
    public int decider(long id, String decision, String msgClient, String msgArtisan) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ReclamationInfo r = lire(db, "WHERE r.id = ?", s(id));
            if (r == null) return INTROUVABLE;
            if (!ReclamationInfo.ETAT_EN_EXAMEN.equals(r.etat)
                    && !ReclamationInfo.ETAT_REPONDUE.equals(r.etat)) return ETAT_INVALIDE;

            ContentValues v = new ContentValues();
            v.put("decision", decision);
            v.put("etat", ReclamationInfo.ETAT_DECIDEE);
            db.update("reclamation", v, "id = ?", new String[]{s(id)});

            if ("RETRAIT_BADGE".equals(decision)) {
                ContentValues a = new ContentValues();
                a.put("verifie", 0);
                db.update("artisan", a, "id = ?", new String[]{s(r.artisanId)});
            }
            if ("SUSPENSION".equals(decision)) {
                ContentValues u = new ContentValues();
                u.put("actif", 0);
                db.update("utilisateur", u, "id = ? AND role != 'ADMIN'",
                        new String[]{s(r.artisanUserId)});
            }

            // Règle 9 : une réclamation justifiée fait baisser le score
            recalculerScore(db, r.artisanId);

            AlerteDao.inserer(db, r.clientUserId, msgClient, "IMPORTANT");
            AlerteDao.inserer(db, r.artisanUserId, msgArtisan, "IMPORTANT");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    // AD5 : clôture, le client et l'artisan sont informés
    public int cloturer(long id, String msgClient, String msgArtisan) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ReclamationInfo r = lire(db, "WHERE r.id = ?", s(id));
            if (r == null) return INTROUVABLE;
            if (!ReclamationInfo.ETAT_DECIDEE.equals(r.etat)) return ETAT_INVALIDE;

            ContentValues v = new ContentValues();
            v.put("etat", ReclamationInfo.ETAT_CLOTUREE);
            db.update("reclamation", v, "id = ?", new String[]{s(id)});

            AlerteDao.inserer(db, r.clientUserId, msgClient, "INFORMATION");
            AlerteDao.inserer(db, r.artisanUserId, msgArtisan, "INFORMATION");

            db.setTransactionSuccessful();
            return OK;
        } finally {
            db.endTransaction();
        }
    }

    private ReclamationInfo versReclamation(Cursor c) {
        ReclamationInfo r = new ReclamationInfo();
        r.id = c.getLong(0);
        r.interventionId = c.getLong(1);
        r.demandeId = c.getLong(2);
        r.type = c.getString(3);
        r.description = c.getString(4);
        r.solution = c.getString(5);
        r.reponse = c.getString(6);
        r.decision = c.getString(7);
        r.etat = c.getString(8);
        r.date = c.getString(9);
        r.clientUserId = c.getLong(10);
        r.clientNom = c.getString(11);
        r.artisanUserId = c.getLong(12);
        r.artisanNom = c.getString(13);
        r.artisanId = c.getLong(14);
        r.metier = c.getString(15);
        r.prix = c.getDouble(16);
        return r;
    }
    // C17 / A11 : historique des réclamations d'un client ou d'un artisan
    public List<ReclamationInfo> listerParClient(long clientUserId) {
        return listerPar("cu.id", clientUserId);
    }

    public List<ReclamationInfo> listerParArtisan(long artisanUserId) {
        return listerPar("au.id", artisanUserId);
    }

    private List<ReclamationInfo> listerPar(String colonne, long userId) {
        List<ReclamationInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_RECLAMATION + "WHERE " + colonne + " = ? ORDER BY r.id DESC",
                new String[]{s(userId)})) {
            while (c.moveToNext()) liste.add(versReclamation(c));
        }
        return liste;
    }
}