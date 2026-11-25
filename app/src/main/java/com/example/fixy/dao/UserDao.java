package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.User;

public class UserDao {

    private final DatabaseHelper helper;

    public UserDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public boolean emailExiste(String email) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT 1 FROM utilisateur WHERE email = ?",
                new String[]{email})) {
            return c.moveToFirst();
        }
    }

    public boolean telephoneExiste(String telephone) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT 1 FROM utilisateur WHERE telephone = ?",
                new String[]{telephone})) {
            return c.moveToFirst();
        }
    }

    public boolean adminExiste() {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT 1 FROM utilisateur WHERE role = 'ADMIN'", null)) {
            return c.moveToFirst();
        }
    }

    // Crée l'utilisateur ET sa ligne client/artisan dans une seule transaction :
    // si une des deux insertions échoue, tout est annulé.
    public long creerCompte(User u, long metierId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("nom", u.getNom());
            v.put("telephone", u.getTelephone());
            v.put("email", u.getEmail());
            v.put("mot_de_passe_hash", u.getMotDePasseHash());
            v.put("sel", u.getSel());
            v.put("role", u.getRole());
            long userId = db.insertOrThrow("utilisateur", null, v);

            ContentValues r = new ContentValues();
            r.put("utilisateur_id", userId);
            if (User.ROLE_CLIENT.equals(u.getRole())) {
                db.insertOrThrow("client", null, r);
            } else if (User.ROLE_ARTISAN.equals(u.getRole())) {
                if (metierId > 0) r.put("metier_id", metierId);
                db.insertOrThrow("artisan", null, r);
            }

            db.setTransactionSuccessful();
            return userId;
        } finally {
            db.endTransaction();
        }
    }

    public User getByEmail(String email) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM utilisateur WHERE email = ?",
                new String[]{email})) {
            return c.moveToFirst() ? versUser(c) : null;
        }
    }

    public User getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM utilisateur WHERE id = ?",
                new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? versUser(c) : null;
        }
    }

    // Transforme une ligne de la base en objet User
    private User versUser(Cursor c) {
        User u = new User();
        u.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        u.setNom(c.getString(c.getColumnIndexOrThrow("nom")));
        u.setTelephone(c.getString(c.getColumnIndexOrThrow("telephone")));
        u.setEmail(c.getString(c.getColumnIndexOrThrow("email")));
        u.setMotDePasseHash(c.getString(c.getColumnIndexOrThrow("mot_de_passe_hash")));
        u.setSel(c.getString(c.getColumnIndexOrThrow("sel")));
        u.setRole(c.getString(c.getColumnIndexOrThrow("role")));
        u.setActif(c.getInt(c.getColumnIndexOrThrow("actif")) == 1);
        u.setDateCreation(c.getString(c.getColumnIndexOrThrow("date_creation")));
        return u;
    }
}