package fr.ecole.location.commun.web;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.commun.exception.ValidationMetierException;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduit les exceptions en réponses HTTP. Les contrôleurs n'ont aucun try/catch.
 */
@RestControllerAdvice
public class GestionErreurs {
    private final MessageSource messages;

    public GestionErreurs(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(IntrouvableException.class)
    public ResponseEntity<Erreur> introuvable(IntrouvableException exception) {
        return reponse(HttpStatus.NOT_FOUND, exception.getMessage(), null);
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<Erreur> conflit(ConflitException exception) {
        return reponse(HttpStatus.CONFLICT, exception.getMessage(), null);
    }

    @ExceptionHandler(ValidationMetierException.class)
    public ResponseEntity<Erreur> validation(ValidationMetierException exception) {
        return reponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Erreur> saisieInvalide(MethodArgumentNotValidException exception) {
        Map<String, String> champs = new LinkedHashMap<>();
        for (FieldError erreur : exception.getBindingResult().getFieldErrors()) {
            champs.putIfAbsent(erreur.getField(), messages.getMessage(erreur, Locale.FRANCE));
        }
        return reponse(HttpStatus.BAD_REQUEST, "La saisie contient des erreurs.", champs);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Erreur> corpsIllisible(HttpMessageNotReadableException exception) {
        return reponse(HttpStatus.BAD_REQUEST, "Le corps de la requête est illisible ou mal formé.", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Erreur> parametreInvalide(MethodArgumentTypeMismatchException exception) {
        return reponse(HttpStatus.BAD_REQUEST, "Le paramètre « " + exception.getName() + " » est invalide.", null);
    }

    /** Filet de sécurité : deux créations simultanées passent la vérification métier, la base tranche. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Erreur> violationIntegrite(DataIntegrityViolationException exception) {
        return reponse(HttpStatus.CONFLICT, "Cette donnée existe déjà ou contredit une contrainte de la base.", null);
    }

    private static ResponseEntity<Erreur> reponse(HttpStatus statut, String message, Map<String, String> champs) {
        return ResponseEntity.status(statut).body(new Erreur(statut.value(), message, champs));
    }
}
