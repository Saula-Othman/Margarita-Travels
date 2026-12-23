package tn.esprit.mrgarita.payment.finance;

import org.springframework.data.jpa.repository.*;
import java.util.List;

public interface Notices extends JpaRepository<Notice,String> {
    List<Notice> findTop100ByUserIdOrderByCreatedAtDesc(String owner);
    List<Notice> findTop25BySentAtIsNullAndRecipientIsNotNullAndAttemptsLessThanOrderByCreatedAt(int limit);
}
