package fr.ecole.location.client.service.validation;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.validation.EtapeValidation;

/** Règle du sujet : un client est unique par son nom, son prénom et sa date de naissance. */
public class IdentiteUniqueEtape extends EtapeValidation<Client> {
    private final ClientsBdd clients;

    public IdentiteUniqueEtape(ClientsBdd clients) {
        this.clients = clients;
    }

    @Override
    protected void verifier(Client nouveau) {
        if (clients.existeIdentite(nouveau.getNom(), nouveau.getPrenom(), nouveau.getDateNaissance())) {
            throw new ConflitException("Un client avec ce nom, ce prénom et cette date de naissance existe déjà.");
        }
    }
}
