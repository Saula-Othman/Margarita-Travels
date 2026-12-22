package tn.esprit.mrgarita.payment.finance;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface Schedules extends JpaRepository<Schedule,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Schedule> findByBookingId(Long bookingId);

    @Query("select s from Schedule s where s.cancelledAt is null and s.paid < s.parts")
    List<Schedule> open();
}
