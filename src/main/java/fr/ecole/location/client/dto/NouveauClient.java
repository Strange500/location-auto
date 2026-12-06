package fr.ecole.location.client.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

public record NouveauClient(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotNull @Past @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateNaissance,
        @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9 -]+", message = "Utilisez des lettres, chiffres, espaces ou tirets.") String numeroPermis,
        @NotBlank @Size(max = 250) String adresse) {
}
