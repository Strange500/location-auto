package fr.ecole.location.contrat.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import fr.ecole.location.commun.RegleMetierException;
import org.springframework.stereotype.Component;

import static java.time.temporal.ChronoUnit.MICROS;

@Component
public class HorairesAgence {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm", Locale.FRANCE);

    private final Clock horloge;
    private final ZoneId zone;

    public HorairesAgence(Clock horloge, ZoneId zone) {
        this.horloge = horloge;
        this.zone = zone;
    }

    public Instant maintenant() {
        return horloge.instant().truncatedTo(MICROS);
    }

    public String afficher(Instant instant) {
        return FORMAT.withZone(zone).format(instant);
    }

    public String getFuseau() {
        return zone.getId();
    }

    Instant convertir(LocalDateTime date) {
        List<ZoneOffset> offsets = zone.getRules().getValidOffsets(date);
        if (offsets.size() != 1) {
            throw new RegleMetierException("Cet horaire est ambigu ou inexistant lors du changement d’heure. Choisissez une autre heure.");
        }
        return date.toInstant(offsets.getFirst());
    }
}
