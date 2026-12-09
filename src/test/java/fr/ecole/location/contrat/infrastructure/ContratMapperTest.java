package fr.ecole.location.contrat.infrastructure;

import java.time.Instant;
import java.time.LocalDate;

import fr.ecole.location.client.infrastructure.ClientEntity;
import fr.ecole.location.client.infrastructure.ClientMapper;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.infrastructure.VehiculeEntity;
import fr.ecole.location.vehicule.infrastructure.VehiculeMapper;
import fr.ecole.location.vehicule.model.EtatVehicule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ContratMapperTest {
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");

    private final ContratMapper mapper = new ContratMapper(new ClientMapper(), new VehiculeMapper());
    private final ClientEntity client = new ClientEntity(7L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
    private final VehiculeEntity vehicule = new VehiculeEntity(20L, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
            LocalDate.of(2024, 6, 3), EtatVehicule.EN_PANNE);

    @Test
    void allerRetourConserveStatutMotifEtInstants() {
        ContratEntity entite = new ContratEntity(10L, client, vehicule, DEBUT, DEBUT.plusSeconds(3600),
                DEBUT, DEBUT.plusSeconds(2400), DEBUT.plusSeconds(1800), MotifAnnulation.PANNE, StatutContrat.ANNULE);

        Contrat metier = mapper.versMetier(entite);

        assertThat(metier.getClient().getNomComplet()).isEqualTo("Camille Moreau");
        assertThat(metier.getVehicule().getEtat()).isEqualTo(EtatVehicule.EN_PANNE);
        assertThat(mapper.versEntite(metier, client, vehicule)).usingRecursiveComparison().isEqualTo(entite);
    }

    @Test
    void allerRetourConserveLesChampsVidesDUneReservation() {
        ContratEntity entite = new ContratEntity(11L, client, vehicule, DEBUT, DEBUT.plusSeconds(3600),
                null, null, null, null, StatutContrat.EN_ATTENTE);

        Contrat metier = mapper.versMetier(entite);

        assertThat(metier.getDepartReel()).isNull();
        assertThat(metier.getMotifAnnulation()).isNull();
        assertThat(mapper.versEntite(metier, client, vehicule)).usingRecursiveComparison().isEqualTo(entite);
    }
}
