package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reviews.entity.Criterion;

import java.util.List;

public interface CriterionRepository extends JpaRepository<Criterion, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Criterion> findByActiveTrueOrderByNameAsc();
}
