package com.example.fixy.model;

public class Artisan {

    public static final String STATUT_DISPONIBLE = "DISPONIBLE";
    public static final String STATUT_EN_INTERVENTION = "EN_INTERVENTION";
    public static final String STATUT_EN_PAUSE = "EN_PAUSE";
    public static final String STATUT_HORS_LIGNE = "HORS_LIGNE";

    private long id;
    private long utilisateurId;
    private long metierId;
    private double tarifHoraire;
    private String description;
    private String zone;
    private String statut = STATUT_HORS_LIGNE;
    private String heureRetour;
    private double score = 100;
    private boolean verifie;
    private double latitude;
    private double longitude;

    public Artisan() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(long utilisateurId) { this.utilisateurId = utilisateurId; }

    public long getMetierId() { return metierId; }
    public void setMetierId(long metierId) { this.metierId = metierId; }

    public double getTarifHoraire() { return tarifHoraire; }
    public void setTarifHoraire(double tarifHoraire) { this.tarifHoraire = tarifHoraire; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getHeureRetour() { return heureRetour; }
    public void setHeureRetour(String heureRetour) { this.heureRetour = heureRetour; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public boolean isVerifie() { return verifie; }
    public void setVerifie(boolean verifie) { this.verifie = verifie; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}