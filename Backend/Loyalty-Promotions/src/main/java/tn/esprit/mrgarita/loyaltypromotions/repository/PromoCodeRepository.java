package tn.esprit.mrgarita.loyaltypromotions.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.loyaltypromotions.entity.PromoCode;

public interface PromoCodeRepository extends JpaRepository<PromoCode, String> {
}
