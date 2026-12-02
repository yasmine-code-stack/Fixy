package com.example.fixy.model;

public class CompteInfo {
    public long userId;
    public long artisanId;     // 0 si ce n'est pas un artisan
    public String nom;
    public String telephone;
    public String email;
    public String role;
    public boolean actif;
    public String metier;      // peut être null
    public boolean verifie;
}