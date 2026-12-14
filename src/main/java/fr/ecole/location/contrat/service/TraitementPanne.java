package fr.ecole.location.contrat.service;

import fr.ecole.location.vehicule.infrastructure.FilePannes;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TraitementPanne {
    private final VehiculesBdd vehicules;
    private final FilePannes pannes;
    private final AnnulationContratsSurPanne annulations;

    public TraitementPanne(VehiculesBdd vehicules, FilePannes pannes, AnnulationContratsSurPanne annulations) {
        this.vehicules = vehicules;
        this.pannes = pannes;
        this.annulations = annulations;
    }

    @Transactional
    public void traiter(long vehiculeId) {
        vehicules.verrouiller(vehiculeId);
        pannes.retirer(vehiculeId).ifPresent(annulations::annulerLesContrats);
    }
}
