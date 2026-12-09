package fr.ecole.location.client.web;

import java.time.LocalDate;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.client.service.ClientService;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Couche interface REST seule : services mockés, pas de base. */
@WebMvcTest(ClientController.class)
class ClientControllerTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private ClientService clients;

    @Test
    void creeUnClientEtRenvoie201AvecLocation() throws Exception {
        when(clients.creer(any())).thenReturn(
                new Client(7L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon"));

        mvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nom": "Moreau", "prenom": "Camille", "dateNaissance": "1990-03-05",
                         "numeroPermis": "permis-01", "adresse": "Lyon"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/clients/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.numeroPermis").value("PERMIS-01"))
                .andExpect(jsonPath("$.dateNaissance").value("1990-03-05"));
    }

    @Test
    void renvoie400SurUneSaisieIncomplete() throws Exception {
        mvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nom": "", "prenom": "Camille", "numeroPermis": "PERMIS-01", "adresse": "Lyon"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400))
                .andExpect(jsonPath("$.champs.nom").exists())
                .andExpect(jsonPath("$.champs.dateNaissance").exists());
        verifyNoInteractions(clients);
    }

    @Test
    void renvoie400SurUnCorpsIllisible() throws Exception {
        mvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("{pas du json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Le corps de la requête est illisible ou mal formé."));
    }

    @Test
    void renvoie409SurUnDoublon() throws Exception {
        when(clients.creer(any())).thenThrow(new ConflitException("Ce numéro de permis est déjà utilisé par un autre client."));

        mvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nom": "Martin", "prenom": "Alex", "dateNaissance": "1992-05-01",
                         "numeroPermis": "PERMIS-01", "adresse": "Tours"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statut").value(409))
                .andExpect(jsonPath("$.message").value("Ce numéro de permis est déjà utilisé par un autre client."))
                .andExpect(jsonPath("$.champs").doesNotExist());
    }

    @Test
    void renvoie404SurUnClientInconnu() throws Exception {
        when(clients.trouver(7L)).thenThrow(new IntrouvableException("Client introuvable."));

        mvc.perform(get("/api/v1/clients/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Client introuvable."));
    }

    @Test
    void renvoie400SurUnIdentifiantNonNumerique() throws Exception {
        mvc.perform(get("/api/v1/clients/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400));
    }
}
