package fr.ecole.location.contrat.listener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.junit.jupiter.api.Test;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnnulationSurPanneListenerTest {
    private static final long VEHICULE_ID = 20L;
    private static final Instant PANNE = Instant.parse("2026-12-01T13:30:00Z");
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");

    private final ContratsBdd contrats = mock(ContratsBdd.class);
    private final AnnulationSurPanneListener listener = new AnnulationSurPanneListener(contrats);

    private final Client client = new Client(1L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
    private final Vehicule vehicule = new Vehicule(VEHICULE_ID, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
            LocalDate.of(2024, 6, 3), EtatVehicule.EN_PANNE);

    @Test
    void annuleToutesLesReservationsEnAttente() {
        Contrat prochaine = contrat(11L, EN_ATTENTE, 3600);
        Contrat future = contrat(12L, EN_ATTENTE, 7200);
        when(contrats.trouverEnAttente(VEHICULE_ID)).thenReturn(List.of(prochaine, future));

        listener.annulerLesContrats(new VehiculeEnPanneEvent(VEHICULE_ID, PANNE));

        for (Contrat reservation : List.of(prochaine, future)) {
            assertThat(reservation.getStatut()).isEqualTo(ANNULE);
            assertThat(reservation.getMotifAnnulation()).isEqualTo(MotifAnnulation.PANNE);
            assertThat(reservation.getAnnuleLe()).isEqualTo(PANNE);
            verify(contrats).enregistrer(reservation);
        }
    }

    @Test
    void interromptLaLocationActiveSansRetourReel() {
        Contrat actif = contrat(10L, EN_COURS, 0);
        when(contrats.trouverActif(VEHICULE_ID)).thenReturn(Optional.of(actif));

        listener.annulerLesContrats(new VehiculeEnPanneEvent(VEHICULE_ID, PANNE));

        assertThat(actif.getStatut()).isEqualTo(ANNULE);
        assertThat(actif.getMotifAnnulation()).isEqualTo(MotifAnnulation.PANNE);
        assertThat(actif.getAnnuleLe()).isEqualTo(PANNE);
        assertThat(actif.getRetourReel()).isNull();
        assertThat(actif.attendRecuperation()).isTrue();
        verify(contrats).enregistrer(actif);
    }

    private Contrat contrat(Long id, StatutContrat statut, long decalageSecondes) {
        Instant debut = DEBUT.plusSeconds(decalageSecondes);
        Instant depart = statut == EN_ATTENTE ? null : debut;
        return Contrat.reconstituer(id, client, vehicule, debut, debut.plusSeconds(3600), depart, null, null, null, statut);
    }
}
