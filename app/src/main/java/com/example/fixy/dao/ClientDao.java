package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.fixy.database.DatabaseHelper;

public class ClientDao {

    private final DatabaseHelper helper;

    public ClientDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // id de la ligne « client » à partir de l'id du compte (0 si absent)
    public long getIdParUtilisateur(long utilisateurId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id FROM client WHERE utilisateur_id = ?",
                new String[]{String.valueOf(utilisateurId)})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    // {latitude, longitude} ou null si jamais enregistrée
    public double[] getPosition(long utilisateurId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT latitude, longitude FROM client WHERE utilisateur_id = ?",
                new String[]{String.valueOf(utilisateurId)})) {
            if (c.moveToFirst() && !c.isNull(0) && !c.isNull(1)) {
                return new double[]{c.getDouble(0), c.getDouble(1)};
            }
            return null;
        }
    }

    public void mettreAJourPosition(long utilisateurId, double latitude, double longitude) {
        ContentValues v = new ContentValues();
        v.put("latitude", latitude);
        v.put("longitude", longitude);
        helper.getWritableDatabase().update("client", v, "utilisateur_id = ?",
                new String[]{String.valueOf(utilisateurId)});
    }
}