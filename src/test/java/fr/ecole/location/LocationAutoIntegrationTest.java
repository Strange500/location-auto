package fr.ecole.location;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.client.service.ClientService;
import fr.ecole.location.client.service.ClientServiceValidant;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.service.VehiculeService;
import fr.ecole.location.vehicule.service.VehiculeServiceValidant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suite d'intégration sur un vrai PostgreSQL (Testcontainers) : transactions, verrous,
 * contraintes SQL, événement de panne et API REST de bout en bout.
 */
@SpringBootTest(properties = {"location.zone=UTC", "location.planification=false", "spring.datasource.password=test"})
@AutoConfigureMockMvc
@Import(LocationAutoIntegrationTest.Dependances.class)
class LocationAutoIntegrationTest {
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");
    private static final LocalDate NAISSANCE = LocalDate.of(1990, 3, 5);
    private static final LocalDate ACQUISITION = LocalDate.of(2024, 6, 3);

    @Autowired private RequestMappingHandlerMapping routes;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ClientService clients;
    @Autowired private VehiculeService vehicules;
    @Autowired private ContratService contrats;
    @Autowired private ContratsBdd contratsBdd;
    @Autowired private MockMvc mvc;
    @Autowired private HorlogeTest horloge;

    private Long client;
    private Long vehicule;

    @BeforeEach
    void preparer() {
        jdbc.execute("TRUNCATE contrat, vehicule, client RESTART IDENTITY");
        horloge.placer(DEBUT);
        client = clients.creer(Client.nouveau("Moreau", "Camille", NAISSANCE, "PERMIS-01", "Lyon")).getId();
        vehicule = vehicules.creer(nouveauVehicule("AB-123-CD")).getId();
    }

    @Test
    void leContexteInjecteLesDecorateurs() {
        assertThat(clients).isInstanceOf(ClientServiceValidant.class);
        assertThat(vehicules).isInstanceOf(VehiculeServiceValidant.class);
    }

