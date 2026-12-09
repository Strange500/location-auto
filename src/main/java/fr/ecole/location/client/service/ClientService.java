package fr.ecole.location.client.service;

import java.util.List;

import fr.ecole.location.client.model.Client;

/**
 * Opérations métier sur les clients. Deux implémentations :
 * {@link ClientServiceImpl} (enregistrement) et {@link ClientServiceValidant},
 * le décorateur qui vérifie l'unicité avant de déléguer.
 */
public interface ClientService {
    List<Client> lister();

    Client trouver(Long id);

    Client creer(Client nouveau);
}
