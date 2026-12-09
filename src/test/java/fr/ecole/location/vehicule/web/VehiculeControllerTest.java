package fr.ecole.location.vehicule.web;

import java.time.LocalDate;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.service.VehiculeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VehiculeController.class)
class VehiculeControllerTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private VehiculeService vehicules;

    @Test
    void creeUnVehiculeEtRenvoie201AvecLocation() throws Exception {
        when(vehicules.creer(any())).thenReturn(vehicule(EtatVehicule.DISPONIBLE));

        mvc.perform(post("/api/v1/vehicules").contentType(MediaType.APPLICATION_JSON).content("""
                        {"marque": "Renault", "modele": "Clio", "motorisation": "Hybride", "couleur": "Bleu",
                         "immatriculation": "ab-123-cd", "dateAcquisition": "2024-06-03"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/vehicules/20")))
                .andExpect(jsonPath("$.immatriculation").value("AB-123-CD"))
                .andExpect(jsonPath("$.etat").value("DISPONIBLE"));
    }

    @Test
    void declareUnePanneEtRenvoieLeVehiculeEnPanne() throws Exception {
        when(vehicules.declarerPanne(20L)).thenReturn(vehicule(EtatVehicule.EN_PANNE));

        mvc.perform(post("/api/v1/vehicules/20/panne"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("EN_PANNE"));
    }

    @Test
    void renvoie409SiLaRemiseEnServiceEstRefusee() throws Exception {
        when(vehicules.remettreEnService(20L)).thenThrow(
                new ConflitException("Enregistrez d’abord la récupération du véhicule depuis le contrat interrompu."));

        mvc.perform(post("/api/v1/vehicules/20/remise-en-service"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Enregistrez d’abord la récupération du véhicule depuis le contrat interrompu."));
    }

    private static Vehicule vehicule(EtatVehicule etat) {
        return new Vehicule(20L, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD", LocalDate.of(2024, 6, 3), etat);
    }
}
