package fr.ecole.location;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import fr.ecole.location.client.dto.NouveauClient;
import fr.ecole.location.client.service.ClientService;
import fr.ecole.location.commun.RegleMetierException;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.repository.ContratRepository;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.vehicule.dto.NouveauVehicule;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.service.VehiculeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.contrat.model.StatutContrat.TERMINE;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"location.zone=UTC", "location.planification=false", "spring.datasource.password=test"})
@AutoConfigureMockMvc
@Import(LocationAutoIntegrationTest.Dependances.class)
class LocationAutoIntegrationTest {
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");
    private static final LocalDate NAISSANCE = LocalDate.of(1990, 3, 5);
    private static final LocalDate ACQUISITION = LocalDate.of(2024, 6, 3);

    @Autowired private JdbcTemplate jdbc;
    @Autowired private ClientService clients;
    @Autowired private VehiculeService vehicules;
    @Autowired private ContratService contrats;
    @Autowired private ContratRepository reservations;
    @Autowired private MockMvc mvc;
    @Autowired private HorlogeTest horloge;

    private Long client;
    private Long vehicule;

    @BeforeEach
    void preparer() {
        jdbc.execute("TRUNCATE contrat, vehicule, client RESTART IDENTITY");
        horloge.placer(DEBUT);
        clients.creer(new NouveauClient("Moreau", "Camille", NAISSANCE, "PERMIS-01", "Lyon"));
        vehicules.creer(nouveauVehicule("AB-123-CD"));
        client = clients.lister().getFirst().getId();
        vehicule = vehicules.lister().getFirst().getId();
    }

