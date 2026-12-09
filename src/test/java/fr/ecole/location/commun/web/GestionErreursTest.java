package fr.ecole.location.commun.web;

import java.util.Locale;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.commun.exception.ValidationMetierException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GestionErreursTest {
    private final GestionErreurs gestion = new GestionErreurs(messages());

    @Test
    void traduitIntrouvableEn404() {
        ResponseEntity<Erreur> reponse = gestion.introuvable(new IntrouvableException("Client introuvable."));

        assertThat(reponse.getStatusCode().value()).isEqualTo(404);
        assertThat(reponse.getBody()).isEqualTo(new Erreur(404, "Client introuvable.", null));
    }

    @Test
    void traduitConflitEn409() {
        ResponseEntity<Erreur> reponse = gestion.conflit(new ConflitException("Ce véhicule est en panne."));

        assertThat(reponse.getStatusCode().value()).isEqualTo(409);
        assertThat(reponse.getBody()).isEqualTo(new Erreur(409, "Ce véhicule est en panne.", null));
    }

    @Test
    void traduitValidationEn400() {
        ResponseEntity<Erreur> reponse = gestion.validation(
                new ValidationMetierException("La fin doit être postérieure au début."));

        assertThat(reponse.getStatusCode().value()).isEqualTo(400);
        assertThat(reponse.getBody().message()).isEqualTo("La fin doit être postérieure au début.");
    }

    @Test
    void traduitUneSaisieInvalideEn400AvecLesChampsEnErreur() throws Exception {
        BeanPropertyBindingResult resultat = new BeanPropertyBindingResult(new Object(), "nouveauClient");
        resultat.addError(new FieldError("nouveauClient", "nom", null, false,
                new String[]{"NotBlank.nouveauClient.nom", "NotBlank"}, null, "must not be blank"));
        resultat.addError(new FieldError("nouveauClient", "numeroPermis", null, false,
                new String[]{"Pattern"}, null, "Utilisez des lettres, chiffres, espaces ou tirets."));
        MethodParameter parametre = new MethodParameter(
                GestionErreursTest.class.getDeclaredMethod("cible", Object.class), 0);

        ResponseEntity<Erreur> reponse = gestion.saisieInvalide(new MethodArgumentNotValidException(parametre, resultat));

        assertThat(reponse.getStatusCode().value()).isEqualTo(400);
        assertThat(reponse.getBody().champs())
                .containsEntry("nom", "Ce champ est obligatoire.")
                .containsEntry("numeroPermis", "Utilisez des lettres, chiffres, espaces ou tirets.");
    }

    @Test
    void traduitUneViolationDIntegriteEn409SansExposerLeMessageSql() {
        ResponseEntity<Erreur> reponse = gestion.violationIntegrite(
                new DataIntegrityViolationException("duplicate key value violates unique constraint uq_client_permis"));

        assertThat(reponse.getStatusCode().value()).isEqualTo(409);
        assertThat(reponse.getBody().message()).doesNotContain("duplicate", "uq_client_permis");
        assertThat(reponse.getBody().champs()).isNull();
    }

    @SuppressWarnings("unused")
    private void cible(Object corps) {
        // Méthode factice : sert seulement à construire le MethodParameter de l'exception.
    }

    private static StaticMessageSource messages() {
        StaticMessageSource messages = new StaticMessageSource();
        messages.addMessage("NotBlank", Locale.FRANCE, "Ce champ est obligatoire.");
        return messages;
    }
}
