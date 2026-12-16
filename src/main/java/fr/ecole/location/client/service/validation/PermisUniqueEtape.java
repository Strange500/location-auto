package fr.ecole.location.client.service.validation;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;

/** Règle du sujet : deux clients distincts ne peuvent pas avoir le même numéro de permis. */
public class PermisUniqueEtape extends EtapeValidation<Client> {
    private final ClientsBdd clients;

    public PermisUniqueEtape(ClientsBdd clients) {
        this.clients = clients;
    }

    @Override
    protected void verifier(Client nouveau) {
        if (clients.existePermis(nouveau.getNumeroPermis())) {
            throw new ConflitException("Ce numéro de permis est déjà utilisé par un autre client.");
        }
    }
}
