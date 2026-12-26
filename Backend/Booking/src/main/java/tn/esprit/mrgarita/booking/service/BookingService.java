package tn.esprit.mrgarita.booking.service;

import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.booking.client.CatalogueClient;
import tn.esprit.mrgarita.booking.dto.BookingItemRequest;
import tn.esprit.mrgarita.booking.dto.BookingItemResponse;
import tn.esprit.mrgarita.booking.dto.BookingRequest;
import tn.esprit.mrgarita.booking.dto.BookingResponse;
import tn.esprit.mrgarita.booking.dto.CancellationResponse;
import tn.esprit.mrgarita.booking.dto.OfferResponse;
import tn.esprit.mrgarita.booking.entity.Booking;
import tn.esprit.mrgarita.booking.entity.BookingItem;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.messaging.BookingEventPublisher;
import tn.esprit.mrgarita.booking.repository.BookingRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import tn.esprit.mrgarita.booking.dto.SeatsRequest;
import java.util.ArrayList;

@Slf4j
@Service
@Transactional
public class BookingService {

    /** The refund deadline must not depend on the clock of the server (UTC in Docker). */
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    private final BookingRepository bookingRepository;
    private final CancellationPolicyService cancellationPolicyService;
    private final CatalogueClient catalogueClient;
    private final BookingEventPublisher eventPublisher;

    public BookingService(BookingRepository bookingRepository,
                           CancellationPolicyService cancellationPolicyService,
                           CatalogueClient catalogueClient,
                           BookingEventPublisher eventPublisher) {
        this.bookingRepository = bookingRepository;
        this.cancellationPolicyService = cancellationPolicyService;
        this.catalogueClient = catalogueClient;
        this.eventPublisher = eventPublisher;
    }

