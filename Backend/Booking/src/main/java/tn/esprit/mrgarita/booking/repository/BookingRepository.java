package tn.esprit.mrgarita.booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.booking.entity.Booking;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, String> {

    List<Booking> findByClientId(String clientId);

    boolean existsByCancellationPolicyId(String cancellationPolicyId);
}
