package fr.ecole.location.contrat.service.validation;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;

import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;

/** Règle du sujet : les véhicules réputés « en panne » ne peuvent pas être loués. */
public class VehiculeHorsPanneEtape extends EtapeValidation<DemandeReservation> {
    @Override
    protected void verifier(DemandeReservation demande) {
        if (demande.vehicule().getEtat() == EN_PANNE) {
            throw new ConflitException("Ce véhicule est en panne.");
        }
    }
}
