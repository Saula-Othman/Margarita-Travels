package tn.esprit.mrgarita.booking.service;

import tn.esprit.mrgarita.booking.dto.BookingRequest;
import tn.esprit.mrgarita.booking.dto.BookingResponse;
import tn.esprit.mrgarita.booking.dto.CancellationResponse;
import tn.esprit.mrgarita.booking.entity.BookingStatus;

import java.util.List;

public interface BookingService {

    /** Takes the seats in Cataloge, then saves the booking as PENDING until it is paid. */
    BookingResponse create(BookingRequest request);

    BookingResponse get(String id);

    List<BookingResponse> listByUser(String userId);

    List<BookingResponse> list();

    BookingResponse updateStatus(String id, BookingStatus status);

    /**
     * If the client paid while the booking was being cancelled, the money is given back in full.
     * A payment.done received twice changes nothing: Payment refunds a booking only once.
     */
    void confirmPaid(String id);

    /** The client did not choose to cancel, so the installments already paid are given back in full. */
    BookingResponse cancelAfterFailedPayment(String id);

    /** The client cancels: the seats go back, and the policy decides the refund. */
    CancellationResponse cancel(String id);
}