    public BookingResponse create(BookingRequest request) {
        CancellationPolicy policy = cancellationPolicyService.findEntity(request.cancellationPolicyId());

        Booking booking = Booking.builder()
                .userId(request.userId())
                .status(BookingStatus.PENDING)
                .cancellationPolicy(policy)
                .build();

        List<BookingItem> reservedItems = new ArrayList<>();
        try {
            for (BookingItemRequest itemRequest : request.items()) {
                BookingItem item = toItemEntity(itemRequest);
                reserveSeats(item);
                reservedItems.add(item);
                addItem(booking, item);
            }

            booking.setTotalPrice(computeTotalPrice(booking.getItems()));
            return toResponse(bookingRepository.saveAndFlush(booking));
        } catch (RuntimeException ex) {
            // The database rolls back by itself, but Cataloge is another service: undo it by hand
            releaseSeats(reservedItems);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listByUser(String userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> list() {
        return bookingRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public BookingResponse updateStatus(String id, BookingStatus status) {
        Booking booking = findEntity(id);
        return changeStatus(booking, status, policyRefundPercent(booking));
    }

    /**
     * If the client paid while the booking was being cancelled, the money is given back in full.
     * A payment.done received twice changes nothing: Payment refunds a booking only once.
     */
    public void confirmPaid(String id) {
        Booking booking = findEntity(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            log.warn("Booking {} was paid after its cancellation: asking for a full refund", id);
            eventPublisher.publishCancelled(booking, 100);
            return;
        }
        changeStatus(booking, BookingStatus.CONFIRMED, 0);
    }

    /** The client did not choose to cancel, so the installments already paid are given back in full. */
    public BookingResponse cancelAfterFailedPayment(String id) {
        return changeStatus(findEntity(id), BookingStatus.CANCELLED, 100);
    }

    private BookingResponse changeStatus(Booking booking, BookingStatus status, int refundPercent) {
        BookingStatus oldStatus = booking.getStatus();

        if (!isActive(oldStatus) && isActive(status)) {
            throw new InvalidBookingStatusException(
                    "Booking " + booking.getId() + " is " + oldStatus + " and cannot become " + status);
        }

        if (status == BookingStatus.COMPLETED && oldStatus != BookingStatus.CONFIRMED
                && oldStatus != BookingStatus.COMPLETED) {
            throw new InvalidBookingStatusException(
                    "Booking " + booking.getId() + " is " + oldStatus + ": only a paid trip can be completed");
        }

        booking.setStatus(status);
        Booking saved = bookingRepository.saveAndFlush(booking);

        // Only an active booking still holds seats, so they are never released twice
        if (isActive(oldStatus) && (status == BookingStatus.CANCELLED || status == BookingStatus.REFUNDED)) {
            releaseSeats(saved.getItems());
        }
        if (isActive(oldStatus) && status == BookingStatus.CANCELLED) {
            eventPublisher.publishCancelled(saved, refundPercent);
        }
        if (oldStatus == BookingStatus.CONFIRMED && status == BookingStatus.COMPLETED) {
            eventPublisher.publishCompleted(saved);
        }
        return toResponse(saved);
    }

    public CancellationResponse cancel(String id) {
        Booking booking = findEntity(id);
        if (!isActive(booking.getStatus())) {
            throw new InvalidBookingStatusException(
                    "Booking " + id + " is " + booking.getStatus() + " and cannot be cancelled");
        }

        // A PENDING booking is not fully paid. If some installments are paid, only Payment knows
        // their amount: it applies the percentage of the event to them.
        int policyPercent = policyRefundPercent(booking);
        int refundPercent = booking.getStatus() == BookingStatus.CONFIRMED ? policyPercent : 0;
        BigDecimal refundAmount = booking.getTotalPrice()
                .multiply(BigDecimal.valueOf(refundPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        changeStatus(booking, BookingStatus.CANCELLED, policyPercent);
        return new CancellationResponse(id, BookingStatus.CANCELLED, refundPercent, refundAmount);
    }

    private int policyRefundPercent(Booking booking) {
        CancellationPolicy policy = booking.getCancellationPolicy();
        LocalDateTime deadline = departureDate(booking).atStartOfDay().minusHours(policy.getDeadlineHours());
        return LocalDateTime.now(TUNIS).isAfter(deadline) ? 0 : policy.getRefundPercent();
    }

    private boolean isActive(BookingStatus status) {
        return status == BookingStatus.PENDING || status == BookingStatus.CONFIRMED;
    }

    private void reserveSeats(BookingItem item) {
        try {
            catalogueClient.reserveSeats(item.getOfferId(), new SeatsRequest(item.getQuantity()));
        } catch (FeignException.Conflict ex) {
            // Another client took the last seats after our availability check
            throw new OfferUnavailableException("Not enough seats left for offer: " + item.getOfferId());
        }
    }

    private void releaseSeats(List<BookingItem> items) {
        for (BookingItem item : items) {
            try {
                catalogueClient.releaseSeats(item.getOfferId(), new SeatsRequest(item.getQuantity()));
            } catch (RuntimeException ex) {
                log.error("Could not release {} seat(s) of offer {}", item.getQuantity(), item.getOfferId(), ex);
            }
        }
    }

    /** The trip starts with its earliest item. */
    private LocalDate departureDate(Booking booking) {
        return booking.getItems().stream()
                .map(BookingItem::getStartDate)
                .min(LocalDate::compareTo)
                .orElseThrow();
    }

    private Booking findEntity(String id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private BookingItem toItemEntity(BookingItemRequest request) {
        OfferResponse offer = fetchOffer(request.offerId(),request.quantity());
        return BookingItem.builder()
                .offerId(offer.id())
                .quantity(request.quantity())
                .unitPrice(offer.price())
                .startDate(request.startDate())
                .build();
    }

    private OfferResponse fetchOffer(String offerId,int seats) {
        OfferResponse offer;
        try {
            offer = catalogueClient.getOffer(offerId,seats);
        } catch (FeignException.NotFound | FeignException.BadRequest ex) {
            throw new OfferUnavailableException("Offer not found: " + offerId);
        }
        if (!offer.available()) {
            throw new OfferUnavailableException("Offer not available: " + offerId);
        }
        return offer;
    }

    private void addItem(Booking booking, BookingItem item) {
        item.setBooking(booking);
        booking.getItems().add(item);
    }

    private BigDecimal computeTotalPrice(List<BookingItem> items) {
        return items.stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BookingResponse toResponse(Booking booking) {
        List<BookingItemResponse> items = booking.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        return new BookingResponse(
                booking.getId(),
                booking.getUserId(),
                booking.getStatus(),
                booking.getTotalPrice(),
                booking.getCreatedAt(),
                departureDate(booking),
                booking.getCancellationPolicy().getId(),
                items
        );
    }

    private BookingItemResponse toItemResponse(BookingItem item) {
        return new BookingItemResponse(
                item.getId(),
                item.getOfferId(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getStartDate()
        );
    }
}
