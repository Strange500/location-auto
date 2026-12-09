package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Décorateur : ajoute la règle d'unicité de l'immatriculation autour de {@link VehiculeServiceImpl}.
 * Les autres opérations sont déléguées telles quelles.
 */
@Service
@Primary
public class VehiculeServiceValidant implements VehiculeService {
    private final VehiculeService delegue;
    private final VehiculesBdd vehicules;

    public VehiculeServiceValidant(@Qualifier(VehiculeServiceImpl.NOM) VehiculeService delegue, VehiculesBdd vehicules) {
        this.delegue = delegue;
        this.vehicules = vehicules;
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
        // Le constructeur de Vehicule a déjà normalisé l'immatriculation.
        if (vehicules.existeImmatriculation(nouveau.getImmatriculation())) {
            throw new ConflitException("Cette immatriculation existe déjà dans le parc.");
        }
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
