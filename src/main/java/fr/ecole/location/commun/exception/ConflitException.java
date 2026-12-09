package fr.ecole.location.commun.exception;

/** Doublon, chevauchement ou état incompatible avec l'opération demandée (409). */
public class ConflitException extends RegleMetierException {
    public ConflitException(String message) {
        super(message);
    }
}
