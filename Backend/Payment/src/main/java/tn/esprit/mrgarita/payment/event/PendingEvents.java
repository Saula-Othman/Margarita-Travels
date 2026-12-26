package tn.esprit.mrgarita.payment.event;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingEvents extends JpaRepository<PendingEvent,Long> {
    List<PendingEvent> findTop50ByOrderByLastAttemptAscIdAsc();
}
