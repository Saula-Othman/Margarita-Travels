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
import tn.esprit.mrgarita.booking.event.PaymentRequestEvent;
import tn.esprit.mrgarita.booking.messaging.PaymentRequestPublisher;
import tn.esprit.mrgarita.booking.repository.BookingRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import tn.esprit.mrgarita.booking.dto.SeatsRequest;
import java.util.ArrayList;

@Slf4j
@Service
@Transactional
public class BookingService {

    private static final String CURRENCY = "TND";

    private final BookingRepository bookingRepository;
    private final CancellationPolicyService cancellationPolicyService;
    private final CatalogueClient catalogueClient;
    private final PaymentRequestPublisher paymentRequestPublisher;

    public BookingService(BookingRepository bookingRepository,
                           CancellationPolicyService cancellationPolicyService,
                           CatalogueClient catalogueClient,
                           PaymentRequestPublisher paymentRequestPublisher) {
        this.bookingRepository = bookingRepository;
        this.cancellationPolicyService = cancellationPolicyService;
        this.catalogueClient = catalogueClient;
        this.paymentRequestPublisher = paymentRequestPublisher;
    }

    public BookingResponse create(BookingRequest request) {
        CancellationPolicy policy = cancellationPolicyService.findEntity(request.cancellationPolicyId());

        Booking booking = Booking.builder()
                .clientId(request.clientId())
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

            booking.setTotalAmount(computeTotalAmount(booking.getItems()));
            Booking saved = bookingRepository.saveAndFlush(booking);

            paymentRequestPublisher.publish(new PaymentRequestEvent(
                    saved.getId(), saved.getClientId(), saved.getTotalAmount(), CURRENCY));

            return toResponse(saved);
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
    public List<BookingResponse> listByClient(String clientId) {
        return bookingRepository.findByClientId(clientId).stream()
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
        BookingStatus oldStatus = booking.getStatus();

        if (!isActive(oldStatus) && isActive(status)) {
            throw new InvalidBookingStatusException(
                    "Booking " + id + " is " + oldStatus + " and cannot become " + status);
        }

        booking.setStatus(status);
        Booking saved = bookingRepository.saveAndFlush(booking);

        // Only an active booking still holds seats, so they are never released twice
        if (isActive(oldStatus) && (status == BookingStatus.CANCELLED || status == BookingStatus.REFUNDED)) {
            releaseSeats(saved.getItems());
        }
        return toResponse(saved);
    }

    public CancellationResponse cancel(String id) {
        Booking booking = findEntity(id);
        if (!isActive(booking.getStatus())) {
            throw new InvalidBookingStatusException(
                    "Booking " + id + " is " + booking.getStatus() + " and cannot be cancelled");
        }

        // Computed before the status changes, because it depends on the current status
        int refundPercent = computeRefundPercent(booking);
        BigDecimal refundAmount = booking.getTotalAmount()
                .multiply(BigDecimal.valueOf(refundPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        updateStatus(id, BookingStatus.CANCELLED);
        return new CancellationResponse(id, BookingStatus.CANCELLED, refundPercent, refundAmount);
    }

    private int computeRefundPercent(Booking booking) {
        // A PENDING booking is not paid yet, so there is nothing to refund
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            return 0;
        }
        CancellationPolicy policy = booking.getCancellationPolicy();
        LocalDate firstStart = booking.getItems().stream()
                .map(BookingItem::getStartDate)
                .min(LocalDate::compareTo)
                .orElseThrow();
        LocalDateTime deadline = firstStart.atStartOfDay().minusHours(policy.getDeadlineHours());
        return LocalDateTime.now().isAfter(deadline) ? 0 : policy.getRefundPercent();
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

    private BigDecimal computeTotalAmount(List<BookingItem> items) {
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
                booking.getClientId(),
                booking.getStatus(),
                booking.getTotalAmount(),
                booking.getCreatedAt(),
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
