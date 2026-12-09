package fr.ecole.location.commun.exception;

/**
 * Refus d'une règle métier. Chaque sous-classe correspond à un code HTTP,
 * traduit par {@link fr.ecole.location.commun.web.GestionErreurs}.
 */
public abstract class RegleMetierException extends RuntimeException {
    protected RegleMetierException(String message) {
        super(message);
    }
}
