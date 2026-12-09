package fr.ecole.location.contrat.scheduling;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.service.ContratService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class VerificationEcheancesTest {
    private static final Instant MAINTENANT = Instant.parse("2026-12-01T14:00:00Z");

    private final ContratsBdd contratsBdd = mock(ContratsBdd.class);
    private final ContratService contrats = mock(ContratService.class);
    private final VerificationEcheances verification = new VerificationEcheances(contratsBdd,
            new HorairesAgence(Clock.fixed(MAINTENANT, ZoneOffset.UTC), ZoneOffset.UTC), contrats);

    @Test
    void delegueChaqueEcheanceAuService() {
        when(contratsBdd.trouverVehiculesAvecEcheance(MAINTENANT)).thenReturn(List.of(1L, 2L));

        verification.verifier();

        verify(contrats).actualiserEcheances(1L);
        verify(contrats).actualiserEcheances(2L);
        verifyNoMoreInteractions(contrats);
    }

    @Test
    void ignoreUneListeSansEcheance() {
        when(contratsBdd.trouverVehiculesAvecEcheance(MAINTENANT)).thenReturn(List.of());

        verification.verifier();

        verifyNoInteractions(contrats);
    }
}
