package fr.ecole.location.vehicule.model;

import java.time.Instant;

/**
 * Publié par le service des véhicules quand une panne est déclarée.
 * Le fonctionnel contrat l'écoute pour annuler les contrats concernés (pattern Observer) :
 * le véhicule n'a pas besoin de connaître les contrats.
 *
 * @param vehiculeId véhicule tombé en panne
 * @param survenueLe instant de la déclaration, utilisé comme heure d'annulation
 */
public record VehiculeEnPanneEvent(Long vehiculeId, Instant survenueLe) {
}
