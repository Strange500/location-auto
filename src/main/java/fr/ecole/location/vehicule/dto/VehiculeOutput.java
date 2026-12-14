package fr.ecole.location.vehicule.dto;

import java.time.LocalDate;

import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import io.swagger.v3.oas.annotations.media.Schema;

/** Véhicule renvoyé par l'API. */
@Schema(requiredProperties = {"id", "marque", "modele", "motorisation", "couleur", "immatriculation", "dateAcquisition", "etat"})
public record VehiculeOutput(
        Long id,
        String marque,
        String modele,
        String motorisation,
        String couleur,
        String immatriculation,
        LocalDate dateAcquisition,
        EtatVehicule etat) {

    public static VehiculeOutput depuis(Vehicule vehicule) {
        return new VehiculeOutput(vehicule.getId(), vehicule.getMarque(), vehicule.getModele(),
                vehicule.getMotorisation(), vehicule.getCouleur(), vehicule.getImmatriculation(),
                vehicule.getDateAcquisition(), vehicule.getEtat());
    }
}
