package tn.esprit.mrgarita.loyaltypromotions.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;
import tn.esprit.mrgarita.loyaltypromotions.entity.ProcessedEvent;
import tn.esprit.mrgarita.loyaltypromotions.exception.NotFoundException;
import tn.esprit.mrgarita.loyaltypromotions.repository.LoyaltyAccountRepository;
import tn.esprit.mrgarita.loyaltypromotions.repository.ProcessedEventRepository;

@Service
@Slf4j
public class LoyaltyService {

    private final LoyaltyAccountRepository accountRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final Clock clock;
    /** Amount (TND) that earns one point. Default: 1 point per 10 TND. */
    private final BigDecimal amountPerPoint;

    public LoyaltyService(LoyaltyAccountRepository accountRepository,
                          ProcessedEventRepository processedEventRepository,
                          Clock clock,
                          @Value("${loyalty.points.amount-per-point:10}") BigDecimal amountPerPoint) {
        this.accountRepository = accountRepository;
        this.processedEventRepository = processedEventRepository;
        this.clock = clock;
        this.amountPerPoint = amountPerPoint;
    }

    @Transactional(readOnly = true)
    public LoyaltyAccountResponse getAccount(String userId) {
        return accountRepository.findById(userId)
                .map(LoyaltyAccountResponse::from)
                .orElseThrow(() -> new NotFoundException("Loyalty account for user " + userId + " not found"));
    }

    /** Points earned for a paid amount, rounded down. */
    public long pointsFor(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return 0;
        }
        return amount.divide(amountPerPoint, 0, RoundingMode.FLOOR).longValue();
    }

    /**
     * Credits the points of a payment.done event. The account is created on the
     * first payment. Returns the points added, or 0 when the event was already
     * handled or earns nothing.
     */
    @Transactional
    public long handlePaymentDone(EventEnvelope<PaymentDoneData> event) {
        PaymentDoneData data = event.data();
        if (data == null || data.userId() == null || data.userId().isBlank()) {
            throw new IllegalArgumentException("payment.done " + event.eventId() + " has no userId");
        }
        if (event.eventId() != null && processedEventRepository.existsById(event.eventId())) {
            log.info("payment.done {} already handled, skipped", event.eventId());
            return 0;
        }

        long earned = pointsFor(data.amount());
        if (earned > 0) {
            LoyaltyAccount account = accountRepository.findById(data.userId())
                    .orElseGet(() -> LoyaltyAccount.builder().userId(data.userId()).points(0).build());
            account.addPoints(earned);
            accountRepository.save(account);
        }
        if (event.eventId() != null) {
            processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now(clock)));
        }
        log.info("payment {} : {} points for user {}", data.paymentId(), earned, data.userId());
        return earned;
    }
}
