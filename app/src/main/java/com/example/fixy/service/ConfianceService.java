package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.ConfianceDao;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.AvisInfo;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.User;
import com.example.fixy.util.ReclamationUi;

import java.util.ArrayList;
import java.util.List;

public class ConfianceService {

    public static final int OK = 0;
    public static final int ERR_NOTE = 1;
    public static final int ERR_NON_TERMINEE = 2;
    public static final int ERR_DEJA_NOTE = 3;
    public static final int ERR_INCONNUE = 4;
    public static final int ERR_DESCRIPTION = 5;
    public static final int ERR_ETAT = 6;
    public static final int ERR_REPONSE = 7;
    public static final int ERR_SANS_MISSION = 8;
    public static final int ERR_DEJA_RECLAMATION = 9;

    private final Context ctx;
    private final ConfianceDao dao;
    private final ClientDao clientDao;
    private final UserDao userDao;

    public ConfianceService(Context context) {
        ctx = context.getApplicationContext();
        dao = new ConfianceDao(ctx);
        clientDao = new ClientDao(ctx);
        userDao = new UserDao(ctx);
    }

    private String nomDe(long userId) {
        User u = userDao.getById(userId);
        return u != null ? u.getNom() : "";
    }

    private boolean estAdmin(String role) {
        return User.ROLE_ADMIN.equals(role);
    }

    // ================= Avis =================
    public AvisInfo getAvis(long demandeId) {
        return dao.getAvisParDemande(demandeId);
    }

    public List<AvisInfo> getAvisArtisan(long artisanId) {
        return dao.listerAvisArtisan(artisanId);
    }

    // {score, moyenne, nombre d'avis}
    public double[] getStats(long artisanId) {
        return dao.statsArtisan(artisanId);
    }

    // C13
    public int noter(long userId, long demandeId, int note, String commentaire) {
        if (note < 1 || note > 5) return ERR_NOTE;
        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return ERR_INCONNUE;

        String alerte = ctx.getString(R.string.alert_new_review, nomDe(userId), note);
        try {
            switch (dao.creerAvis(demandeId, clientId, note,
                    commentaire == null ? "" : commentaire.trim(), alerte)) {
                case ConfianceDao.OK:           return OK;
                case ConfianceDao.NON_TERMINEE: return ERR_NON_TERMINEE;
                case ConfianceDao.DEJA:         return ERR_DEJA_NOTE;
                default:                        return ERR_INCONNUE;
            }
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // ================= Réclamations =================
    private boolean autorise(ReclamationInfo r, long userId, String role) {
        if (r == null) return false;
        if (estAdmin(role)) return true;
        if (User.ROLE_CLIENT.equals(role)) return r.clientUserId == userId;
        if (User.ROLE_ARTISAN.equals(role)) return r.artisanUserId == userId;
        return false;
    }

    // La réclamation d'une mission, si la personne y a droit (sinon null)
    public ReclamationInfo getReclamationDemande(long userId, String role, long demandeId) {
        ReclamationInfo r = dao.getParDemande(demandeId);
        return autorise(r, userId, role) ? r : null;
    }

    public ReclamationInfo getReclamation(long userId, String role, long id) {
        ReclamationInfo r = dao.getReclamation(id);
        return autorise(r, userId, role) ? r : null;
    }

    // Ouverture de l'écran : pour l'admin, la réclamation passe à « En examen » (AD3)
    public ReclamationInfo ouvrir(long userId, String role, long id) {
        ReclamationInfo r = getReclamation(userId, role, id);
        if (r != null && estAdmin(role)
                && ReclamationInfo.ETAT_ENVOYEE.equals(r.etat)) {
            dao.examiner(id, ctx.getString(R.string.alert_claim_examining));
            r = getReclamation(userId, role, id);
        }
        return r;
    }

    public List<ReclamationInfo> getToutes(String role) {
        return estAdmin(role) ? dao.listerToutes() : new ArrayList<>();
    }

    // C14
    public int creerReclamation(long userId, long demandeId, int typeIndex,
                                String description, String solution) {
        description = description == null ? "" : description.trim();
        if (description.length() < 10) return ERR_DESCRIPTION;
        if (typeIndex < 0 || typeIndex >= ReclamationUi.TYPES.length) {
            typeIndex = ReclamationUi.TYPES.length - 1;
        }

        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return ERR_INCONNUE;

        String nom = nomDe(userId);
        try {
            int r = dao.creerReclamation(demandeId, clientId, ReclamationUi.TYPES[typeIndex],
                    description, solution == null ? "" : solution.trim(),
                    ctx.getString(R.string.alert_claim_new_artisan, nom),
                    ctx.getString(R.string.alert_claim_new_admin, nom));
            switch (r) {
                case ConfianceDao.OK:         return OK;
                case ConfianceDao.INTROUVABLE: return ERR_SANS_MISSION;
                case ConfianceDao.DEJA:       return ERR_DEJA_RECLAMATION;
                default:                      return ERR_INCONNUE;
            }
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // A9
    public int repondre(long userId, long id, String texte) {
        texte = texte == null ? "" : texte.trim();
        if (texte.length() < 5) return ERR_REPONSE;
        try {
            int r = dao.repondre(id, userId, texte,
                    ctx.getString(R.string.alert_claim_answered_client),
                    ctx.getString(R.string.alert_claim_answered_admin));
            if (r == ConfianceDao.OK) return OK;
            if (r == ConfianceDao.ETAT_INVALIDE) return ERR_ETAT;
            return ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // AD4
    public int decider(String role, long id, int decisionIndex) {
        if (!estAdmin(role)) return ERR_INCONNUE;
        if (decisionIndex < 0 || decisionIndex >= ReclamationUi.DECISIONS.length) {
            return ERR_INCONNUE;
        }
        String code = ReclamationUi.DECISIONS[decisionIndex];
        String message = ctx.getString(R.string.alert_claim_decided,
                ReclamationUi.decision(ctx, code));
        try {
            int r = dao.decider(id, code, message, message);
            if (r == ConfianceDao.OK) return OK;
            if (r == ConfianceDao.ETAT_INVALIDE) return ERR_ETAT;
            return ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // AD5
    public int cloturer(String role, long id) {
        if (!estAdmin(role)) return ERR_INCONNUE;
        String message = ctx.getString(R.string.alert_claim_closed);
        try {
            int r = dao.cloturer(id, message, message);
            if (r == ConfianceDao.OK) return OK;
            if (r == ConfianceDao.ETAT_INVALIDE) return ERR_ETAT;
            return ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }
    // C17 / A11 : historique des réclamations selon le rôle
    public List<ReclamationInfo> getHistoriqueReclamations(long userId, String role) {
        if (User.ROLE_CLIENT.equals(role)) return dao.listerParClient(userId);
        if (User.ROLE_ARTISAN.equals(role)) return dao.listerParArtisan(userId);
        return estAdmin(role) ? dao.listerToutes() : new ArrayList<>();
    }
}