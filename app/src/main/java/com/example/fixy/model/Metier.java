package com.example.fixy.model;

public class Metier {
    private long id;
    private String nom;

    public Metier() {}

    public Metier(long id, String nom) {
        this.id = id;
        this.nom = nom;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    // Utile pour afficher le métier dans une liste déroulante (Spinner)
    @Override
    public String toString() { return nom; }
}