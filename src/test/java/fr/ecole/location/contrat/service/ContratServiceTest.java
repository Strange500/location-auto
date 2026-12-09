package fr.ecole.location.contrat.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import fr.ecole.location.client.repository.ClientRepository;
import fr.ecole.location.commun.RegleMetierException;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.repository.ContratRepository;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.repository.VehiculeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.vehicule.model.EtatVehicule.DISPONIBLE;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ContratServiceTest {
    private static final long CONTRAT_ID = 10L;
    private static final long VEHICULE_ID = 20L;
    private static final long CLIENT_ID = 30L;
    private static final Instant MAINTENANT = Instant.parse("2026-12-01T13:00:30Z");

    private final ContratRepository contrats = mock(ContratRepository.class);
    private final ClientRepository clients = mock(ClientRepository.class);
    private final VehiculeRepository vehicules = mock(VehiculeRepository.class);
    private final ContratService service = new ContratService(contrats, clients, vehicules,
            new HorairesAgence(Clock.fixed(MAINTENANT, ZoneOffset.UTC), ZoneOffset.UTC));
    private final Vehicule vehicule = new Vehicule("Renault", "Clio", "Hybride", "Bleu",
            "AB-123-CD", LocalDate.of(2024, 6, 3));

    @ParameterizedTest
    @CsvSource({"13:00,13:00", "13:01,13:00"})
    void refuseUneFinEgaleOuAnterieureAuDebut(String debut, String fin) {
        assertThatThrownBy(() -> service.reserver(reservation(debut, fin)))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("fin doit être postérieure");
        verifyNoInteractions(vehicules, contrats, clients);
    }

    @Test
    void refuseUnDepartAvantLaMinuteCourante() {
        rendreVehiculeAccessible();

        assertThatThrownBy(() -> service.reserver(reservation("12:59", "14:00")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("minute actuelle");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseUnCreneauDontLaFinEstDejaAtteinteDansLaMinuteCourante() {
        rendreVehiculeAccessible();

        assertThatThrownBy(() -> service.reserver(reservation("13:00", "13:00:30")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("minute actuelle");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseUnDepartImmediatSiLeVehiculeEstEncoreEnLocation() {
        rendreVehiculeAccessible();
        vehicule.changerEtat(EN_LOCATION);

        assertThatThrownBy(() -> service.reserver(reservation("13:00", "14:00")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("départ futur");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseUneReservationPourUnClientInconnu() {
        rendreVehiculeAccessible();

        assertThatThrownBy(() -> service.reserver(reservation("13:00", "14:00")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Client introuvable.");
    }

    @Test
    void refuseUneActionSurUnVehiculeInconnu() {
        assertThatThrownBy(() -> service.declarerPanne(VEHICULE_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Véhicule introuvable.");
        verifyNoInteractions(contrats);
    }

    @Test
    void refuseUneActionSurUnContratInconnuAvantLeVerrouillage() {
        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Contrat introuvable.");
        verifyNoInteractions(vehicules);
    }

    @ParameterizedTest
    @ValueSource(longs = {-3600, 3600})
    void refuseLaRemiseAvantLeDebutOuALaFinDuCreneau(long secondesDepuisDebut) {
        Instant debut = MAINTENANT.minusSeconds(secondesDepuisDebut);
        Contrat contrat = chargerContrat(debut, debut.plusSeconds(3600));

        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("créneau ouvert");
        assertThat(contrat.getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contrat.getDepartReel()).isNull();
        assertThat(vehicule.getEtat()).isEqualTo(DISPONIBLE);
    }

    @Test
    void refuseLaRemiseSurUnVehiculeIndisponible() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));
        vehicule.changerEtat(EN_LOCATION);

        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("véhicule disponible");
        assertThat(contrat.getDepartReel()).isNull();
    }

    @Test
    void refuseLeRetourDunContratEnAttente() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));

        assertThatThrownBy(() -> service.enregistrerRetour(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("location active");
        assertThat(contrat.getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseLeRetourSiLeVehiculeNestPlusEnLocation() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));
        contrat.demarrer(MAINTENANT);

        assertThatThrownBy(() -> service.enregistrerRetour(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("location active");
        assertThat(contrat.getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseLaRecuperationSiLeVehiculeNestPasEnPanne() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));
        contrat.demarrer(MAINTENANT);
        contrat.annuler(MotifAnnulation.PANNE, MAINTENANT);

        assertThatThrownBy(() -> service.enregistrerRecuperation(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("n’attend pas de récupération");
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseLaRecuperationPourUnContratAnnuleParUnRetard() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));
        contrat.annuler(MotifAnnulation.RETARD_PRECEDENT, MAINTENANT);
        vehicule.changerEtat(EN_PANNE);

        assertThatThrownBy(() -> service.enregistrerRecuperation(CONTRAT_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("n’attend pas de récupération");
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void ignoreUneEcheanceSurUnVehiculeDisponible() {
        rendreVehiculeAccessible();

        service.actualiserEcheances(VEHICULE_ID);

        verifyNoInteractions(contrats);
    }

    @Test
    void conserveLeContratActifAvantSonEcheance() {
        Contrat contrat = chargerContrat(MAINTENANT, MAINTENANT.plusSeconds(3600));
        contrat.demarrer(MAINTENANT);
        vehicule.changerEtat(EN_LOCATION);
        when(contrats.findByVehiculeIdAndStatutIn(VEHICULE_ID,
                Set.of(EN_COURS, EN_RETARD)))
                .thenReturn(Optional.of(contrat));

        service.actualiserEcheances(VEHICULE_ID);

        assertThat(contrat.getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseUneSecondeDeclarationDePanne() {
        rendreVehiculeAccessible();
        vehicule.changerEtat(EN_PANNE);

        assertThatThrownBy(() -> service.declarerPanne(VEHICULE_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("déjà en panne");
        verifyNoInteractions(contrats);
    }

    @Test
    void refuseLaRemiseEnServiceDunVehiculeDisponible() {
        rendreVehiculeAccessible();

        assertThatThrownBy(() -> service.remettreEnService(VEHICULE_ID))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("Seul un véhicule en panne");
        verifyNoInteractions(contrats);
    }

    private NouvelleReservation reservation(String debut, String fin) {
        return new NouvelleReservation(CLIENT_ID, VEHICULE_ID,
                LocalDateTime.parse("2026-12-01T" + debut), LocalDateTime.parse("2026-12-01T" + fin));
    }

    private void rendreVehiculeAccessible() {
        when(vehicules.verrouiller(VEHICULE_ID)).thenReturn(Optional.of(vehicule));
    }

    private Contrat chargerContrat(Instant debut, Instant fin) {
        rendreVehiculeAccessible();
        Contrat contrat = new Contrat(null, vehicule, debut, fin);
        when(contrats.trouverVehiculeId(CONTRAT_ID)).thenReturn(Optional.of(VEHICULE_ID));
        when(contrats.findById(CONTRAT_ID)).thenReturn(Optional.of(contrat));
        return contrat;
    }
}
