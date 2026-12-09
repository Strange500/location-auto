package fr.ecole.location.contrat.scheduling;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.service.ContratService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sélectionne sans verrou les véhicules dont une échéance est dépassée, puis délègue :
 * le service revérifie chaque situation sous verrou avant toute transition.
 */
@Component
@ConditionalOnProperty(name = "location.planification", matchIfMissing = true, havingValue = "true")
class VerificationEcheances {
    private final ContratsBdd contratsBdd;
    private final HorairesAgence horaires;
    private final ContratService contrats;

    VerificationEcheances(ContratsBdd contratsBdd, HorairesAgence horaires, ContratService contrats) {
        this.contratsBdd = contratsBdd;
        this.horaires = horaires;
        this.contrats = contrats;
    }

    @Scheduled(fixedDelayString = "${location.echeances.intervalle}")
    void verifier() {
        for (Long vehiculeId : contratsBdd.trouverVehiculesAvecEcheance(horaires.maintenant())) {
            contrats.actualiserEcheances(vehiculeId);
        }
    }
}
