package fr.ecole.location.client.dto;

import java.time.LocalDate;

import fr.ecole.location.client.model.Client;
import io.swagger.v3.oas.annotations.media.Schema;

/** Client renvoyé par l'API. */
@Schema(requiredProperties = {"id", "nom", "prenom", "dateNaissance", "numeroPermis", "adresse"})
public record ClientOutput(
        Long id,
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String numeroPermis,
        String adresse) {

    public static ClientOutput depuis(Client client) {
        return new ClientOutput(client.getId(), client.getNom(), client.getPrenom(), client.getDateNaissance(),
                client.getNumeroPermis(), client.getAdresse());
    }
}
