package com.example.fixy.model;

public class User {

    // Constantes pour éviter les fautes de frappe sur les rôles
    public static final String ROLE_CLIENT = "CLIENT";
    public static final String ROLE_ARTISAN = "ARTISAN";
    public static final String ROLE_ADMIN = "ADMIN";

    private long id;
    private String nom;
    private String telephone;
    private String email;
    private String motDePasseHash;
    private String sel;
    private String role;
    private boolean actif;
    private String dateCreation;

    public User() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMotDePasseHash() { return motDePasseHash; }
    public void setMotDePasseHash(String motDePasseHash) { this.motDePasseHash = motDePasseHash; }

    public String getSel() { return sel; }
    public void setSel(String sel) { this.sel = sel; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public String getDateCreation() { return dateCreation; }
    public void setDateCreation(String dateCreation) { this.dateCreation = dateCreation; }
}