package fr.ecole.location.commun.exception;

/** Saisie incohérente au regard des règles métier, par exemple une fin avant le début (400). */
public class ValidationMetierException extends RegleMetierException {
    public ValidationMetierException(String message) {
        super(message);
    }
}
