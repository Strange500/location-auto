package fr.ecole.location.client.service;

import java.time.LocalDate;
import java.util.Optional;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.IntrouvableException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientServiceImplTest {
    private final ClientsBdd clients = mock(ClientsBdd.class);
    private final ClientServiceImpl service = new ClientServiceImpl(clients);

    @Test
    void creeUnClientEtNormaliseLePermis() {
        when(clients.enregistrer(any())).thenAnswer(appel -> appel.getArgument(0));

        service.creer(Client.nouveau(" Moreau ", "Camille ", LocalDate.of(1990, 3, 5), " permis-01 ", " Lyon"));

        ArgumentCaptor<Client> enregistre = ArgumentCaptor.forClass(Client.class);
        verify(clients).enregistrer(enregistre.capture());
        assertThat(enregistre.getValue().getNom()).isEqualTo("Moreau");
        assertThat(enregistre.getValue().getPrenom()).isEqualTo("Camille");
        assertThat(enregistre.getValue().getNumeroPermis()).isEqualTo("PERMIS-01");
        assertThat(enregistre.getValue().getAdresse()).isEqualTo("Lyon");
    }

    @Test
    void trouveUnClientExistant() {
        Client client = new Client(7L, "Moreau", "Camille", LocalDate.of(1990, 3, 5), "PERMIS-01", "Lyon");
        when(clients.trouver(7L)).thenReturn(Optional.of(client));

        assertThat(service.trouver(7L)).isSameAs(client);
    }

    @Test
    void refuseUnClientInconnu() {
        assertThatThrownBy(() -> service.trouver(7L))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage("Client introuvable.");
    }
}
