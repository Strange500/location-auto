package fr.ecole.location.client.dto;

import java.time.LocalDate;

import fr.ecole.location.client.model.Client;

/** Client renvoyé par l'API. */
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
