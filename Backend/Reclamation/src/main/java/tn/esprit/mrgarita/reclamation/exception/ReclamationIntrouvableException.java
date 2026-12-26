package tn.esprit.mrgarita.reclamation.exception;

public class ReclamationIntrouvableException extends RuntimeException {
    public ReclamationIntrouvableException(long id) {
        super("Réclamation " + id + " introuvable.");
    }
}
