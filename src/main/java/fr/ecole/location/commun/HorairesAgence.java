package fr.ecole.location.commun;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import org.springframework.stereotype.Component;

import static java.time.temporal.ChronoUnit.MICROS;

/**
 * Horloge et fuseau de l'agence. Les instants sont stockés en base ;
 * l'API les exprime dans le fuseau de l'agence.
 */
@Component
public class HorairesAgence {
    private final Clock horloge;
    private final ZoneId zone;

    public HorairesAgence(Clock horloge, ZoneId zone) {
        this.horloge = horloge;
        this.zone = zone;
    }

    /** Instant courant, tronqué à la microseconde comme les colonnes timestamptz de PostgreSQL. */
    public Instant maintenant() {
        return horloge.instant().truncatedTo(MICROS);
    }

    /** Exprime un instant dans le fuseau de l'agence (null reste null). */
    public OffsetDateTime versAgence(Instant instant) {
        return instant == null ? null : instant.atZone(zone).toOffsetDateTime();
    }

    public String getFuseau() {
        return zone.getId();
    }
}
