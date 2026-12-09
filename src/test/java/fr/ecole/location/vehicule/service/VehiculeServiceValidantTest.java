package fr.ecole.location.vehicule.service;

import java.time.LocalDate;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VehiculeServiceValidantTest {
    private final VehiculeService delegue = mock(VehiculeService.class);
    private final VehiculesBdd vehicules = mock(VehiculesBdd.class);
    private final VehiculeServiceValidant service = new VehiculeServiceValidant(delegue, vehicules);

    @Test
    void refuseUneImmatriculationExistante() {
        when(vehicules.existeImmatriculation("AB-123-CD")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(nouveau("AB-123-CD")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("immatriculation");
        verify(delegue, never()).creer(any());
    }

    @Test
    void verifieLImmatriculationNormalisee() {
        service.creer(nouveau(" ab-123-cd "));

        verify(vehicules).existeImmatriculation("AB-123-CD");
    }

    @Test
    void delegueLaCreationEtLesActionsDePanne() {
        Vehicule nouveau = nouveau("AB-123-CD");

        service.creer(nouveau);
        service.declarerPanne(20L);
        service.remettreEnService(20L);

        verify(delegue).creer(nouveau);
        verify(delegue).declarerPanne(20L);
        verify(delegue).remettreEnService(20L);
    }

    @Test
    void delegueLesActionsDePanneSansVerification() {
        service.declarerPanne(20L);

        verifyNoInteractions(vehicules);
    }

    private static Vehicule nouveau(String immatriculation) {
        return Vehicule.nouveau("Renault", "Clio", "Hybride", "Bleu", immatriculation, LocalDate.of(2024, 6, 3));
    }
}
