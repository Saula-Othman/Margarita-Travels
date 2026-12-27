package tn.esprit.mrgarita.reclamation.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reclamation.entity.Reponse;

public interface ReponseRepository extends JpaRepository<Reponse, Long> {
    List<Reponse> findByReclamationIdInOrderByDateReponseAscIdAsc(Collection<Long> reclamationIds);

    List<Reponse> findByReclamationIdOrderByDateReponseAscIdAsc(long reclamationId);
}
