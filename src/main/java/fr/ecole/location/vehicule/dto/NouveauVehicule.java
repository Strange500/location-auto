package fr.ecole.location.vehicule.dto;

import java.time.LocalDate;

import fr.ecole.location.vehicule.model.Vehicule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Corps de {@code POST /api/v1/vehicules}. */
public record NouveauVehicule(
        @NotBlank @Size(max = 80) String marque,
        @NotBlank @Size(max = 80) String modele,
        @NotBlank @Size(max = 80) String motorisation,
        @NotBlank @Size(max = 60) String couleur,
        @NotBlank @Size(max = 24) @Pattern(regexp = "[A-Za-z0-9 -]+", message = "Utilisez des lettres, chiffres, espaces ou tirets.") String immatriculation,
        @NotNull @PastOrPresent LocalDate dateAcquisition) {

    public Vehicule versMetier() {
        return Vehicule.nouveau(marque, modele, motorisation, couleur, immatriculation, dateAcquisition);
    }
}
