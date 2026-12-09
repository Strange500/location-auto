package fr.ecole.location.contrat.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.commun.exception.ValidationMetierException;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.contrat.model.StatutContrat.TERMINE;
import static fr.ecole.location.vehicule.model.EtatVehicule.DISPONIBLE;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Règles du sujet sur les contrats, avec les services d'accès BDD mockés. */
class ContratServiceTest {
    private static final long CONTRAT_ID = 10L;
    private static final long SUIVANT_ID = 11L;
    private static final long VEHICULE_ID = 20L;
    private static final long CLIENT_ID = 30L;
    private static final Instant MAINTENANT = Instant.parse("2026-12-01T13:00:30Z");

    private final ContratsBdd contrats = mock(ContratsBdd.class);
    private final ClientsBdd clients = mock(ClientsBdd.class);
    private final VehiculesBdd vehicules = mock(VehiculesBdd.class);
    private final ContratService service = new ContratService(contrats, clients, vehicules,
            new HorairesAgence(Clock.fixed(MAINTENANT, ZoneOffset.UTC), ZoneOffset.UTC));

    private final Client client = new Client(CLIENT_ID, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
    private final Vehicule vehicule = new Vehicule(VEHICULE_ID, "Renault", "Clio", "Hybride", "Bleu",
            "AB-123-CD", LocalDate.of(2024, 6, 3), DISPONIBLE);

    // ---- Réservation ----

    @ParameterizedTest
    @CsvSource({"13:00,13:00", "13:01,13:00"})
    void refuseUneFinEgaleOuAnterieureAuDebut(String debut, String fin) {
        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a(debut), a(fin)))
                .isInstanceOf(ValidationMetierException.class)
                .hasMessageContaining("fin doit être postérieure");
        verifyNoInteractions(vehicules, contrats, clients);
    }

    @Test
    void refuseUnDepartAvantLaMinuteCourante() {
        vehiculeVerrouille();

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("12:59"), a("14:00")))
                .isInstanceOf(ValidationMetierException.class)
                .hasMessageContaining("minute actuelle");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseUnCreneauDontLaFinEstDejaAtteinteDansLaMinuteCourante() {
        vehiculeVerrouille();

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("13:00"), a("13:00:30")))
                .isInstanceOf(ValidationMetierException.class)
                .hasMessageContaining("minute actuelle");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseLaReservationDunVehiculeEnPanne() {
        vehiculeVerrouille();
        vehicule.changerEtat(EN_PANNE);

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("14:00"), a("15:00")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("en panne");
        verify(contrats, never()).enregistrer(any());
    }

    @Test
    void refuseUnDepartImmediatSiLeVehiculeEstEncoreEnLocation() {
        vehiculeVerrouille();
        vehicule.changerEtat(EN_LOCATION);

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("13:00"), a("14:00")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("départ futur");
        verifyNoInteractions(contrats, clients);
    }

    @Test
    void refuseUnCreneauQuiChevaucheUnContrat() {
        vehiculeVerrouille();
        when(contrats.existeChevauchement(VEHICULE_ID, a("14:00"), a("15:00"))).thenReturn(true);

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("14:00"), a("15:00")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("chevauche");
        verify(contrats, never()).enregistrer(any());
    }

    @Test
    void refuseUneReservationPourUnClientInconnu() {
        vehiculeVerrouille();

        assertThatThrownBy(() -> service.reserver(CLIENT_ID, VEHICULE_ID, a("13:00"), a("14:00")))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Client introuvable.");
        verify(contrats, never()).enregistrer(any());
    }

    @Test
    void reserveUnCreneauLibreEnAttente() {
        vehiculeVerrouille();
        when(clients.trouver(CLIENT_ID)).thenReturn(Optional.of(client));
        enregistrementRenvoieLeContrat();

        Contrat reserve = service.reserver(CLIENT_ID, VEHICULE_ID, a("13:00"), a("14:00"));

        ArgumentCaptor<Contrat> enregistre = ArgumentCaptor.forClass(Contrat.class);
        verify(contrats).enregistrer(enregistre.capture());
        assertThat(enregistre.getValue().getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(enregistre.getValue().getDebutPrevu()).isEqualTo(a("13:00"));
        assertThat(enregistre.getValue().getFinPrevue()).isEqualTo(a("14:00"));
        assertThat(enregistre.getValue().getClient()).isSameAs(client);
        assertThat(enregistre.getValue().getVehicule()).isSameAs(vehicule);
        assertThat(reserve).isSameAs(enregistre.getValue());
    }

    // ---- Remise des clés ----

    @Test
    void refuseUneActionSurUnContratInconnuAvantLeVerrouillage() {
        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Contrat introuvable.");
        verifyNoInteractions(vehicules);
    }

    @ParameterizedTest
    @ValueSource(longs = {-3600, 3600})
    void refuseLaRemiseAvantLeDebutOuALaFinDuCreneau(long secondesDepuisDebut) {
        Instant debut = MAINTENANT.minusSeconds(secondesDepuisDebut);
        Contrat contrat = chargerContrat(enAttente(debut, debut.plusSeconds(3600)));

        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("créneau ouvert");
        assertThat(contrat.getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(vehicule.getEtat()).isEqualTo(DISPONIBLE);
        verify(contrats, never()).enregistrer(any());
        verify(vehicules, never()).enregistrer(any());
    }

    @Test
    void refuseLaRemiseSurUnVehiculeIndisponible() {
        Contrat contrat = chargerContrat(enAttente(MAINTENANT, MAINTENANT.plusSeconds(3600)));
        vehicule.changerEtat(EN_LOCATION);

        assertThatThrownBy(() -> service.remettre(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("véhicule disponible");
        assertThat(contrat.getDepartReel()).isNull();
    }

    @Test
    void remetLesClesSurUnCreneauOuvert() {
        Contrat contrat = chargerContrat(enAttente(MAINTENANT.minusSeconds(30), MAINTENANT.plusSeconds(3600)));
        enregistrementRenvoieLeContrat();

        Contrat demarre = service.remettre(CONTRAT_ID);

        assertThat(demarre.getStatut()).isEqualTo(EN_COURS);
        assertThat(demarre.getDepartReel()).isEqualTo(MAINTENANT);
        assertThat(vehicule.getEtat()).isEqualTo(EN_LOCATION);
        verify(vehicules).enregistrer(vehicule);
        verify(contrats).enregistrer(contrat);
    }

    // ---- Retour ----

    @Test
    void refuseLeRetourDunContratEnAttente() {
        Contrat contrat = chargerContrat(enAttente(MAINTENANT, MAINTENANT.plusSeconds(3600)));

        assertThatThrownBy(() -> service.enregistrerRetour(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("location active");
        assertThat(contrat.getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseLeRetourSiLeVehiculeNestPlusEnLocation() {
        Contrat contrat = chargerContrat(actif(EN_COURS, MAINTENANT.plusSeconds(3600)));

        assertThatThrownBy(() -> service.enregistrerRetour(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("location active");
        assertThat(contrat.getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void enregistreLeRetourDuneLocationActive() {
        Contrat contrat = chargerContrat(actif(EN_COURS, MAINTENANT.plusSeconds(3600)));
        vehicule.changerEtat(EN_LOCATION);
        enregistrementRenvoieLeContrat();

        Contrat termine = service.enregistrerRetour(CONTRAT_ID);

        assertThat(termine.getStatut()).isEqualTo(TERMINE);
        assertThat(termine.getRetourReel()).isEqualTo(MAINTENANT);
        assertThat(vehicule.getEtat()).isEqualTo(DISPONIBLE);
        verify(vehicules).enregistrer(vehicule);
        verify(contrats).enregistrer(contrat);
    }

    @Test
    void conserveLaReservationSiLeRetourPrecedeSonDepart() {
        Instant fin = MAINTENANT.minusSeconds(3600);
        chargerContrat(actif(EN_RETARD, fin));
        vehicule.changerEtat(EN_LOCATION);
        Contrat suivante = Contrat.reconstituer(SUIVANT_ID, client, vehicule, MAINTENANT, MAINTENANT.plusSeconds(3600),
                null, null, null, null, EN_ATTENTE);
        when(contrats.trouverEnAttenteEntre(VEHICULE_ID, fin, MAINTENANT)).thenReturn(List.of(suivante));
        enregistrementRenvoieLeContrat();

        Contrat termine = service.enregistrerRetour(CONTRAT_ID);

        assertThat(termine.getStatut()).isEqualTo(TERMINE);
        assertThat(suivante.getStatut()).isEqualTo(EN_ATTENTE);
        verify(contrats, never()).enregistrer(suivante);
    }

    // ---- Retard (tâche planifiée) ----

    @Test
    void ignoreUneEcheanceSurUnVehiculeDisponible() {
        vehiculeVerrouille();

        service.actualiserEcheances(VEHICULE_ID);

        verifyNoInteractions(contrats);
    }

    @Test
    void conserveLeContratActifAvantSonEcheance() {
        Contrat contrat = actif(EN_COURS, MAINTENANT.plusSeconds(3600));
        vehiculeEnLocationAvecActif(contrat);

        service.actualiserEcheances(VEHICULE_ID);

        assertThat(contrat.getStatut()).isEqualTo(EN_COURS);
        verify(contrats, never()).enregistrer(any());
    }

    @Test
    void passeEnRetardApresLEcheance() {
        Instant fin = MAINTENANT.minusSeconds(60);
        Contrat contrat = actif(EN_COURS, fin);
        vehiculeEnLocationAvecActif(contrat);
        when(contrats.trouverEnAttenteEntre(VEHICULE_ID, fin, MAINTENANT)).thenReturn(List.of());

        service.actualiserEcheances(VEHICULE_ID);

        assertThat(contrat.getStatut()).isEqualTo(EN_RETARD);
        verify(contrats).enregistrer(contrat);
    }

    @Test
    void annuleLaReservationSuivanteBloqueeParLeRetard() {
        Instant fin = MAINTENANT.minusSeconds(3600);
        Contrat contrat = actif(EN_COURS, fin);
        vehiculeEnLocationAvecActif(contrat);
        Instant departSuivant = MAINTENANT.minusSeconds(60);
        Contrat suivante = Contrat.reconstituer(SUIVANT_ID, client, vehicule, departSuivant,
                departSuivant.plusSeconds(3600), null, null, null, null, EN_ATTENTE);
        when(contrats.trouverEnAttenteEntre(VEHICULE_ID, fin, MAINTENANT)).thenReturn(List.of(suivante));

        service.actualiserEcheances(VEHICULE_ID);

        assertThat(contrat.getStatut()).isEqualTo(EN_RETARD);
        assertThat(suivante.getStatut()).isEqualTo(ANNULE);
        assertThat(suivante.getMotifAnnulation()).isEqualTo(MotifAnnulation.RETARD_PRECEDENT);
        assertThat(suivante.getAnnuleLe()).isEqualTo(departSuivant);
        verify(contrats).enregistrer(suivante);
        verify(contrats).enregistrer(contrat);
    }

    // ---- Récupération après panne ----

    @Test
    void refuseLaRecuperationSiLeVehiculeNestPasEnPanne() {
        Contrat contrat = chargerContrat(interrompuParPanne());

        assertThatThrownBy(() -> service.enregistrerRecuperation(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("n’attend pas de récupération");
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void refuseLaRecuperationPourUnContratAnnuleParUnRetard() {
        Contrat contrat = chargerContrat(enAttente(MAINTENANT, MAINTENANT.plusSeconds(3600)));
        contrat.annuler(MotifAnnulation.RETARD_PRECEDENT, MAINTENANT);
        vehicule.changerEtat(EN_PANNE);

        assertThatThrownBy(() -> service.enregistrerRecuperation(CONTRAT_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("n’attend pas de récupération");
        assertThat(contrat.getRetourReel()).isNull();
    }

    @Test
    void enregistreLaRecuperationApresUnePanne() {
        Contrat contrat = chargerContrat(interrompuParPanne());
        vehicule.changerEtat(EN_PANNE);
        enregistrementRenvoieLeContrat();

        Contrat recupere = service.enregistrerRecuperation(CONTRAT_ID);

        assertThat(recupere.getRetourReel()).isEqualTo(MAINTENANT);
        assertThat(recupere.getStatut()).isEqualTo(ANNULE);
        verify(contrats).enregistrer(contrat);
    }

    // ---- Lecture ----

    @Test
    void refuseLaLectureDunContratInconnu() {
        assertThatThrownBy(() -> service.trouver(CONTRAT_ID))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Contrat introuvable.");
    }

    // ---- Outils ----

    private static Instant a(String heure) {
        String complete = heure.length() == 5 ? heure + ":00" : heure;
        return Instant.parse("2026-12-01T" + complete + "Z");
    }

    private void vehiculeVerrouille() {
        when(vehicules.verrouiller(VEHICULE_ID)).thenReturn(Optional.of(vehicule));
    }

    private void vehiculeEnLocationAvecActif(Contrat actif) {
        vehiculeVerrouille();
        vehicule.changerEtat(EN_LOCATION);
        when(contrats.trouverActif(VEHICULE_ID)).thenReturn(Optional.of(actif));
    }

    private void enregistrementRenvoieLeContrat() {
        when(contrats.enregistrer(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    private Contrat chargerContrat(Contrat contrat) {
        vehiculeVerrouille();
        when(contrats.trouverVehiculeId(CONTRAT_ID)).thenReturn(Optional.of(VEHICULE_ID));
        when(contrats.trouver(CONTRAT_ID)).thenReturn(Optional.of(contrat));
        return contrat;
    }

    private Contrat enAttente(Instant debut, Instant fin) {
        return Contrat.reconstituer(CONTRAT_ID, client, vehicule, debut, fin, null, null, null, null, EN_ATTENTE);
    }

    private Contrat actif(StatutContrat statut, Instant fin) {
        Instant debut = fin.minusSeconds(7200);
        return Contrat.reconstituer(CONTRAT_ID, client, vehicule, debut, fin, debut, null, null, null, statut);
    }

    private Contrat interrompuParPanne() {
        Instant debut = MAINTENANT.minusSeconds(1800);
        return Contrat.reconstituer(CONTRAT_ID, client, vehicule, debut, debut.plusSeconds(3600), debut, null,
                MAINTENANT.minusSeconds(600), MotifAnnulation.PANNE, ANNULE);
    }
}
