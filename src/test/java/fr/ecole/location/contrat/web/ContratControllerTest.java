package fr.ecole.location.contrat.web;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.ValidationMetierException;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ContratController.class)
@Import(ContratControllerTest.Horaires.class)
class ContratControllerTest {
    private static final Instant DEBUT = Instant.parse("2026-12-01T13:00:00Z");

    @Autowired private MockMvc mvc;
    @MockitoBean private ContratService contrats;

    private final Client client = new Client(3L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
    private final Vehicule vehicule = new Vehicule(5L, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
            LocalDate.of(2024, 6, 3), EtatVehicule.DISPONIBLE);

    @Test
    void reserveEtRenvoie201AvecLocation() throws Exception {
        when(contrats.reserver(anyLong(), anyLong(), any(), any())).thenReturn(contrat(StatutContrat.EN_ATTENTE, null));

        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId": 3, "vehiculeId": 5,
                         "debut": "2026-12-01T14:00:00+01:00", "fin": "2026-12-01T15:00:00+01:00"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/contrats/10")))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.client.nomComplet").value("Camille Moreau"))
                .andExpect(jsonPath("$.vehicule.designation").value("Renault Clio"));
        verify(contrats).reserver(3L, 5L, DEBUT, DEBUT.plusSeconds(3600));
    }

    @Test
    void renvoie400SiLaReservationEstIncomplete() throws Exception {
        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId": 3, "debut": "2026-12-01T14:00:00+01:00"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.vehiculeId").exists())
                .andExpect(jsonPath("$.champs.fin").exists());
    }

    @Test
    void renvoie400SiLaFinPrecedeLeDebut() throws Exception {
        when(contrats.reserver(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ValidationMetierException("La fin doit être postérieure au début."));

        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId": 3, "vehiculeId": 5,
                         "debut": "2026-12-01T15:00:00+01:00", "fin": "2026-12-01T14:00:00+01:00"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La fin doit être postérieure au début."));
    }

    @Test
    void renvoie409SurUnChevauchement() throws Exception {
        when(contrats.reserver(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ConflitException("Ce créneau chevauche déjà un contrat de ce véhicule."));

        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId": 3, "vehiculeId": 5,
                         "debut": "2026-12-01T14:00:00+01:00", "fin": "2026-12-01T15:00:00+01:00"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ce créneau chevauche déjà un contrat de ce véhicule."));
    }

    @Test
    void enregistreLeDepartEtRenvoieLeContratEnCours() throws Exception {
        when(contrats.remettre(10L)).thenReturn(contrat(StatutContrat.EN_COURS, DEBUT));

        mvc.perform(post("/api/v1/contrats/10/depart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.departReel").value("2026-12-01T14:00:00+01:00"));
    }

    @Test
    void renvoieLesDatesDansLeFuseauAgence() throws Exception {
        when(contrats.trouver(10L)).thenReturn(contrat(StatutContrat.EN_ATTENTE, null));

        mvc.perform(get("/api/v1/contrats/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.debutPrevu").value("2026-12-01T14:00:00+01:00"))
                .andExpect(jsonPath("$.finPrevue").value("2026-12-01T15:00:00+01:00"))
                .andExpect(jsonPath("$.departReel").isEmpty());
    }

    private Contrat contrat(StatutContrat statut, Instant depart) {
        return Contrat.reconstituer(10L, client, vehicule, DEBUT, DEBUT.plusSeconds(3600), depart, null, null, null, statut);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Horaires {
        @Bean
        HorairesAgence horairesAgence() {
            return new HorairesAgence(Clock.fixed(DEBUT, ZoneOffset.UTC), ZoneId.of("Europe/Paris"));
        }
    }
}
