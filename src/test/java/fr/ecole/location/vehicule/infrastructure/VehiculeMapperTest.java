package fr.ecole.location.vehicule.infrastructure;

import java.time.LocalDate;

import fr.ecole.location.vehicule.model.EtatVehicule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VehiculeMapperTest {
    private final VehiculeMapper mapper = new VehiculeMapper();

    @Test
    void allerRetourConserveTousLesChamps() {
        VehiculeEntity entite = new VehiculeEntity(20L, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
                LocalDate.of(2024, 6, 3), EtatVehicule.EN_PANNE);

        assertThat(mapper.versEntite(mapper.versMetier(entite))).usingRecursiveComparison().isEqualTo(entite);
    }
}
