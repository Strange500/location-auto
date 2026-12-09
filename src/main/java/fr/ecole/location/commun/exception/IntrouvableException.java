package fr.ecole.location.commun.exception;

/** La ressource demandée n'existe pas (404). */
public class IntrouvableException extends RegleMetierException {
    public IntrouvableException(String message) {
        super(message);
    }
}
