package fr.ecole.location.vehicule.model;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Véhicule du point de vue métier : aucune dépendance à JPA.
 * Le constructeur normalise la saisie (espaces retirés, immatriculation en majuscules).
 */
public class Vehicule {
    private final Long id;
    private final String marque;
    private final String modele;
    private final String motorisation;
    private final String couleur;
    private final String immatriculation;
    private final LocalDate dateAcquisition;
    private EtatVehicule etat;

    public Vehicule(Long id, String marque, String modele, String motorisation, String couleur,
                    String immatriculation, LocalDate dateAcquisition, EtatVehicule etat) {
        this.id = id;
        this.marque = marque.strip();
        this.modele = modele.strip();
        this.motorisation = motorisation.strip();
        this.couleur = couleur.strip();
        this.immatriculation = immatriculation.strip().toUpperCase(Locale.ROOT);
        this.dateAcquisition = dateAcquisition;
        this.etat = etat;
    }

    /** Véhicule pas encore enregistré : il entre dans le parc à l'état disponible. */
    public static Vehicule nouveau(String marque, String modele, String motorisation, String couleur,
                                   String immatriculation, LocalDate dateAcquisition) {
        return new Vehicule(null, marque, modele, motorisation, couleur, immatriculation, dateAcquisition,
                EtatVehicule.DISPONIBLE);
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
