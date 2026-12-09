package fr.ecole.location.contrat.service;

import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.vehicule.service.RecuperationsEnAttente;
import org.springframework.stereotype.Component;

/**
 * Le fonctionnel contrat fournit au fonctionnel véhicule l'information dont il a besoin.
 * La dépendance va de {@code contrat} vers {@code vehicule}, jamais l'inverse.
 */
@Component
public class RecuperationsEnAttenteContrats implements RecuperationsEnAttente {
    private final ContratsBdd contrats;

    public RecuperationsEnAttenteContrats(ContratsBdd contrats) {
        this.contrats = contrats;
    }

    @Override
    public boolean existePour(Long vehiculeId) {
        return contrats.existeRecuperationEnAttente(vehiculeId);
    }
}
