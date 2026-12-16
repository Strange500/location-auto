package fr.ecole.location.contrat.service.validation;

import fr.ecole.location.commun.exception.ValidationMetierException;
import fr.ecole.location.commun.validation.EtapeValidation;

import static java.time.temporal.ChronoUnit.MINUTES;

/** Le créneau commence au plus tôt à la minute actuelle et n'est pas déjà terminé. */
public class CreneauNonPasseEtape extends EtapeValidation<DemandeReservation> {
    @Override
    protected void verifier(DemandeReservation demande) {
        if (demande.debut().isBefore(demande.maintenant().truncatedTo(MINUTES))
                || !demande.fin().isAfter(demande.maintenant())) {
            throw new ValidationMetierException("Choisissez un créneau qui commence à partir de la minute actuelle.");
        }
    }
}
