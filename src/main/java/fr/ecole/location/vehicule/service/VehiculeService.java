package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.vehicule.model.Vehicule;

/**
 * Opérations métier sur le parc. Deux implémentations :
 * {@link VehiculeServiceImpl} et {@link VehiculeServiceValidant}, le décorateur
 * qui vérifie l'unicité de l'immatriculation avant de déléguer.
 */
public interface VehiculeService {
    List<Vehicule> lister();

    Vehicule trouver(Long id);

    Vehicule creer(Vehicule nouveau);

    Vehicule declarerPanne(Long id);

    Vehicule remettreEnService(Long id);
}
