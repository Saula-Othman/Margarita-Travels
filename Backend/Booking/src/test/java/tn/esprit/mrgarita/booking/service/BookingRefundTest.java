package tn.esprit.mrgarita.booking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.mrgarita.booking.client.CatalogueClient;
import tn.esprit.mrgarita.booking.dto.CancellationResponse;
import tn.esprit.mrgarita.booking.entity.Booking;
import tn.esprit.mrgarita.booking.entity.BookingItem;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.messaging.BookingEventPublisher;
import tn.esprit.mrgarita.booking.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingRefundTest {

    private final BookingRepository repository = mock(BookingRepository.class);
    private final CatalogueClient catalogue = mock(CatalogueClient.class);
    private final BookingEventPublisher publisher = mock(BookingEventPublisher.class);
    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(repository, mock(CancellationPolicyService.class), catalogue, publisher);
        when(repository.saveAndFlush(any(Booking.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void paidBookingIsRefundedWithThePolicy() {
        Booking booking = booking(BookingStatus.CONFIRMED, 60);

        CancellationResponse response = service.cancel("b1");

        assertEquals(80, response.refundPercent());
        assertEquals(new BigDecimal("80.00"), response.refundAmount());
        verify(publisher).publishCancelled(booking, 80);
    }

    @Test
    void cancellationAfterTheDeadlineGivesNothingBack() {
        Booking booking = booking(BookingStatus.CONFIRMED, 1);

        assertEquals(0, service.cancel("b1").refundPercent());
        verify(publisher).publishCancelled(booking, 0);
    }

    @Test
    void pendingBookingSendsThePolicyForInstallmentsAlreadyPaid() {
        Booking booking = booking(BookingStatus.PENDING, 60);

        assertEquals(0, service.cancel("b1").refundPercent());
        verify(publisher).publishCancelled(booking, 80);
    }

    @Test
    void failedPaymentGivesEverythingBack() {
        Booking booking = booking(BookingStatus.PENDING, 1);

        service.cancelAfterFailedPayment("b1");

        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(publisher).publishCancelled(booking, 100);
    }

    @Test
    void refundAfterCancellationReleasesTheSeatsOnlyOnce() {
        Booking booking = booking(BookingStatus.CONFIRMED, 60);

        service.cancel("b1");
        service.updateStatus("b1", BookingStatus.REFUNDED);

        assertEquals(BookingStatus.REFUNDED, booking.getStatus());
        verify(catalogue, times(1)).releaseSeats(eq("1"), any());
        verify(publisher, times(1)).publishCancelled(any(), anyInt());
    }

    @Test
    void refundMadeByStaffInPaymentDoesNotAskForAnotherRefund() {
        Booking booking = booking(BookingStatus.CONFIRMED, 60);

        service.updateStatus("b1", BookingStatus.REFUNDED);

        assertEquals(BookingStatus.REFUNDED, booking.getStatus());
        verify(catalogue, times(1)).releaseSeats(eq("1"), any());
        verify(publisher, never()).publishCancelled(any(), anyInt());
    }

    @Test
    void cancelledBookingCannotBeCancelledAgain() {
        booking(BookingStatus.CANCELLED, 60);

        assertThrows(InvalidBookingStatusException.class, () -> service.cancel("b1"));
        verify(publisher, never()).publishCancelled(any(), anyInt());
    }

    @Test
    void paymentReceivedAfterTheCancellationIsRefundedInFull() {
        Booking booking = booking(BookingStatus.CANCELLED, 60);

        service.confirmPaid("b1");

        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(publisher).publishCancelled(booking, 100);
    }

    @Test
    void paymentConfirmsThePendingBooking() {
        Booking booking = booking(BookingStatus.PENDING, 60);

        service.confirmPaid("b1");

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        verify(publisher, never()).publishCancelled(any(), anyInt());
    }

    @Test
    void finishedTripIsAnnouncedOnlyOnce() {
        Booking booking = booking(BookingStatus.CONFIRMED, -5);

        service.updateStatus("b1", BookingStatus.COMPLETED);
        service.updateStatus("b1", BookingStatus.COMPLETED);

        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        verify(publisher, times(1)).publishCompleted(booking);
        verify(catalogue, never()).releaseSeats(any(), any());
    }

    @Test
    void unpaidOrCancelledTripCannotBeCompleted() {
        booking(BookingStatus.PENDING, -5);
        assertThrows(InvalidBookingStatusException.class, () -> service.updateStatus("b1", BookingStatus.COMPLETED));

        booking(BookingStatus.CANCELLED, -5);
        assertThrows(InvalidBookingStatusException.class, () -> service.updateStatus("b1", BookingStatus.COMPLETED));
        verify(publisher, never()).publishCompleted(any());
    }

    private Booking booking(BookingStatus status, int daysBeforeDeparture) {
        BookingItem item = BookingItem.builder().id("i1").offerId("1").quantity(1)
                .unitPrice(new BigDecimal("100")).startDate(LocalDate.now().plusDays(daysBeforeDeparture)).build();
        Booking booking = Booking.builder().id("b1").userId("u1").status(status).totalPrice(new BigDecimal("100"))
                .cancellationPolicy(CancellationPolicy.builder().id("p1").deadlineHours(48).refundPercent(80).build())
                .items(new ArrayList<>(List.of(item))).build();
        when(repository.findById("b1")).thenReturn(Optional.of(booking));
        return booking;
    }
}
