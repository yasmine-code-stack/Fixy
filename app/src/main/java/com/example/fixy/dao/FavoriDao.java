package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;

public class FavoriDao {

    private final DatabaseHelper helper;

    public FavoriDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public boolean estFavori(long clientId, long artisanId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM favori WHERE client_id = ? AND artisan_id = ?",
                new String[]{String.valueOf(clientId), String.valueOf(artisanId)})) {
            return c.moveToFirst();
        }
    }

    public void ajouter(long clientId, long artisanId) {
        ContentValues v = new ContentValues();
        v.put("client_id", clientId);
        v.put("artisan_id", artisanId);
        // UNIQUE(client_id, artisan_id) : un doublon est ignoré
        helper.getWritableDatabase().insertWithOnConflict(
                "favori", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void retirer(long clientId, long artisanId) {
        helper.getWritableDatabase().delete("favori",
                "client_id = ? AND artisan_id = ?",
                new String[]{String.valueOf(clientId), String.valueOf(artisanId)});
    }
}