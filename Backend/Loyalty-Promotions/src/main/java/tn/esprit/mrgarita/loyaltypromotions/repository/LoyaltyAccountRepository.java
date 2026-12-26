package tn.esprit.mrgarita.loyaltypromotions.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;

public interface LoyaltyAccountRepository extends JpaRepository<LoyaltyAccount, String> {
}
