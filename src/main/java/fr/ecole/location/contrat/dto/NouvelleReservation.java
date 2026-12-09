package fr.ecole.location.contrat.dto;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;

/**
 * Corps de {@code POST /api/v1/contrats}. Les dates portent leur décalage horaire
 * (ex. {@code 2026-12-01T14:00:00+01:00}) : aucune ambiguïté au changement d'heure.
 */
public record NouvelleReservation(
        @NotNull Long clientId,
        @NotNull Long vehiculeId,
        @NotNull OffsetDateTime debut,
        @NotNull OffsetDateTime fin) {
}
