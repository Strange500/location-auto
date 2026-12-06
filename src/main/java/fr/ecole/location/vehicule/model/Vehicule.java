package fr.ecole.location.vehicule.model;

import java.time.LocalDate;
import java.util.Locale;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Vehicule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String marque;
    private String modele;
    private String motorisation;
    private String couleur;
    private String immatriculation;
    private LocalDate dateAcquisition;

    @Enumerated(EnumType.STRING)
    private EtatVehicule etat;

    protected Vehicule() {
    }

    public Vehicule(String marque, String modele, String motorisation, String couleur, String immatriculation, LocalDate dateAcquisition) {
        this.marque = marque.strip();
        this.modele = modele.strip();
        this.motorisation = motorisation.strip();
        this.couleur = couleur.strip();
        this.immatriculation = immatriculation.strip().toUpperCase(Locale.ROOT);
        this.dateAcquisition = dateAcquisition;
        etat = EtatVehicule.DISPONIBLE;
    }

    public Long getId() { return id; }
    public String getMarque() { return marque; }
    public String getModele() { return modele; }
    public String getMotorisation() { return motorisation; }
    public String getCouleur() { return couleur; }
    public String getImmatriculation() { return immatriculation; }
    public LocalDate getDateAcquisition() { return dateAcquisition; }
    public EtatVehicule getEtat() { return etat; }

    public String getDesignation() {
        return marque + " " + modele;
    }

    public void changerEtat(EtatVehicule etat) {
        this.etat = etat;
    }
}
