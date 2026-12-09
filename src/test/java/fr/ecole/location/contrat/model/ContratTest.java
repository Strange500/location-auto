package fr.ecole.location.contrat.model;

import java.time.Instant;
import java.time.LocalDate;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.contrat.model.StatutContrat.TERMINE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Machine à états du contrat, sans mock ni Spring. */
class ContratTest {
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");
    private static final Instant FIN = DEBUT.plusSeconds(3600);
    private static final Instant MAINTENANT = DEBUT.plusSeconds(600);

    private final Client client = new Client(1L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
    private final Vehicule vehicule = new Vehicule(2L, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
            LocalDate.of(2024, 6, 3), EtatVehicule.DISPONIBLE);

    @Test
    void uneNouvelleReservationEstEnAttente() {
        Contrat contrat = new Contrat(client, vehicule, DEBUT, FIN);

        assertThat(contrat.getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contrat.getId()).isNull();
        assertThat(contrat.getDepartReel()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"EN_COURS", "EN_RETARD", "TERMINE", "ANNULE"})
    void demarreUniquementDepuisEnAttente(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        assertThatThrownBy(() -> contrat.demarrer(MAINTENANT))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("en attente");
        assertThat(contrat.getStatut()).isEqualTo(statut);
    }

    @Test
    void demarreUnContratEnAttente() {
        Contrat contrat = contrat(EN_ATTENTE);

        contrat.demarrer(MAINTENANT);

        assertThat(contrat.getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat.getDepartReel()).isEqualTo(MAINTENANT);
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"EN_COURS", "EN_RETARD"})
    void termineUneLocationActive(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        contrat.terminer(FIN);

        assertThat(contrat.getStatut()).isEqualTo(TERMINE);
        assertThat(contrat.getRetourReel()).isEqualTo(FIN);
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"EN_ATTENTE", "TERMINE", "ANNULE"})
    void termineUniquementUneLocationActive(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        assertThatThrownBy(() -> contrat.terminer(FIN))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("location active");
    }

    @Test
    void signaleLeRetardDUneLocationEnCours() {
        Contrat contrat = contrat(EN_COURS);

        contrat.signalerRetard();

        assertThat(contrat.getStatut()).isEqualTo(EN_RETARD);
    }

    @Test
    void signalerLeRetardDUnContratDejaEnRetardEstSansEffet() {
        Contrat contrat = contrat(EN_RETARD);

        contrat.signalerRetard();

        assertThat(contrat.getStatut()).isEqualTo(EN_RETARD);
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"EN_ATTENTE", "TERMINE", "ANNULE"})
    void signaleLeRetardUniquementDepuisUneLocationActive(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        assertThatThrownBy(contrat::signalerRetard)
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("en cours");
        assertThat(contrat.getStatut()).isEqualTo(statut);
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"EN_ATTENTE", "EN_COURS", "EN_RETARD"})
    void annuleUnContratEnAttenteOuActif(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        contrat.annuler(MotifAnnulation.PANNE, MAINTENANT);

        assertThat(contrat.getStatut()).isEqualTo(ANNULE);
        assertThat(contrat.getMotifAnnulation()).isEqualTo(MotifAnnulation.PANNE);
        assertThat(contrat.getAnnuleLe()).isEqualTo(MAINTENANT);
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, names = {"TERMINE", "ANNULE"})
    void nAnnulePasUnContratTermineOuDejaAnnule(StatutContrat statut) {
        Contrat contrat = contrat(statut);

        assertThatThrownBy(() -> contrat.annuler(MotifAnnulation.PANNE, MAINTENANT))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("terminé ou déjà annulé");
    }

    @Test
    void enregistreLaRecuperationDUneLocationInterrompueParUnePanne() {
        Contrat contrat = contrat(EN_COURS);
        contrat.annuler(MotifAnnulation.PANNE, MAINTENANT);

        contrat.enregistrerRecuperation(FIN);

        assertThat(contrat.getRetourReel()).isEqualTo(FIN);
        assertThat(contrat.getStatut()).isEqualTo(ANNULE);
        assertThat(contrat.attendRecuperation()).isFalse();
    }

    @Test
    void enregistreLaRecuperationSeulementSiElleEstAttendue() {
        Contrat termine = contrat(TERMINE);
        Contrat annuleParRetard = contrat(EN_ATTENTE);
        annuleParRetard.annuler(MotifAnnulation.RETARD_PRECEDENT, DEBUT);

        assertThatThrownBy(() -> termine.enregistrerRecuperation(FIN))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("récupération");
        assertThatThrownBy(() -> annuleParRetard.enregistrerRecuperation(FIN))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("récupération");
    }

    @ParameterizedTest
    @CsvSource({
            "-60, DISPONIBLE, false",   // avant le début
            "0, DISPONIBLE, true",      // au début
            "3599, DISPONIBLE, true",   // dernière seconde du créneau
            "3600, DISPONIBLE, false",  // borne de fin exclue
            "600, EN_LOCATION, false",  // véhicule encore loué
            "600, EN_PANNE, false"      // véhicule en panne
    })
    void peutDemarrerSeulementDansLeCreneauAvecUnVehiculeDisponible(long secondes, EtatVehicule etat, boolean attendu) {
        vehicule.changerEtat(etat);
        Contrat contrat = contrat(EN_ATTENTE);

        assertThat(contrat.peutDemarrer(DEBUT.plusSeconds(secondes))).isEqualTo(attendu);
    }

    @Test
    void attendRecuperationSeulementApresUnePanneEnCoursDeLocation() {
        Contrat interrompu = contrat(EN_COURS);
        interrompu.annuler(MotifAnnulation.PANNE, MAINTENANT);
        Contrat reservationAnnuleeParPanne = contrat(EN_ATTENTE);
        reservationAnnuleeParPanne.annuler(MotifAnnulation.PANNE, MAINTENANT);
        Contrat annuleParRetard = contrat(EN_ATTENTE);
        annuleParRetard.annuler(MotifAnnulation.RETARD_PRECEDENT, MAINTENANT);

        assertThat(interrompu.attendRecuperation()).isTrue();
        assertThat(reservationAnnuleeParPanne.attendRecuperation()).isFalse();
        assertThat(annuleParRetard.attendRecuperation()).isFalse();
    }

    private Contrat contrat(StatutContrat statut) {
        Instant depart = statut == EN_ATTENTE ? null : DEBUT;
        Instant retour = statut == TERMINE ? FIN : null;
        Instant annulation = statut == ANNULE ? DEBUT : null;
        MotifAnnulation motif = statut == ANNULE ? MotifAnnulation.RETARD_PRECEDENT : null;
        return Contrat.reconstituer(10L, client, vehicule, DEBUT, FIN, depart, retour, annulation, motif, statut);
    }
}
