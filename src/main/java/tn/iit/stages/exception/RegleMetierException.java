package tn.iit.stages.exception;

/** Demande bien formée mais refusée par une règle de gestion. */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
