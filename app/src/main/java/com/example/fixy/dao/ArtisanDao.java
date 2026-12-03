package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.ArtisanInfo;

import java.util.ArrayList;
import java.util.List;

public class ArtisanDao {

    private final DatabaseHelper helper;

    public ArtisanDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // Retrouve l'artisan à partir de l'id de son compte utilisateur
    public Artisan getByUtilisateurId(long utilisateurId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM artisan WHERE utilisateur_id = ?",
                new String[]{String.valueOf(utilisateurId)})) {
            return c.moveToFirst() ? versArtisan(c) : null;
        }
    }

    public boolean mettreAJourProfil(long artisanId, long metierId, double tarif,
                                     String description, String zone) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        if (metierId > 0) v.put("metier_id", metierId); else v.putNull("metier_id");
        v.put("tarif_horaire", tarif);
        v.put("description", description);
        v.put("zone", zone);
        return db.update("artisan", v, "id = ?",
                new String[]{String.valueOf(artisanId)}) > 0;
    }

    public boolean mettreAJourStatut(long artisanId, String statut, String heureRetour) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("statut", statut);
        if (heureRetour != null) v.put("heure_retour", heureRetour);
        else v.putNull("heure_retour");
        return db.update("artisan", v, "id = ?",
                new String[]{String.valueOf(artisanId)}) > 0;
    }

    public void mettreAJourPosition(long artisanId, double latitude, double longitude) {
        ContentValues v = new ContentValues();
        v.put("latitude", latitude);
        v.put("longitude", longitude);
        helper.getWritableDatabase().update("artisan", v, "id = ?",
                new String[]{String.valueOf(artisanId)});
    }

    // ---------- Consultation par le client ----------
    private static final String SELECT_INFO =
            "SELECT a.id, u.id, u.nom, m.nom, a.description, a.zone, a.statut, a.heure_retour, " +
                    "a.tarif_horaire, a.score, a.verifie, a.latitude, a.longitude " +
                    "FROM artisan a " +
                    "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                    "JOIN metier m ON m.id = a.metier_id ";

    // metierId > 0 : un métier ; 0 : tous ; < 0 : métier introuvable (liste vide)
    public List<ArtisanInfo> getListe(long metierId) {
        List<ArtisanInfo> liste = new ArrayList<>();
        if (metierId < 0) return liste;

        String sql = SELECT_INFO + "WHERE u.actif = 1"
                + (metierId > 0 ? " AND a.metier_id = ?" : "")
                + " ORDER BY CASE a.statut WHEN 'DISPONIBLE' THEN 0 WHEN 'EN_PAUSE' THEN 1 "
                + "WHEN 'EN_INTERVENTION' THEN 2 ELSE 3 END, a.score DESC, u.nom";
        String[] args = metierId > 0 ? new String[]{String.valueOf(metierId)} : null;

        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) liste.add(versInfo(c));
        }
        return liste;
    }

    public ArtisanInfo getInfo(long artisanId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_INFO + "WHERE a.id = ? AND u.actif = 1",
                new String[]{String.valueOf(artisanId)})) {
            return c.moveToFirst() ? versInfo(c) : null;
        }
    }

    // Artisans favoris d'un client (C16)
    public List<ArtisanInfo> getFavoris(long clientId) {
        List<ArtisanInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_INFO + "JOIN favori f ON f.artisan_id = a.id " +
                        "WHERE f.client_id = ? AND u.actif = 1 ORDER BY u.nom",
                new String[]{String.valueOf(clientId)})) {
            while (c.moveToNext()) liste.add(versInfo(c));
        }
        return liste;
    }

    private ArtisanInfo versInfo(Cursor c) {
        ArtisanInfo i = new ArtisanInfo();
        i.artisanId = c.getLong(0);
        i.userId = c.getLong(1);
        i.nom = c.getString(2);
        i.metier = c.getString(3);
        i.description = c.getString(4);
        i.zone = c.getString(5);
        i.statut = c.getString(6);
        i.heureRetour = c.getString(7);
        i.tarif = c.getDouble(8);
        i.score = c.getDouble(9);
        i.verifie = c.getInt(10) == 1;
        i.aPosition = !c.isNull(11) && !c.isNull(12);
        if (i.aPosition) {
            i.latitude = c.getDouble(11);
            i.longitude = c.getDouble(12);
        }
        return i;
    }

    private Artisan versArtisan(Cursor c) {
        Artisan a = new Artisan();
        a.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        a.setUtilisateurId(c.getLong(c.getColumnIndexOrThrow("utilisateur_id")));
        a.setMetierId(c.getLong(c.getColumnIndexOrThrow("metier_id")));   // NULL -> 0
        a.setTarifHoraire(c.getDouble(c.getColumnIndexOrThrow("tarif_horaire")));
        a.setDescription(c.getString(c.getColumnIndexOrThrow("description")));
        a.setZone(c.getString(c.getColumnIndexOrThrow("zone")));
        a.setStatut(c.getString(c.getColumnIndexOrThrow("statut")));
        a.setHeureRetour(c.getString(c.getColumnIndexOrThrow("heure_retour")));
        a.setScore(c.getDouble(c.getColumnIndexOrThrow("score")));
        a.setVerifie(c.getInt(c.getColumnIndexOrThrow("verifie")) == 1);
        a.setLatitude(c.getDouble(c.getColumnIndexOrThrow("latitude")));
        a.setLongitude(c.getDouble(c.getColumnIndexOrThrow("longitude")));
        return a;
    }
}