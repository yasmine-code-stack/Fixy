package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.PhotoRealisation;

import java.util.ArrayList;
import java.util.List;

public class PhotoDao {

    private final DatabaseHelper helper;

    public PhotoDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public long ajouter(long artisanId, String chemin) {
        ContentValues v = new ContentValues();
        v.put("artisan_id", artisanId);
        v.put("chemin", chemin);
        return helper.getWritableDatabase().insert("photo_realisation", null, v);
    }

    public List<PhotoRealisation> lister(long artisanId) {
        List<PhotoRealisation> liste = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id, chemin FROM photo_realisation WHERE artisan_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(artisanId)})) {
            while (c.moveToNext()) {
                PhotoRealisation p = new PhotoRealisation();
                p.id = c.getLong(0);
                p.artisanId = artisanId;
                p.chemin = c.getString(1);
                liste.add(p);
            }
        }
        return liste;
    }

    // Supprime la ligne et renvoie le chemin du fichier (pour l'effacer aussi)
    public String supprimer(long photoId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        String chemin = null;
        try (Cursor c = db.rawQuery("SELECT chemin FROM photo_realisation WHERE id = ?",
                new String[]{String.valueOf(photoId)})) {
            if (c.moveToFirst()) chemin = c.getString(0);
        }
        db.delete("photo_realisation", "id = ?", new String[]{String.valueOf(photoId)});
        return chemin;
    }
}