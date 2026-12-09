package fr.ecole.location.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS,
        properties = {"location.planification=false", "spring.datasource.password=test"})
@ActiveProfiles("demo")
@Import(DonneesDemoIntegrationTest.Dependances.class)
class DonneesDemoIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DonneesDemo donnees;

    @Test
    void chargeLaDemoAuDemarrageEtPreserveLesModificationsAuRechargement() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM client", Long.class)).isEqualTo(3L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vehicule", Long.class)).isEqualTo(4L);
        var contratsAvant = jdbc.queryForList("""
                SELECT id, debut_prevu, fin_prevue, statut FROM contrat ORDER BY id
                """);
        assertThat(contratsAvant).hasSize(6);
        assertThat(jdbc.update("UPDATE client SET adresse = ? WHERE numero_permis = ?",
                "2 rue Fictive, Lyon", "DEMO-PERMIS-01")).isEqualTo(1);

        donnees.run(new DefaultApplicationArguments());

        assertThat(jdbc.queryForObject("SELECT adresse FROM client WHERE numero_permis = ?",
                String.class, "DEMO-PERMIS-01")).isEqualTo("2 rue Fictive, Lyon");
        assertThat(jdbc.queryForList("""
                SELECT id, debut_prevu, fin_prevue, statut FROM contrat ORDER BY id
                """)).isEqualTo(contratsAvant);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM client", Long.class)).isEqualTo(3L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vehicule", Long.class)).isEqualTo(4L);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dependances {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }
    }
}
