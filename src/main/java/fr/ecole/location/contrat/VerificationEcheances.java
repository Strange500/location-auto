package fr.ecole.location.contrat;

import fr.ecole.location.vehicule.EtatVehicule;
import fr.ecole.location.vehicule.VehiculeRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "location.planification", matchIfMissing = true, havingValue = "true")
class VerificationEcheances {
    private final VehiculeRepository vehicules;
    private final ContratService contrats;

    VerificationEcheances(VehiculeRepository vehicules, ContratService contrats) {
        this.vehicules = vehicules;
        this.contrats = contrats;
    }

    @Scheduled(fixedDelayString = "${location.echeances.intervalle}")
    void verifier() {
        for (Long vehiculeId : vehicules.trouverIdsParEtat(EtatVehicule.EN_LOCATION)) {
            contrats.actualiserEcheances(vehiculeId);
        }
    }
}
