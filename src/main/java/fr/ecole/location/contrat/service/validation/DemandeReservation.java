package fr.ecole.location.contrat.service.validation;

import java.time.Instant;

import fr.ecole.location.vehicule.model.Vehicule;

/**
 * Objet validé par la chaîne des règles de réservation.
 *
 * @param vehicule   véhicule lu sous verrou
 * @param debut      début demandé
 * @param fin        fin demandée (borne exclue)
 * @param maintenant instant de la demande
 */
public record DemandeReservation(Vehicule vehicule, Instant debut, Instant fin, Instant maintenant) {
}
