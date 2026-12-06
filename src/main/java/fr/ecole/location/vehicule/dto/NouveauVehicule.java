package fr.ecole.location.vehicule.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

public record NouveauVehicule(
        @NotBlank @Size(max = 80) String marque,
        @NotBlank @Size(max = 80) String modele,
        @NotBlank @Size(max = 80) String motorisation,
        @NotBlank @Size(max = 60) String couleur,
        @NotBlank @Size(max = 24) @Pattern(regexp = "[A-Za-z0-9 -]+", message = "Utilisez des lettres, chiffres, espaces ou tirets.") String immatriculation,
        @NotNull @PastOrPresent @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateAcquisition) {
}
