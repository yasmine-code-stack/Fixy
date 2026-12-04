package com.example.fixy.model;

public class ReclamationInfo {
    public static final String ETAT_ENVOYEE = "ENVOYEE";
    public static final String ETAT_EN_EXAMEN = "EN_EXAMEN";
    public static final String ETAT_REPONDUE = "REPONDUE";
    public static final String ETAT_DECIDEE = "DECIDEE";
    public static final String ETAT_CLOTUREE = "CLOTUREE";

    public long id;
    public long interventionId;
    public long demandeId;
    public String type;
    public String description;
    public String solution;
    public String reponse;
    public String decision;
    public String etat;
    public String date;
    public long clientUserId;
    public String clientNom;
    public long artisanUserId;
    public String artisanNom;
    public long artisanId;
    public String metier;
    public double prix;
}