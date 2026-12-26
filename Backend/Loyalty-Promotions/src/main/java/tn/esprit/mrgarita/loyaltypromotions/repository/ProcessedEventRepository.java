package tn.esprit.mrgarita.loyaltypromotions.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.loyaltypromotions.entity.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
