package tn.esprit.mrgarita.booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;

public interface CancellationPolicyRepository extends JpaRepository<CancellationPolicy, String> {
}