    @Test
    void creeEtClotureUnContratParLApi() throws Exception {
        mvc.perform(get("/api/v1/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].prenom").value("Camille"));
        mvc.perform(get("/api/v1/vehicules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].immatriculation").value("AB-123-CD"));

        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON)
                        .content(reservation("2026-12-01T13:00:00Z", "2026-12-01T13:00:00Z")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La fin doit être postérieure au début."));

        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON)
                        .content(reservation("2026-12-01T14:00:00+01:00", "2026-12-01T15:00:00+01:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        Long id = contrats.lister().getFirst().getId();
        mvc.perform(post("/api/v1/contrats/{id}/depart", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.vehicule.etat").value("EN_LOCATION"));
        assertThat(contrat(id).getDepartReel()).isEqualTo(DEBUT);

        horloge.placer(DEBUT.plusSeconds(1800));
        mvc.perform(post("/api/v1/contrats/{id}/retour", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("TERMINE"))
                .andExpect(jsonPath("$.retourReel").value("2026-12-01T13:30:00Z"));
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.DISPONIBLE);

        mvc.perform(post("/api/v1/contrats/{id}/retour", id))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/contrats/{id}", 999))
                .andExpect(status().isNotFound());
    }

    @Test
    void refuseLesDoublonsDeClientDePermisEtDeVehicule() throws Exception {
        assertThatThrownBy(() -> clients.creer(Client.nouveau(" moreau ", "camille", NAISSANCE, "PERMIS-02", "Lyon")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("nom, ce prénom et cette date de naissance");
        assertThatThrownBy(() -> clients.creer(Client.nouveau("Dupont", "Alice", NAISSANCE, " permis-01 ", "Lyon")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("permis");
        assertThatThrownBy(() -> vehicules.creer(nouveauVehicule("ab-123-cd")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("immatriculation");

        mvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nom": "Martin", "prenom": "Alex", "dateNaissance": "1992-05-01",
                         "numeroPermis": "PERMIS-01", "adresse": "Tours"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ce numéro de permis est déjà utilisé par un autre client."));
    }

    @Test
    void autoriseLesCreneauxContigusEtPlusieursVehiculesPourUnClient() {
        reserver(vehicule, 0, 60);
        reserver(vehicule, 60, 120);
        assertThatThrownBy(() -> reserver(vehicule, 30, 90))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("chevauche");

        Long autreVehicule = vehicules.creer(nouveauVehicule("EF-456-GH")).getId();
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
        assertThat(contratsBdd.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();

        horloge.placer(DEBUT.plusSeconds(3600));
        assertThat(contratsBdd.trouverVehiculesAvecEcheance(horloge.instant())).containsExactly(vehicule);
        contrats.actualiserEcheances(vehicule);
        assertThat(contratsBdd.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();

        horloge.placer(DEBUT.plusSeconds(7200));
        assertThat(contratsBdd.trouverVehiculesAvecEcheance(horloge.instant())).containsExactly(vehicule);
        contrats.actualiserEcheances(vehicule);

        assertThat(contrat(premier).getStatut()).isEqualTo(EN_RETARD);
        assertThat(contrat(bloque).getStatut()).isEqualTo(ANNULE);
        assertThat(contrat(bloque).getMotifAnnulation()).isEqualTo(MotifAnnulation.RETARD_PRECEDENT);
        assertThat(contrat(bloque).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(7200));
        assertThat(contrat(futur).getStatut()).isEqualTo(EN_ATTENTE);
        assertThat(contratsBdd.trouverVehiculesAvecEcheance(horloge.instant())).isEmpty();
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

    @Test
    void interromptLaLocationEtAnnuleToutesLesReservationsEnCasDePanne() throws Exception {
        Long actif = reserver(vehicule, 0, 60);
        Long prochaine = reserver(vehicule, 60, 120);
        Long future = reserver(vehicule, 180, 240);
        contrats.remettre(actif);
        horloge.placer(DEBUT.plusSeconds(1800));

        mvc.perform(post("/api/v1/vehicules/{id}/panne", vehicule))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("EN_PANNE"));
        for (Long id : List.of(actif, prochaine, future)) {
            assertThat(contrat(id).getStatut()).isEqualTo(ANNULE);
            assertThat(contrat(id).getMotifAnnulation()).isEqualTo(MotifAnnulation.PANNE);
        }
        assertThat(contrat(actif).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(1800));
        assertThat(contrat(actif).getRetourReel()).isNull();
        assertThatThrownBy(() -> reserver(vehicule, 300, 360))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("en panne");
        mvc.perform(post("/api/v1/vehicules/{id}/remise-en-service", vehicule))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Enregistrez d’abord la récupération du véhicule depuis le contrat interrompu."));

        horloge.placer(DEBUT.plusSeconds(2400));
        mvc.perform(post("/api/v1/contrats/{id}/recuperation", actif))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retourReel").value("2026-12-01T13:40:00Z"));
        mvc.perform(post("/api/v1/vehicules/{id}/remise-en-service", vehicule))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("DISPONIBLE"));
        assertThat(contrat(actif).getRetourReel()).isEqualTo(DEBUT.plusSeconds(2400));
        assertThat(contrat(actif).getAnnuleLe()).isEqualTo(DEBUT.plusSeconds(1800));
        assertThat(contrat(prochaine).getStatut()).isEqualTo(ANNULE);
        assertThat(etatVehicule()).isEqualTo(EtatVehicule.DISPONIBLE);
    }

    @Test
    void annuleLaDeclarationDePanneSiUneAnnulationDeContratEchoue() {
        Long actif = reserver(vehicule, 0, 60);
        Long suivant = reserver(vehicule, 60, 120);
        contrats.remettre(actif);
        horloge.placer(DEBUT.plusSeconds(1800));

        jdbc.execute("""
                ALTER TABLE contrat ADD CONSTRAINT ck_test_annulation
                CHECK (id <> %d OR statut <> 'ANNULE')
                """.formatted(suivant));
        try {
            assertThatThrownBy(() -> vehicules.declarerPanne(vehicule))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasStackTraceContaining("ck_test_annulation");

            assertThat(etatVehicule()).isEqualTo(EtatVehicule.EN_LOCATION);
            assertThat(contrat(actif).getStatut()).isEqualTo(EN_COURS);
            assertThat(contrat(actif).getAnnuleLe()).isNull();
            assertThat(contrat(suivant).getStatut()).isEqualTo(EN_ATTENTE);
        } finally {
            jdbc.execute("ALTER TABLE contrat DROP CONSTRAINT ck_test_annulation");
        }
    }

    @Test
    void uneSecondePanneEstRefuseeSansToucherAuxContrats() throws Exception {
        vehicules.declarerPanne(vehicule);

        mvc.perform(post("/api/v1/vehicules/{id}/panne", vehicule))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ce véhicule est déjà en panne."));
    }

    @Test
    void lesRoutesExposeesCorrespondentALaSpecificationSpringdoc() throws Exception {
        String document = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        com.fasterxml.jackson.databind.JsonNode chemins = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(document).path("paths");
        Set<String> routesDocumentees = new java.util.TreeSet<>();
        chemins.fields().forEachRemaining(chemin -> chemin.getValue().fieldNames()
                .forEachRemaining(verbe -> routesDocumentees.add(verbe.toUpperCase() + " " + chemin.getKey())));

        Set<String> routesExposees = new java.util.TreeSet<>();
        for (RequestMappingInfo info : routes.getHandlerMethods().keySet()) {
            for (String chemin : info.getPathPatternsCondition().getPatternValues()) {
                if (chemin.startsWith("/api/")) {
                    info.getMethodsCondition().getMethods()
                            .forEach(verbe -> routesExposees.add(verbe.name() + " " + chemin));
                }
            }
        }
        assertThat(routesDocumentees).isEqualTo(routesExposees);
    }

    private boolean tentative(CountDownLatch prets, CountDownLatch depart) throws InterruptedException {
        prets.countDown();
        if (!depart.await(5, SECONDS)) {
            throw new IllegalStateException("Le signal de départ n’a pas été reçu.");
        }
        try {
            reserver(vehicule, 0, 60);
            return true;
        } catch (ConflitException exception) {
            assertThat(exception).hasMessageContaining("chevauche");
            return false;
        }
    }

    private Long reserver(Long vehiculeId, long debutMinutes, long finMinutes) {
        return contrats.reserver(client, vehiculeId,
                DEBUT.plusSeconds(debutMinutes * 60), DEBUT.plusSeconds(finMinutes * 60)).getId();
    }

    private String reservation(String debut, String fin) {
        return """
                {"clientId": %d, "vehiculeId": %d, "debut": "%s", "fin": "%s"}
                """.formatted(client, vehicule, debut, fin);
    }

    private Contrat contrat(Long id) {
        return contrats.trouver(id);
    }

    private EtatVehicule etatVehicule() {
        return vehicules.trouver(vehicule).getEtat();
    }

    private static Vehicule nouveauVehicule(String immatriculation) {
        return Vehicule.nouveau("Renault", "Clio", "Hybride", "Bleu", immatriculation, ACQUISITION);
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
