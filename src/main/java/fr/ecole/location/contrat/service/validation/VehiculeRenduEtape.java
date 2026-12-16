package fr.ecole.location.contrat.service.validation;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;

import static fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION;

/** Un véhicule encore chez un client ne peut pas partir immédiatement pour une nouvelle location. */
public class VehiculeRenduEtape extends EtapeValidation<DemandeReservation> {
    @Override
    protected void verifier(DemandeReservation demande) {
        if (demande.vehicule().getEtat() == EN_LOCATION && demande.debut().isBefore(demande.maintenant())) {
            throw new ConflitException("Le véhicule est encore en location. Choisissez un départ futur.");
        }
    }
}
