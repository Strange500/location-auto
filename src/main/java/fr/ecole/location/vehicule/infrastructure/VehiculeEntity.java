package fr.ecole.location.vehicule.infrastructure;

import java.time.LocalDate;

import fr.ecole.location.vehicule.model.EtatVehicule;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Représentation de la table {@code vehicule}. Ne sort jamais de la couche infrastructure. */
@Entity
@Table(name = "vehicule")
public class VehiculeEntity {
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

    protected VehiculeEntity() {
    }

    public VehiculeEntity(Long id, String marque, String modele, String motorisation, String couleur,
                          String immatriculation, LocalDate dateAcquisition, EtatVehicule etat) {
        this.id = id;
        this.marque = marque;
        this.modele = modele;
        this.motorisation = motorisation;
        this.couleur = couleur;
        this.immatriculation = immatriculation;
        this.dateAcquisition = dateAcquisition;
        this.etat = etat;
    }

    public Long getId() { return id; }
    public String getMarque() { return marque; }
    public String getModele() { return modele; }
    public String getMotorisation() { return motorisation; }
    public String getCouleur() { return couleur; }
    public String getImmatriculation() { return immatriculation; }
    public LocalDate getDateAcquisition() { return dateAcquisition; }
    public EtatVehicule getEtat() { return etat; }
}