    @Test
    void creeEtClotureUnContratDepuisLesFormulaires() throws Exception {
        mvc.perform(get("/"))
                .andExpect(redirectedUrl("/contrats"));
        mvc.perform(get("/clients"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Camille Moreau")));
        mvc.perform(get("/vehicules"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AB-123-CD")));
        mvc.perform(get("/contrats"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nouvelle réservation")));

        mvc.perform(post("/contrats")
                        .param("clientId", client.toString())
                        .param("vehiculeId", vehicule.toString())
                        .param("debut", "2026-12-01T13:00")
                        .param("fin", "2026-12-01T13:00"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fin doit être postérieure au début.")));

        mvc.perform(post("/contrats")
                        .param("clientId", client.toString())
                        .param("vehiculeId", vehicule.toString())
                        .param("debut", "2026-12-01T13:00")
                        .param("fin", "2026-12-01T14:00"))
                .andExpect(redirectedUrl("/contrats"));

        Long id = contrats.lister().getFirst().getId();
        mvc.perform(get("/contrats"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Remettre les clés")));
        mvc.perform(post("/contrats/{id}/depart", id))
                .andExpect(redirectedUrl("/contrats"));
        assertThat(contrat(id).getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat(id).getDepartReel()).isEqualTo(DEBUT);

        horloge.placer(DEBUT.plusSeconds(1800));
        mvc.perform(post("/contrats/{id}/retour", id))
                .andExpect(redirectedUrl("/contrats"));
        mvc.perform(get("/contrats"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Retour réel")));
        assertThat(contrat(id).getStatut()).isEqualTo(TERMINE);
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.DISPONIBLE);
    }

    @Test
    void refuseLesDoublonsDeClientDePermisEtDeVehicule() throws Exception {
        assertThatThrownBy(() -> clients.creer(new NouveauClient(" moreau ", "camille", NAISSANCE, "PERMIS-02", "Lyon")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> clients.creer(new NouveauClient("Dupont", "Alice", NAISSANCE, " permis-01 ", "Lyon")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> vehicules.creer(nouveauVehicule("ab-123-cd")))
                .isInstanceOf(DataIntegrityViolationException.class);
        mvc.perform(post("/clients")
                        .param("nom", "Martin").param("prenom", "Alex")
                        .param("dateNaissance", "1992-05-01").param("numeroPermis", "PERMIS-01")
                        .param("adresse", "Tours"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ce numéro de permis ou cette identité existe déjà.")));
    }

    @Test
    void autoriseLesCreneauxContigusEtPlusieursVehiculesPourUnClient() {
        reserver(vehicule, 0, 60);
        reserver(vehicule, 60, 120);
        assertThatThrownBy(() -> reserver(vehicule, 30, 90))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("chevauche");

        vehicules.creer(nouveauVehicule("EF-456-GH"));
        Long autreVehicule = vehicules.lister().getLast().getId();
        reserver(autreVehicule, 0, 60);
        assertThat(contrats.lister()).hasSize(3);
    }

    @Test
    void arbitreDeuxReservationsConcurrentesSurLeMemeCreneau() throws Exception {
        var prets = new CountDownLatch(2);
        var depart = new CountDownLatch(1);
        try (var executeur = Executors.newFixedThreadPool(2)) {
            var premiere = executeur.submit(() -> tentative(prets, depart));
            var seconde = executeur.submit(() -> tentative(prets, depart));
            assertThat(prets.await(5, SECONDS)).isTrue();
            depart.countDown();
            assertThat(List.of(premiere.get(10, SECONDS), seconde.get(10, SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        }
        assertThat(contrats.lister()).hasSize(1);
    }

    @Test
    void conserveLaReservationSuivanteSiLeVehiculeEstRenduAvantSonDepart() {
        Long premier = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, 120, 180);
        contrats.remettre(premier);
        horloge.placer(DEBUT.plusSeconds(3600));
        contrats.actualiserEcheances(vehicule);

        assertThat(contrat(premier).getStatut()).isEqualTo(EN_RETARD);
        assertThat(contrat(suivant).getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.EN_LOCATION);

        horloge.placer(DEBUT.plusSeconds(5400));
        contrats.enregistrerRetour(premier);
        horloge.placer(DEBUT.plusSeconds(7200));
        contrats.remettre(suivant);
        assertThat(contrat(premier).getStatut()).isEqualTo(TERMINE);
        assertThat(contrat(suivant).getStatut()).isEqualTo(EN_COURS);
    }

    @Test
    void annuleSeulementLesDepartsDejaBloquesParLeRetard() {
        Long premier = reserver(vehicule, 0, 60);
        Long bloque = reserver(vehicule, 120, 180);
        Long futur = reserver(vehicule, 240, 300);
        contrats.remettre(premier);
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();

        horloge.placer(DEBUT.plusSeconds(3600));
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).containsExactly(vehicule);
        contrats.actualiserEcheances(vehicule);
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();

        horloge.placer(DEBUT.plusSeconds(7200));
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).containsExactly(vehicule);
        contrats.actualiserEcheances(vehicule);

        assertThat(contrat(premier).getStatut()).isEqualTo(EN_RETARD);
        assertThat(contrat(bloque).getStatut()).isEqualTo(ANNULE);
        assertThat(contrat(bloque).getMotifAnnulation()).isEqualTo(MotifAnnulation.RETARD_PRECEDENT);
        assertThat(contrat(bloque).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(7200));
        assertThat(contrat(futur).getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();
    }

    @Test
    void leRetourTraiteAussiLesDepartsManquesEntreDeuxVerifications() {
        Long premier = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, 120, 180);
        contrats.remettre(premier);
        horloge.placer(DEBUT.plusSeconds(7800));

        contrats.enregistrerRetour(premier);

        assertThat(contrat(premier).getStatut()).isEqualTo(TERMINE);
        assertThat(contrat(suivant).getStatut()).isEqualTo(ANNULE);
        assertThat(contrat(suivant).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(7200));
    }

    @ParameterizedTest
    @ValueSource(longs = {60, 120})
    void conserveLeDepartSuivantSiLeRetourEstEnregistreExactementASonHeure(long departSuivant) {
        Long actif = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, departSuivant, departSuivant + 60);
        contrats.remettre(actif);
        Instant retour = DEBUT.plusSeconds(departSuivant * 60);
        horloge.placer(retour);

        contrats.enregistrerRetour(actif);
        contrats.actualiserEcheances(vehicule);

        assertThat(contrat(actif).getStatut()).isEqualTo(TERMINE);
        assertThat(contrat(actif).getRetourReel()).isEqualTo(retour);
        assertThat(contrat(suivant).getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contrat(suivant).getAnnuleLe()).isNull();
        contrats.remettre(suivant);
        assertThat(contrat(suivant).getDepartReel()).isEqualTo(retour);
    }

    @Test
    void annuleUnDepartContiguALecheanceEtConserveSonHorodatageAuSecondPassage() {
        Long actif = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, 60, 120);
        contrats.remettre(actif);
        Instant echeance = DEBUT.plusSeconds(3600);
        horloge.placer(echeance.minusNanos(1000));
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();

        horloge.placer(echeance);
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).containsExactly(vehicule);
        contrats.actualiserEcheances(vehicule);
        horloge.placer(echeance.plusSeconds(1));
        contrats.actualiserEcheances(vehicule);

        assertThat(contrat(actif).getStatut()).isEqualTo(EN_RETARD);
        assertThat(contrat(suivant).getStatut()).isEqualTo(ANNULE);
        assertThat(contrat(suivant).getMotifAnnulation()).isEqualTo(MotifAnnulation.RETARD_PRECEDENT);
        assertThat(contrat(suivant).getAnnuleLe()).isEqualTo(echeance);
        assertThat(reservations.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();
    }

    @Test
    void postgresInterditUnSecondContratActifPourLeMemeVehicule() {
        Long actif = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, 60, 120);
        contrats.remettre(actif);

        assertThatThrownBy(() -> jdbc.update("""
                UPDATE contrat SET statut = 'EN_COURS', depart_reel = debut_prevu WHERE id = ?
                """, suivant))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_contrat_actif");
        assertThat(contrat(suivant).getStatut()).isEqualTo(EN_ATTENTE);
    }

    @Test
    void refuseLesFormulairesInvalidesSansPersister() throws Exception {
        mvc.perform(post("/clients"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formulaire", "nom", "numeroPermis"));
        mvc.perform(post("/vehicules"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formulaire", "marque", "immatriculation"));
        mvc.perform(post("/contrats")
                        .param("clientId", client.toString())
                        .param("vehiculeId", vehicule.toString())
                        .param("debut", "date-invalide"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formulaire", "debut"));

        assertThat(clients.lister()).hasSize(1);
        assertThat(vehicules.lister()).hasSize(1);
        assertThat(contrats.lister()).isEmpty();
    }

    @Test
    void lesFormulairesNormalisentLePermisEtLImmatriculation() throws Exception {
        mvc.perform(post("/clients")
                        .param("nom", " Martin ").param("prenom", " Alex ")
                        .param("dateNaissance", "1992-05-01").param("numeroPermis", " permis-02 ")
                        .param("adresse", " Tours "))
                .andExpect(redirectedUrl("/clients"));
        mvc.perform(post("/vehicules")
                        .param("marque", " Peugeot ").param("modele", " 208 ")
                        .param("motorisation", "Essence").param("couleur", "Gris")
                        .param("immatriculation", " ef-456-gh ").param("dateAcquisition", "2024-06-03"))
                .andExpect(redirectedUrl("/vehicules"));

        var clientCree = clients.lister().getFirst();
        assertThat(clientCree.getNom()).isEqualTo("Martin");
        assertThat(clientCree.getPrenom()).isEqualTo("Alex");
        assertThat(clientCree.getNumeroPermis()).isEqualTo("PERMIS-02");
        assertThat(clientCree.getAdresse()).isEqualTo("Tours");
        assertThat(clientCree.getDateNaissance()).isEqualTo(LocalDate.of(1992, 5, 1));
        var vehiculeCree = vehicules.lister().getFirst();
        assertThat(vehiculeCree.getMarque()).isEqualTo("Peugeot");
        assertThat(vehiculeCree.getModele()).isEqualTo("208");
        assertThat(vehiculeCree.getImmatriculation()).isEqualTo("EF-456-GH");
        assertThat(vehiculeCree.getMotorisation()).isEqualTo("Essence");
        assertThat(vehiculeCree.getCouleur()).isEqualTo("Gris");
        mvc.perform(post("/vehicules")
                        .param("marque", "Peugeot").param("modele", "208")
                        .param("motorisation", "Essence").param("couleur", "Gris")
                        .param("immatriculation", "ef-456-gh").param("dateAcquisition", "2024-06-03"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("formulaire", "immatriculation", "vehicule.doublon"));
        assertThat(vehicules.lister()).hasSize(2);
    }

    @Test
    void afficheLesErreursMetierDesActionsSansModifierLeContrat() throws Exception {
        Long id = reserver(vehicule, 60, 120);

        mvc.perform(post("/contrats/{id}/depart", id))
                .andExpect(redirectedUrl("/contrats"))
                .andExpect(flash().attribute("erreur", containsString("créneau ouvert")));
        mvc.perform(post("/vehicules/{id}/remise-en-service", vehicule))
                .andExpect(redirectedUrl("/vehicules"))
                .andExpect(flash().attribute("erreur", containsString("Seul un véhicule en panne")));
        assertThat(contrat(id).getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.DISPONIBLE);
    }

    @Test
    void accepteUneReservationFuturePendantUneLocation() {
        Long actif = reserver(vehicule, 0, 60);
        contrats.remettre(actif);
        horloge.placer(DEBUT.plusSeconds(30));

        Long suivant = reserver(vehicule, 60, 120);

        assertThat(contrat(actif).getStatut()).isEqualTo(EN_COURS);
        assertThat(contrat(suivant).getStatut()).isEqualTo(EN_ATTENTE);
    }

    @Test
    void interromptLaLocationEtAnnuleToutesLesReservationsEnCasDePanne() throws Exception {
        Long actif = reserver(vehicule, 0, 60);
        Long prochaine = reserver(vehicule, 60, 120);
        Long future = reserver(vehicule, 180, 240);
        contrats.remettre(actif);
        horloge.placer(DEBUT.plusSeconds(1800));

        mvc.perform(post("/vehicules/{id}/panne", vehicule))
                .andExpect(redirectedUrl("/vehicules"));
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.EN_PANNE);
        for (Long id : List.of(actif, prochaine, future)) {
            assertThat(contrat(id).getStatut()).isEqualTo(ANNULE);
            assertThat(contrat(id).getMotifAnnulation()).isEqualTo(MotifAnnulation.PANNE);
        }
        assertThat(contrat(actif).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(1800));
        assertThat(contrat(actif).getRetourReel()).isNull();
        assertThatThrownBy(() -> reserver(vehicule, 300, 360))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("en panne");
        assertThatThrownBy(() -> contrats.remettreEnService(vehicule))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("récupération");

        horloge.placer(DEBUT.plusSeconds(2400));
        mvc.perform(post("/contrats/{id}/recuperation", actif))
                .andExpect(redirectedUrl("/contrats"));
        mvc.perform(get("/contrats"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Récupération")));
        mvc.perform(post("/vehicules/{id}/remise-en-service", vehicule))
                .andExpect(redirectedUrl("/vehicules"));
        assertThat(contrat(actif).getRetourReel()).isEqualTo(DEBUT.plusSeconds(2400));
        assertThat(contrat(actif).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(1800));
        assertThat(contrat(prochaine).getStatut()).isEqualTo(ANNULE);
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.DISPONIBLE);
    }

    private boolean tentative(CountDownLatch prets, CountDownLatch depart) throws InterruptedException {
        prets.countDown();
        if (!depart.await(5, SECONDS)) {
            throw new IllegalStateException("Le signal de départ n’a pas été reçu.");
        }
        try {
            reserver(vehicule, 0, 60);
            return true;
        } catch (RegleMetierException exception) {
            assertThat(exception).hasMessageContaining("chevauche");
            return false;
        }
    }

    private Long reserver(Long vehiculeId, long debutMinutes, long finMinutes) {
        return contrats.reserver(new NouvelleReservation(client, vehiculeId,
                LocalDateTime.ofInstant(DEBUT.plusSeconds(debutMinutes * 60), ZoneOffset.UTC),
                LocalDateTime.ofInstant(DEBUT.plusSeconds(finMinutes * 60), ZoneOffset.UTC)));
    }

    private Contrat contrat(Long id) {
        return contrats.lister().stream().filter(contrat -> contrat.getId().equals(id)).findFirst().orElseThrow();
    }

    private EtatVehicule etatVehicule() {
        return vehicules.lister().stream().filter(element -> element.getId().equals(vehicule))
                .map(Vehicule::getEtat).findFirst().orElseThrow();
    }

    private NouveauVehicule nouveauVehicule(String immatriculation) {
        return new NouveauVehicule("Renault", "Clio", "Hybride", "Bleu", immatriculation, ACQUISITION);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dependances {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }

        @Bean
        @Primary
        HorlogeTest horlogeTest() {
            return new HorlogeTest(new AtomicReference<>(DEBUT), ZoneOffset.UTC);
        }
    }

    static class HorlogeTest extends Clock {
        private final AtomicReference<Instant> instant;
        private final ZoneId zone;

        HorlogeTest(AtomicReference<Instant> instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void placer(Instant moment) {
            instant.set(moment);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId nouvelleZone) {
            return new HorlogeTest(instant, nouvelleZone);
        }

        @Override
        public Instant instant() {
            return instant.get();
        }
    }
}
