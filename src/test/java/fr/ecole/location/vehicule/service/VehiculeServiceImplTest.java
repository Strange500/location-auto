package fr.ecole.location.vehicule.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;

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

class VehiculeServiceImplTest {
    private static final long VEHICULE_ID = 20L;
    private static final Instant MAINTENANT = Instant.parse("2026-12-01T13:30:00Z");

    private final VehiculesBdd vehicules = mock(VehiculesBdd.class);
    private final RecuperationsEnAttente recuperations = mock(RecuperationsEnAttente.class);
    private final ApplicationEventPublisher evenements = mock(ApplicationEventPublisher.class);
    private final VehiculeServiceImpl service = new VehiculeServiceImpl(vehicules, recuperations, evenements,
            new HorairesAgence(Clock.fixed(MAINTENANT, ZoneOffset.UTC), ZoneOffset.UTC));

    @Test
    void creeUnVehiculeDisponible() {
        when(vehicules.enregistrer(any())).thenAnswer(appel -> appel.getArgument(0));

        Vehicule cree = service.creer(Vehicule.nouveau("Renault", "Clio", "Hybride", "Bleu", " ab-123-cd ",
                LocalDate.of(2024, 6, 3)));

        assertThat(cree.getEtat()).isEqualTo(DISPONIBLE);
        assertThat(cree.getImmatriculation()).isEqualTo("AB-123-CD");
    }

    @Test
    void refuseUnVehiculeInconnu() {
        assertThatThrownBy(() -> service.trouver(VEHICULE_ID))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Véhicule introuvable.");
    }

    @Test
    void declarerPannePasseEnPanneEtPublieLEvenement() {
        Vehicule vehicule = vehiculeVerrouille(EN_LOCATION);
        when(vehicules.enregistrer(any())).thenAnswer(appel -> appel.getArgument(0));

        Vehicule enPanne = service.declarerPanne(VEHICULE_ID);

        assertThat(enPanne.getEtat()).isEqualTo(EN_PANNE);
        InOrder ordre = Mockito.inOrder(vehicules, evenements);
        ordre.verify(vehicules).enregistrer(vehicule);
        ordre.verify(evenements).publishEvent(new VehiculeEnPanneEvent(VEHICULE_ID, MAINTENANT));
    }

    @Test
    void refuseUneSecondeDeclarationDePanne() {
        vehiculeVerrouille(EN_PANNE);

        assertThatThrownBy(() -> service.declarerPanne(VEHICULE_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("déjà en panne");
        verify(vehicules, never()).enregistrer(any());
        verifyNoInteractions(evenements);
    }

    @Test
    void refuseUnePanneSurUnVehiculeInconnu() {
        assertThatThrownBy(() -> service.declarerPanne(VEHICULE_ID))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Véhicule introuvable.");
        verifyNoInteractions(evenements);
    }

    @Test
    void refuseLaRemiseEnServiceDunVehiculeDisponible() {
        vehiculeVerrouille(DISPONIBLE);

        assertThatThrownBy(() -> service.remettreEnService(VEHICULE_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("Seul un véhicule en panne");
        verifyNoInteractions(recuperations);
    }

    @Test
    void refuseLaRemiseEnServiceTantQueLaRecuperationEstEnAttente() {
        Vehicule vehicule = vehiculeVerrouille(EN_PANNE);
        when(recuperations.existePour(VEHICULE_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.remettreEnService(VEHICULE_ID))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("récupération");
        assertThat(vehicule.getEtat()).isEqualTo(EN_PANNE);
        verify(vehicules, never()).enregistrer(any());
    }

    @Test
    void remetEnServiceApresRecuperation() {
        Vehicule vehicule = vehiculeVerrouille(EN_PANNE);
        when(vehicules.enregistrer(any())).thenAnswer(appel -> appel.getArgument(0));

        Vehicule remis = service.remettreEnService(VEHICULE_ID);

        assertThat(remis.getEtat()).isEqualTo(DISPONIBLE);
        verify(vehicules).enregistrer(vehicule);
    }

    private Vehicule vehiculeVerrouille(EtatVehicule etat) {
        Vehicule vehicule = new Vehicule(VEHICULE_ID, "Renault", "Clio", "Hybride", "Bleu", "AB-123-CD",
                LocalDate.of(2024, 6, 3), etat);
        when(vehicules.verrouiller(VEHICULE_ID)).thenReturn(Optional.of(vehicule));
        return vehicule;
    }
}
