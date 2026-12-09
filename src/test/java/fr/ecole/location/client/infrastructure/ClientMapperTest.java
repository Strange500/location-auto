package fr.ecole.location.client.infrastructure;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClientMapperTest {
    private final ClientMapper mapper = new ClientMapper();

    @Test
    void allerRetourConserveTousLesChamps() {
        ClientEntity entite = new ClientEntity(7L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");

        assertThat(mapper.versEntite(mapper.versMetier(entite))).usingRecursiveComparison().isEqualTo(entite);
    }
}
