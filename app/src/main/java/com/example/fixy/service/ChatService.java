package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.dao.ChatDao;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.MessageInfo;
import com.example.fixy.model.User;

import java.util.ArrayList;
import java.util.List;

public class ChatService {

    public static final int OK = 0;
    public static final int ERR_VIDE = 1;
    public static final int ERR_INTERDIT = 2;
    public static final int ERR_INCONNUE = 3;

    private final Context ctx;
    private final ChatDao dao;
    private final UserDao userDao;

    public ChatService(Context context) {
        ctx = context.getApplicationContext();
        dao = new ChatDao(ctx);
        userDao = new UserDao(ctx);
    }

    // C18 / A12 : seuls le client et l'artisan d'une mission acceptée peuvent discuter
    public boolean autorise(long userId, long autreId) {
        return userId != autreId && dao.peutDiscuter(userId, autreId);
    }

    public List<MessageInfo> lister(long userId, long autreId) {
        return autorise(userId, autreId) ? dao.lister(userId, autreId) : new ArrayList<>();
    }

    public int envoyer(long userId, long autreId, String texte) {
        texte = texte == null ? "" : texte.trim();
        if (texte.isEmpty()) return ERR_VIDE;
        if (texte.length() > 500) texte = texte.substring(0, 500);
        if (!autorise(userId, autreId)) return ERR_INTERDIT;

        User u = userDao.getById(userId);
        String alerte = ctx.getString(R.string.alert_new_message, u != null ? u.getNom() : "");
        try {
            dao.envoyer(userId, autreId, texte, alerte);
            return OK;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }
}