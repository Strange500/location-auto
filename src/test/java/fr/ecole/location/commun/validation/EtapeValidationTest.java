package fr.ecole.location.commun.validation;

import java.util.ArrayList;
import java.util.List;

import fr.ecole.location.commun.exception.ConflitException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Mécanique de la chaîne de responsabilité, indépendamment des règles métier. */
class EtapeValidationTest {
    private final List<String> executees = new ArrayList<>();

    @Test
    void executeLesEtapesDansLOrdreDAjout() {
        etape("A", false).puis(etape("B", false)).puis(etape("C", false)).valider("objet");

        assertThat(executees).containsExactly("A", "B", "C");
    }

    @Test
    void sArreteALaPremiereRegleNonRespectee() {
        EtapeValidation<String> chaine = etape("A", false).puis(etape("B", true)).puis(etape("C", false));

        assertThatThrownBy(() -> chaine.valider("objet"))
                .isInstanceOf(ConflitException.class)
                .hasMessage("B refuse");
        assertThat(executees).containsExactly("A", "B");
    }

    @Test
    void uneChaineConstruiteSeReutilise() {
        EtapeValidation<String> chaine = etape("A", false).puis(etape("B", false));

        chaine.valider("premier");
        chaine.valider("second");

        assertThat(executees).containsExactly("A", "B", "A", "B");
    }

    @Test
    void refuseDeValiderUnObjetNul() {
        assertThatThrownBy(() -> etape("A", false).valider(null))
                .isInstanceOf(NullPointerException.class);
        assertThat(executees).isEmpty();
    }

    private EtapeValidation<String> etape(String nom, boolean refuse) {
        return new EtapeValidation<>() {
            @Override
            protected void verifier(String objet) {
                executees.add(nom);
                if (refuse) {
                    throw new ConflitException(nom + " refuse");
                }
            }
        };
    }
}
