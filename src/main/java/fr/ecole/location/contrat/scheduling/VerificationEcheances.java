package fr.ecole.location.contrat.scheduling;

import fr.ecole.location.contrat.repository.ContratRepository;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.contrat.service.HorairesAgence;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "location.planification", matchIfMissing = true, havingValue = "true")
class VerificationEcheances {
    private final ContratRepository reservations;
    private final HorairesAgence horaires;
    private final ContratService contrats;

    VerificationEcheances(ContratRepository reservations, HorairesAgence horaires, ContratService contrats) {
        this.reservations = reservations;
        this.horaires = horaires;
        this.contrats = contrats;
    }

    @Scheduled(fixedDelayString = "${location.echeances.intervalle}")
    void verifier() {
        for (Long vehiculeId : reservations.trouverVehiculesAvecEcheance(horaires.maintenant())) {
            contrats.actualiserEcheances(vehiculeId);
        }
    }
}
