package fr.ecole.location.contrat.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import fr.ecole.location.commun.RegleMetierException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HorairesAgenceTest {
    private final HorairesAgence horaires = new HorairesAgence(
            Clock.fixed(Instant.parse("2026-07-14T12:05:00.123456789Z"), ZoneOffset.UTC),
            ZoneId.of("Europe/Paris"));

    @Test
    void conserveLaPrecisionPostgresqlEtAfficheDansLeFuseauAgence() {
        assertThat(horaires.maintenant()).isEqualTo(Instant.parse("2026-07-14T12:05:00.123456Z"));
        assertThat(horaires.afficher(horaires.maintenant())).isEqualTo("14/07/2026 à 14:05");
        assertThat(horaires.getFuseau()).isEqualTo("Europe/Paris");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-03-29T02:30", "2026-10-25T02:30"})
    void refuseLesHorairesInexistantsOuAmbigus(String saisie) {
        assertThatThrownBy(() -> horaires.convertir(LocalDateTime.parse(saisie)))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("changement d’heure");
    }

    @Test
    void convertitLesSaisiesEnHiverEtEnEte() {
        assertThat(horaires.convertir(LocalDateTime.parse("2026-01-14T14:05")))
                .isEqualTo(Instant.parse("2026-01-14T13:05:00Z"));
        assertThat(horaires.convertir(LocalDateTime.parse("2026-07-14T14:05")))
                .isEqualTo(Instant.parse("2026-07-14T12:05:00Z"));
    }
}
