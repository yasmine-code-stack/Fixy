package com.example.fixy.service;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.util.Patterns;

import com.example.fixy.dao.UserDao;
import com.example.fixy.model.User;
import com.example.fixy.util.PasswordUtils;

public class AuthService {

    // Codes de résultat : l'écran les transformera en messages (strings.xml)
    public static final int OK = 0;
    public static final int ERR_CHAMPS_VIDES = 1;
    public static final int ERR_EMAIL_INVALIDE = 2;
    public static final int ERR_MDP_COURT = 3;
    public static final int ERR_EMAIL_EXISTE = 4;
    public static final int ERR_TEL_EXISTE = 5;
    public static final int ERR_INCONNUE = 6;

    private final UserDao userDao;

    public AuthService(Context context) {
        userDao = new UserDao(context);
    }

    public int inscrire(String nom, String telephone, String email,
                        String motDePasse, String role, long metierId) {

        nom = nom == null ? "" : nom.trim();
        telephone = telephone == null ? "" : telephone.trim();
        email = email == null ? "" : email.trim().toLowerCase();

        if (nom.isEmpty() || telephone.isEmpty() || email.isEmpty()
                || motDePasse == null || motDePasse.isEmpty()) {
            return ERR_CHAMPS_VIDES;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return ERR_EMAIL_INVALIDE;
        if (motDePasse.length() < 6) return ERR_MDP_COURT;

        // Règle de gestion 1 : un email / un téléphone = un seul compte
        if (userDao.emailExiste(email)) return ERR_EMAIL_EXISTE;
        if (userDao.telephoneExiste(telephone)) return ERR_TEL_EXISTE;

        // Règle de gestion 10 : mot de passe haché avec un sel, jamais en clair
        String sel = PasswordUtils.genererSel();

        User u = new User();
        u.setNom(nom);
        u.setTelephone(telephone);
        u.setEmail(email);
        u.setSel(sel);
        u.setMotDePasseHash(PasswordUtils.hacher(motDePasse, sel));
        u.setRole(role);

        try {
            userDao.creerCompte(u, metierId);
            return OK;
        } catch (SQLiteConstraintException e) {
            return ERR_INCONNUE;
        }
    }

    // Crée le compte admin au premier lancement s'il n'existe pas
    public void creerAdminParDefaut() {
        if (!userDao.adminExiste()) {
            inscrire("Administrateur", "94529549", "yasminebenamara85@gmail.com",
                    "Admin123", User.ROLE_ADMIN, 0);
        }
    }
}