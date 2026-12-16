package fr.ecole.location.client.service;

import java.time.LocalDate;
import java.util.List;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Le décorateur vérifie l'unicité, puis délègue à l'implémentation de base. */
class ClientServiceValidantTest {
    private static final LocalDate NAISSANCE = LocalDate.of(1990, 3, 5);

    private final ClientService delegue = mock(ClientService.class);
    private final ClientsBdd clients = mock(ClientsBdd.class);
    private final ClientServiceValidant service = new ClientServiceValidant(delegue, clients);

    @Test
    void refuseUnClientDejaExistant() {
        when(clients.existeIdentite("Moreau", "Camille", NAISSANCE)).thenReturn(true);

        assertThatThrownBy(() -> service.creer(nouveau("PERMIS-02")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("nom, ce prénom et cette date de naissance");
        verify(delegue, never()).creer(any());
    }

    @Test
    void neVerifiePasLePermisSiLIdentiteEstDejaPrise() {
        when(clients.existeIdentite("Moreau", "Camille", NAISSANCE)).thenReturn(true);

        assertThatThrownBy(() -> service.creer(nouveau("PERMIS-02"))).isInstanceOf(ConflitException.class);
        verify(clients, never()).existePermis(any());
    }

    @Test
    void refuseUnPermisDejaUtilise() {
        when(clients.existePermis("PERMIS-01")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(nouveau("PERMIS-01")))
                .isInstanceOf(ConflitException.class)
                .hasMessageContaining("permis");
        verify(delegue, never()).creer(any());
    }

    @Test
    void verifieLUniciteSurLesValeursNormalisees() {
        service.creer(Client.nouveau(" Moreau ", " Camille", NAISSANCE, " permis-01 ", "Lyon"));

        verify(clients).existeIdentite("Moreau", "Camille", NAISSANCE);
        verify(clients).existePermis("PERMIS-01");
    }

    @Test
    void delegueLaCreationSiAucunDoublon() {
        Client nouveau = nouveau("PERMIS-01");
        Client cree = new Client(7L, "Moreau", "Camille", NAISSANCE, "PERMIS-01", "Lyon");
        when(delegue.creer(nouveau)).thenReturn(cree);

        assertThat(service.creer(nouveau)).isSameAs(cree);
    }

    @Test
    void delegueLaLectureSansVerification() {
        Client client = new Client(7L, "Moreau", "Camille", NAISSANCE, "PERMIS-01", "Lyon");
        when(delegue.trouver(7L)).thenReturn(client);
        when(delegue.lister()).thenReturn(List.of(client));

        assertThat(service.trouver(7L)).isSameAs(client);
        assertThat(service.lister()).containsExactly(client);
        verifyNoInteractions(clients);
    }

    private static Client nouveau(String permis) {
        return Client.nouveau("Moreau", "Camille", NAISSANCE, permis, "Lyon");
    }
}
