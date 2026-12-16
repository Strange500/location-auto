package fr.ecole.location.contrat.service.validation;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;

/** Règle du sujet : un véhicule ne peut être loué que par un seul client sur une période donnée. */
public class SansChevauchementEtape extends EtapeValidation<DemandeReservation> {
    private final ContratsBdd contrats;

    public SansChevauchementEtape(ContratsBdd contrats) {
        this.contrats = contrats;
    }

    @Override
    protected void verifier(DemandeReservation demande) {
        if (contrats.existeChevauchement(demande.vehicule().getId(), demande.debut(), demande.fin())) {
            throw new ConflitException("Ce créneau chevauche déjà un contrat de ce véhicule.");
        }
    }
}
