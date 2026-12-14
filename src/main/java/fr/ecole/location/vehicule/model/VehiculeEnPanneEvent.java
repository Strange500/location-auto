package fr.ecole.location.vehicule.model;

import java.time.Instant;

/**
 * Publié par le service des véhicules quand une panne est déclarée.
 * Le consommateur des contrats lit cet événement depuis PostgreSQL :
 * le véhicule n'a pas besoin de connaître les contrats.
 *
 * @param vehiculeId véhicule tombé en panne
 * @param survenueLe instant de la déclaration, utilisé comme heure d'annulation
 */
public record VehiculeEnPanneEvent(Long vehiculeId, Instant survenueLe) {
}
