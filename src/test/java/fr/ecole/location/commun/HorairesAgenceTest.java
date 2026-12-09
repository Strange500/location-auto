package fr.ecole.location.commun;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HorairesAgenceTest {
    private final HorairesAgence horaires = new HorairesAgence(
            Clock.fixed(Instant.parse("2026-07-14T12:05:00.123456789Z"), ZoneOffset.UTC),
            ZoneId.of("Europe/Paris"));

    @Test
    void conserveLaPrecisionPostgresqlEtLeFuseauAgence() {
        assertThat(horaires.maintenant()).isEqualTo(Instant.parse("2026-07-14T12:05:00.123456Z"));
        assertThat(horaires.getFuseau()).isEqualTo("Europe/Paris");
    }

    @Test
    void exprimeLesInstantsDansLeFuseauAgenceEnHiverEtEnEte() {
        assertThat(horaires.versAgence(Instant.parse("2026-01-14T13:05:00Z")))
                .isEqualTo(OffsetDateTime.parse("2026-01-14T14:05:00+01:00"));
        assertThat(horaires.versAgence(Instant.parse("2026-07-14T12:05:00Z")))
                .isEqualTo(OffsetDateTime.parse("2026-07-14T14:05:00+02:00"));
    }

    @Test
    void laisseVideUnInstantAbsent() {
        assertThat(horaires.versAgence(null)).isNull();
    }
}
