package tn.esprit.mrgarita.loyaltypromotions.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.loyaltypromotions.dto.BookingCancelledData;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;
import tn.esprit.mrgarita.loyaltypromotions.entity.BookingPoints;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;
import tn.esprit.mrgarita.loyaltypromotions.entity.ProcessedEvent;
import tn.esprit.mrgarita.loyaltypromotions.repository.BookingPointsRepository;
import tn.esprit.mrgarita.loyaltypromotions.repository.LoyaltyAccountRepository;
import tn.esprit.mrgarita.loyaltypromotions.repository.ProcessedEventRepository;

@Service
@Slf4j
public class LoyaltyServiceImpl implements LoyaltyService {

    private final LoyaltyAccountRepository accountRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final BookingPointsRepository bookingPointsRepository;
    private final Clock clock;
    /** Amount (TND) that earns one point. Default: 1 point per 10 TND. */
    private final BigDecimal amountPerPoint;

    public LoyaltyServiceImpl(LoyaltyAccountRepository accountRepository,
                          ProcessedEventRepository processedEventRepository,
                          BookingPointsRepository bookingPointsRepository,
                          Clock clock,
                          @Value("${loyalty.points.amount-per-point:10}") BigDecimal amountPerPoint) {
        this.accountRepository = accountRepository;
        this.processedEventRepository = processedEventRepository;
        this.bookingPointsRepository = bookingPointsRepository;
        this.clock = clock;
        this.amountPerPoint = amountPerPoint;
    }

    @Override
    @Transactional(readOnly = true)
    public LoyaltyAccountResponse getAccount(String userId) {
        return accountRepository.findById(userId)
                .map(LoyaltyAccountResponse::from)
                // no payment yet: the account does not exist, the balance is simply 0
                .orElseGet(() -> new LoyaltyAccountResponse(userId, 0, null));
    }

    @Override
    public long pointsFor(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return 0;
        }
        return amount.divide(amountPerPoint, 0, RoundingMode.FLOOR).longValue();
    }

    @Override
    @Transactional
    public long handlePaymentDone(EventEnvelope<PaymentDoneData> event) {
        PaymentDoneData data = event.data();
        if (data == null || isBlank(data.userId())) {
            // retrying cannot repair the message, so it is skipped
            log.warn("payment.done {} has no userId, skipped", event.eventId());
            return 0;
        }
        if (alreadyHandled(event)) {
            return 0;
        }
        long earned = pointsFor(data.amount());
        if (earned > 0 && !isBlank(data.bookingId())) {
            earned = remember(data, earned);
        }
        if (earned > 0) {
            LoyaltyAccount account = accountRepository.findById(data.userId())
                    .orElseGet(() -> LoyaltyAccount.builder().userId(data.userId()).points(0).build());
            account.addPoints(earned);
            accountRepository.save(account);
        }
        markHandled(event);
        log.info("payment {} : {} points for user {}", data.paymentId(), earned, data.userId());
        return earned;
    }

    @Override
    @Transactional
    public long handleBookingCancelled(EventEnvelope<BookingCancelledData> event) {
        BookingCancelledData data = event.data();
        if (data == null || isBlank(data.bookingId()) || isBlank(data.userId())
                || data.refundPercent() == null || data.refundPercent() < 0 || data.refundPercent() > 100) {
            log.warn("booking.cancelled {} is not valid, skipped", event.eventId());
            return 0;
        }
        if (alreadyHandled(event)) {
            return 0;
        }
        // No row yet: the booking was not paid, or payment.done is late. The cancellation is
        // saved, so a late payment.done credits only what the client keeps.
        BookingPoints booking = bookingPointsRepository.findById(data.bookingId())
                .orElseGet(() -> BookingPoints.builder()
                        .bookingId(data.bookingId()).userId(data.userId()).points(0).build());
        long removed = 0;
        if (!booking.getUserId().equals(data.userId())) {
            log.warn("booking.cancelled {} names another user than the payment, skipped", event.eventId());
        } else if (booking.getRefundPercent() == null) {
            booking.setRefundPercent(data.refundPercent());
            bookingPointsRepository.save(booking);
            removed = booking.pointsToRemove();
        }
        if (removed > 0) {
            LoyaltyAccount account = accountRepository.findById(data.userId()).orElse(null);
            if (account != null) {
                account.removePoints(removed);
                accountRepository.save(account);
            }
        }
        markHandled(event);
        log.info("booking {} cancelled : {} points removed for user {}", data.bookingId(), removed, data.userId());
        return removed;
    }

    /** Saves the points of the booking. Returns the points to credit. */
    private long remember(PaymentDoneData data, long earned) {
        BookingPoints booking = bookingPointsRepository.findById(data.bookingId())
                .orElseGet(() -> BookingPoints.builder()
                        .bookingId(data.bookingId()).userId(data.userId()).build());
        if (booking.getPoints() > 0) {
            log.warn("booking {} already gave its points, skipped", data.bookingId());
            return 0;
        }
        booking.setUserId(data.userId());
        booking.setPoints(earned);
        bookingPointsRepository.save(booking);
        return earned - booking.pointsToRemove();
    }

    /** RabbitMQ can deliver the same message twice. */
    private boolean alreadyHandled(EventEnvelope<?> event) {
        if (event.eventId() != null && processedEventRepository.existsById(event.eventId())) {
            log.info("{} {} already handled, skipped", event.type(), event.eventId());
            return true;
        }
        return false;
    }

    private void markHandled(EventEnvelope<?> event) {
        if (event.eventId() != null) {
            processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now(clock)));
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
