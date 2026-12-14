package fr.ecole.location.commun.web;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corps de toutes les réponses d'erreur de l'API (schéma {@code Erreur} de la spécification OpenAPI générée).
 *
 * @param statut  code HTTP
 * @param message message lisible par l'agent
 * @param champs  erreurs par champ, présent seulement pour une saisie invalide
 */
@Schema(requiredProperties = {"statut", "message"})
public record Erreur(
        int statut,
        String message,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> champs) {
}
