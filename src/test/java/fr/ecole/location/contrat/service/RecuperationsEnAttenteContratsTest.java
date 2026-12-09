package fr.ecole.location.contrat.service;

import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecuperationsEnAttenteContratsTest {
    private final ContratsBdd contrats = mock(ContratsBdd.class);
    private final RecuperationsEnAttenteContrats recuperations = new RecuperationsEnAttenteContrats(contrats);

    @Test
    void delegueALaRequeteDesContrats() {
        when(contrats.existeRecuperationEnAttente(20L)).thenReturn(true);

        assertThat(recuperations.existePour(20L)).isTrue();
        assertThat(recuperations.existePour(21L)).isFalse();
    }
}
