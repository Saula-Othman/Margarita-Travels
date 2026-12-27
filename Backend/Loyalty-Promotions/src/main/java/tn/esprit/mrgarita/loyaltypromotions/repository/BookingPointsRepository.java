package tn.esprit.mrgarita.loyaltypromotions.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.loyaltypromotions.entity.BookingPoints;

public interface BookingPointsRepository extends JpaRepository<BookingPoints, String> {
}
