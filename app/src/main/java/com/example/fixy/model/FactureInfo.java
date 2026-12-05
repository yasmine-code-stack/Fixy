package com.example.fixy.model;

public class FactureInfo {
    public long id;
    public double prix;
    public String date;
    public String metier;
    public String autreNom;     // l'artisan (vu par le client) ou le client (vu par l'artisan)
    public long demandeId;
}
