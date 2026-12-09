package fr.ecole.location.client.infrastructure;

import fr.ecole.location.client.model.Client;
import org.springframework.stereotype.Component;

/** Conversion entre le modèle métier {@link Client} et l'entité {@link ClientEntity}. */
@Component
public class ClientMapper {
    public Client versMetier(ClientEntity entite) {
        return new Client(entite.getId(), entite.getNom(), entite.getPrenom(), entite.getDateNaissance(),
                entite.getNumeroPermis(), entite.getAdresse());
    }

    public ClientEntity versEntite(Client client) {
        return new ClientEntity(client.getId(), client.getNom(), client.getPrenom(), client.getDateNaissance(),
                client.getNumeroPermis(), client.getAdresse());
    }
}
