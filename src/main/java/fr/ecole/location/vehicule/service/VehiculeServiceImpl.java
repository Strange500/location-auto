package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.vehicule.infrastructure.FilePannes;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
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
    private final FilePannes pannes;
    private final HorairesAgence horaires;

    public VehiculeServiceImpl(VehiculesBdd vehicules, RecuperationsEnAttente recuperations,
                               FilePannes pannes, HorairesAgence horaires) {
        this.vehicules = vehicules;
        this.recuperations = recuperations;
        this.pannes = pannes;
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

    /** Enregistre la panne et son événement dans la même transaction. */
    @Override
    @Transactional
    public Vehicule declarerPanne(Long id) {
        Vehicule vehicule = verrouiller(id);
        if (vehicule.getEtat() == EN_PANNE) {
            throw new ConflitException("Ce véhicule est déjà en panne.");
        }
        vehicule.changerEtat(EN_PANNE);
        Vehicule enregistre = vehicules.enregistrer(vehicule);
        pannes.ajouter(new VehiculeEnPanneEvent(id, horaires.maintenant()));
        return enregistre;
    }

    @Override
    @Transactional
    public Vehicule remettreEnService(Long id) {
        Vehicule vehicule = verrouiller(id);
        if (vehicule.getEtat() != EN_PANNE) {
            throw new ConflitException("Seul un véhicule en panne peut être remis en service.");
        }
        if (pannes.contient(id)) {
            throw new ConflitException("La panne est en cours de traitement.");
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
