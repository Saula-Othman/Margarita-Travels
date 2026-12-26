package tn.esprit.mrgarita.reclamation.entity;

public enum StatutReclamation {
    EN_ATTENTE,
    EN_COURS,
    RESOLUE,
    REJETEE;

    public boolean peutEvoluerVers(StatutReclamation suivant) {
        return switch (this) {
            case EN_ATTENTE -> suivant == EN_COURS || suivant == REJETEE;
            case EN_COURS -> suivant == RESOLUE || suivant == REJETEE;
            case RESOLUE, REJETEE -> false;
        };
    }

    public boolean estCloturee() {
        return this == RESOLUE || this == REJETEE;
    }
}
