package fr.ecole.location.vehicule.service.validation;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;

/** Règle du sujet : un véhicule est unique par son numéro d'immatriculation. */
public class ImmatriculationUniqueEtape extends EtapeValidation<Vehicule> {
    private final VehiculesBdd vehicules;

    public ImmatriculationUniqueEtape(VehiculesBdd vehicules) {
        this.vehicules = vehicules;
    }

    @Override
    protected void verifier(Vehicule nouveau) {
        // Le constructeur de Vehicule a déjà normalisé l'immatriculation.
        if (vehicules.existeImmatriculation(nouveau.getImmatriculation())) {
            throw new ConflitException("Cette immatriculation existe déjà dans le parc.");
        }
    }
}
