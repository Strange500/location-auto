package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static fr.ecole.location.vehicule.model.EtatVehicule.DISPONIBLE;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;

/** Implémentation de base, sans validation d'unicité. Injectée uniquement dans le décorateur. */
@Service(VehiculeServiceImpl.NOM)
public class VehiculeServiceImpl implements VehiculeService {
    public static final String NOM = "vehiculeServiceImpl";

    private final VehiculesBdd vehicules;
    private final RecuperationsEnAttente recuperations;
    private final ApplicationEventPublisher evenements;
    private final HorairesAgence horaires;

    public VehiculeServiceImpl(VehiculesBdd vehicules, RecuperationsEnAttente recuperations,
                               ApplicationEventPublisher evenements, HorairesAgence horaires) {
        this.vehicules = vehicules;
        this.recuperations = recuperations;
        this.evenements = evenements;
        this.horaires = horaires;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehicule> lister() {
        return vehicules.lister();
    }

    @Override
    @Transactional(readOnly = true)
    public Vehicule trouver(Long id) {
        return vehicules.trouver(id).orElseThrow(() -> new IntrouvableException("Véhicule introuvable."));
    }

    @Override
    @Transactional
    public Vehicule creer(Vehicule nouveau) {
        return vehicules.enregistrer(nouveau);
    }

    /**
     * Passe le véhicule en panne sous verrou, puis publie l'événement.
     * L'écouteur des contrats est synchrone : il s'exécute dans cette transaction,
     * donc la panne et les annulations sont atomiques.
     */
    @Override
    @Transactional
    public Vehicule declarerPanne(Long id) {
        Vehicule vehicule = verrouiller(id);
        if (vehicule.getEtat() == EN_PANNE) {
            throw new ConflitException("Ce véhicule est déjà en panne.");
        }
        vehicule.changerEtat(EN_PANNE);
        Vehicule enregistre = vehicules.enregistrer(vehicule);
        evenements.publishEvent(new VehiculeEnPanneEvent(id, horaires.maintenant()));
        return enregistre;
    }

    @Override
    @Transactional
    public Vehicule remettreEnService(Long id) {
        Vehicule vehicule = verrouiller(id);
        if (vehicule.getEtat() != EN_PANNE) {
            throw new ConflitException("Seul un véhicule en panne peut être remis en service.");
        }
        if (recuperations.existePour(id)) {
            throw new ConflitException("Enregistrez d’abord la récupération du véhicule depuis le contrat interrompu.");
        }
        vehicule.changerEtat(DISPONIBLE);
        return vehicules.enregistrer(vehicule);
    }

    private Vehicule verrouiller(Long id) {
        return vehicules.verrouiller(id).orElseThrow(() -> new IntrouvableException("Véhicule introuvable."));
    }
}
