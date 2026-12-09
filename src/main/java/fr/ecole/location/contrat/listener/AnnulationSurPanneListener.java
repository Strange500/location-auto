package fr.ecole.location.contrat.listener;

import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Observer de {@link VehiculeEnPanneEvent} : annule les réservations en attente (règle du sujet)
 * et interrompt la location en cours (décision de l'équipe).
 * <p>
 * Écouteur synchrone : il s'exécute dans la transaction de la déclaration de panne.
 * {@code MANDATORY} rend cette exigence explicite : si un jour l'événement est publié
 * hors transaction, l'appel échoue au lieu d'annuler les contrats à moitié.
 */
@Component
public class AnnulationSurPanneListener {
    private final ContratsBdd contrats;

    public AnnulationSurPanneListener(ContratsBdd contrats) {
        this.contrats = contrats;
    }

    @EventListener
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
