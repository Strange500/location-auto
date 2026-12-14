package fr.ecole.location.contrat.service;

import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * À réception de {@link VehiculeEnPanneEvent}, annule les réservations en attente (règle du sujet)
 * et interrompt la location en cours (décision de l'équipe).
 */
@Component
public class AnnulationContratsSurPanne {
    private final ContratsBdd contrats;

    public AnnulationContratsSurPanne(ContratsBdd contrats) {
        this.contrats = contrats;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void annulerLesContrats(VehiculeEnPanneEvent panne) {
        contrats.trouverActif(panne.vehiculeId()).ifPresent(actif -> annuler(actif, panne));
        for (Contrat reservation : contrats.trouverEnAttente(panne.vehiculeId())) {
            annuler(reservation, panne);
        }
    }

    private void annuler(Contrat contrat, VehiculeEnPanneEvent panne) {
        contrat.annuler(MotifAnnulation.PANNE, panne.survenueLe());
        contrats.enregistrer(contrat);
    }
}
