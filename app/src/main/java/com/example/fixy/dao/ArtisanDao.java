package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Artisan;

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