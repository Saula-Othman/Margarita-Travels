package tn.esprit.mrgarita.reclamation.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import tn.esprit.mrgarita.reclamation.entity.Reclamation;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

public interface ReclamationRepository extends JpaRepository<Reclamation, Long>,
        JpaSpecificationExecutor<Reclamation> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reclamation r where r.id = :id")
    Optional<Reclamation> verrouiller(@Param("id") long id);

    @Query("select r.statut as statut, count(r) as total from Reclamation r group by r.statut")
    List<TotalParStatut> compterParStatut();

    interface TotalParStatut {
        StatutReclamation getStatut();
        long getTotal();
    }
}
