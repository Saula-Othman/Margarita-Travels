package tn.esprit.mrgarita.loyaltypromotions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;
import tn.esprit.mrgarita.loyaltypromotions.entity.ProcessedEvent;
import tn.esprit.mrgarita.loyaltypromotions.repository.BookingPointsRepository;
import tn.esprit.mrgarita.loyaltypromotions.repository.LoyaltyAccountRepository;
import tn.esprit.mrgarita.loyaltypromotions.repository.ProcessedEventRepository;

@ExtendWith(MockitoExtension.class)
class LoyaltyServiceTest {

    @Mock
    private LoyaltyAccountRepository accountRepository;
    @Mock
    private ProcessedEventRepository processedEventRepository;
    @Mock
    private BookingPointsRepository bookingPointsRepository;

    private LoyaltyService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new LoyaltyServiceImpl(accountRepository, processedEventRepository, bookingPointsRepository, clock, BigDecimal.TEN);
    }

    private static EventEnvelope<PaymentDoneData> paymentDone(String eventId, String userId, String amount) {
        return new EventEnvelope<>(eventId, "payment.done", Instant.now(),
                new PaymentDoneData(1L, "5", userId, new BigDecimal(amount)));
    }

    @Test
    void pointsAreRoundedDown() {
        assertThat(service.pointsFor(new BigDecimal("259.90"))).isEqualTo(25);
        assertThat(service.pointsFor(new BigDecimal("9.99"))).isZero();
        assertThat(service.pointsFor(null)).isZero();
    }

    @Test
    void firstPaymentCreatesTheAccount() {
        when(processedEventRepository.existsById("e1")).thenReturn(false);
        when(accountRepository.findById("2")).thenReturn(Optional.empty());

        long earned = service.handlePaymentDone(paymentDone("e1", "2", "120.00"));

        assertThat(earned).isEqualTo(12);
        ArgumentCaptor<LoyaltyAccount> saved = ArgumentCaptor.forClass(LoyaltyAccount.class);
        verify(accountRepository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo("2");
        assertThat(saved.getValue().getPoints()).isEqualTo(12);
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void paymentAddsToExistingBalance() {
        LoyaltyAccount account = LoyaltyAccount.builder().userId("2").points(30).build();
        when(processedEventRepository.existsById("e2")).thenReturn(false);
        when(accountRepository.findById("2")).thenReturn(Optional.of(account));

        service.handlePaymentDone(paymentDone("e2", "2", "50"));

        assertThat(account.getPoints()).isEqualTo(35);
    }

    @Test
    void duplicateEventIsIgnored() {
        when(processedEventRepository.existsById("e1")).thenReturn(true);

        long earned = service.handlePaymentDone(paymentDone("e1", "2", "120.00"));

        assertThat(earned).isZero();
        verify(accountRepository, never()).save(any());
    }

    @Test
    void userWithoutPaymentHasZeroPoints() {
        when(accountRepository.findById("99")).thenReturn(Optional.empty());

        assertThat(service.getAccount("99").points()).isZero();
        assertThat(service.getAccount("99").userId()).isEqualTo("99");
    }
}
