package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.commun.validation.EtapeValidation;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.service.validation.ImmatriculationUniqueEtape;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Décorateur : ajoute la règle d'unicité de l'immatriculation autour de {@link VehiculeServiceImpl}.
 * La règle est une étape de chaîne de responsabilité ({@link EtapeValidation}) : une nouvelle règle
 * de création s'ajoute par {@code puis(...)} sans modifier ce décorateur.
 * Les autres opérations sont déléguées telles quelles.
 */
@Service
@Primary
public class VehiculeServiceValidant implements VehiculeService {
    private final VehiculeService delegue;
    private final EtapeValidation<Vehicule> reglesDeCreation;

    public VehiculeServiceValidant(@Qualifier(VehiculeServiceImpl.NOM) VehiculeService delegue, VehiculesBdd vehicules) {
        this.delegue = delegue;
        this.reglesDeCreation = new ImmatriculationUniqueEtape(vehicules);
    }

    @Override
    public List<Vehicule> lister() {
        return delegue.lister();
    }

    @Override
    public Vehicule trouver(Long id) {
        return delegue.trouver(id);
    }

    @Override
    @Transactional
    public Vehicule creer(Vehicule nouveau) {
        reglesDeCreation.valider(nouveau);
        return delegue.creer(nouveau);
    }

    @Override
    public Vehicule declarerPanne(Long id) {
        return delegue.declarerPanne(id);
    }

    @Override
    public Vehicule remettreEnService(Long id) {
        return delegue.remettreEnService(id);
    }
}
