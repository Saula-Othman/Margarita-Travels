package tn.esprit.mrgarita.reclamation.repository;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import tn.esprit.mrgarita.reclamation.dto.FiltreReclamation;
import tn.esprit.mrgarita.reclamation.entity.Categorie;
import tn.esprit.mrgarita.reclamation.entity.Reclamation;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ReclamationRepositoryTest {
    @Autowired
    private ReclamationRepository reclamations;

    @Autowired
    private ReponseRepository reponses;

    @Test
    void filtreSelonLeProprietaireEtTraiteLePourcentageCommeDuTexte() {
        reclamations.save(reclamation("client-1", "Erreur 5%"));
        reclamations.save(reclamation("client-1", "Erreur 50"));
        reclamations.save(reclamation("client-2", "Erreur 5%"));
        var filtre = new FiltreReclamation(StatutReclamation.EN_ATTENTE, null, Categorie.PAIEMENT, "5%", "e6ec599a-693a-423c-b52d-5d29f5d645b5");

        var page = reclamations.findAll(ReclamationSpecifications.filtrer(filtre, "client-1", false),
                PageRequest.ofSize(10));

        assertThat(page.getContent()).extracting(Reclamation::getSujet).containsExactly("Erreur 5%");
    }

    @Test
    void persisteLesReponsesEtLesSupprimeAvecLaReclamation() {
        var reclamation = reclamations.save(reclamation("client-1", "Paiement"));
        reponses.save(reclamation.ajouterReponse("agent-1", "Réponse", Instant.now()));
        reponses.flush();
        assertThat(reponses.findByReclamationIdOrderByDateReponseAscIdAsc(reclamation.getId())).hasSize(1);

        reclamations.delete(reclamation);
        reclamations.flush();
        assertThat(reponses.findByReclamationIdOrderByDateReponseAscIdAsc(reclamation.getId())).isEmpty();
    }

    private Reclamation reclamation(String client, String sujet) {
        return new Reclamation(client, sujet, "Description", Categorie.PAIEMENT, "e6ec599a-693a-423c-b52d-5d29f5d645b5", Instant.now());
    }
}
