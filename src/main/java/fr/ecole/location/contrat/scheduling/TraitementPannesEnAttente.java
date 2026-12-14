package fr.ecole.location.contrat.scheduling;

import fr.ecole.location.contrat.service.TraitementPanne;
import fr.ecole.location.vehicule.infrastructure.FilePannes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "location.planification", matchIfMissing = true, havingValue = "true")
class TraitementPannesEnAttente {
    private static final Logger LOG = LoggerFactory.getLogger(TraitementPannesEnAttente.class);
    private final FilePannes pannes;
    private final TraitementPanne traitement;

    TraitementPannesEnAttente(FilePannes pannes, TraitementPanne traitement) {
        this.pannes = pannes;
        this.traitement = traitement;
    }

    @Scheduled(fixedDelayString = "${location.pannes.intervalle:1s}")
    void traiter() {
        for (long vehiculeId : pannes.vehiculesEnAttente()) {
            try {
                traitement.traiter(vehiculeId);
            } catch (RuntimeException e) {
                LOG.error("Panne du véhicule {} à reprendre au prochain passage", vehiculeId, e);
            }
        }
    }
}
