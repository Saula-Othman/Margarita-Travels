package tn.esprit.mrgarita.reclamation.entity;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static tn.esprit.mrgarita.reclamation.entity.StatutReclamation.*;

class StatutReclamationTest {
    @Test
    void appliqueLesTransitionsAutorisees() {
        assertEquals(Set.of(EN_COURS, REJETEE), destinationsDepuis(EN_ATTENTE));
        assertEquals(Set.of(RESOLUE, REJETEE), destinationsDepuis(EN_COURS));
        assertEquals(Set.of(), destinationsDepuis(RESOLUE));
        assertEquals(Set.of(), destinationsDepuis(REJETEE));
    }

    @Test
    void reconnaitLesStatutsDeCloture() {
        var clotures = EnumSet.allOf(StatutReclamation.class);
        clotures.removeIf(statut -> !statut.estCloturee());
        assertEquals(Set.of(RESOLUE, REJETEE), clotures);
    }

    private Set<StatutReclamation> destinationsDepuis(StatutReclamation origine) {
        var destinations = EnumSet.allOf(StatutReclamation.class);
        destinations.removeIf(suivant -> !origine.peutEvoluerVers(suivant));
        return destinations;
    }
}
