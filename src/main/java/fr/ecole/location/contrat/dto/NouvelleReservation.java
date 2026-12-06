package fr.ecole.location.contrat.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

public record NouvelleReservation(
        @NotNull Long clientId,
        @NotNull Long vehiculeId,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
}
