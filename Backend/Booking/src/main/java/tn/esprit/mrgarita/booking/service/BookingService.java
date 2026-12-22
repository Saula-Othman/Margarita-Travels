package tn.esprit.mrgarita.booking.service;

import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.booking.client.CatalogueClient;
import tn.esprit.mrgarita.booking.dto.BookingItemRequest;
import tn.esprit.mrgarita.booking.dto.BookingItemResponse;
import tn.esprit.mrgarita.booking.dto.BookingRequest;
import tn.esprit.mrgarita.booking.dto.BookingResponse;
import tn.esprit.mrgarita.booking.dto.OfferResponse;
import tn.esprit.mrgarita.booking.entity.Booking;
import tn.esprit.mrgarita.booking.entity.BookingItem;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.event.PaymentRequestEvent;
import tn.esprit.mrgarita.booking.messaging.PaymentRequestPublisher;
import tn.esprit.mrgarita.booking.repository.BookingRepository;

import java.math.BigDecimal;
import java.util.List;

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

        request.items().stream()
                .map(this::toItemEntity)
                .forEach(item -> addItem(booking, item));

        booking.setTotalAmount(computeTotalAmount(booking.getItems()));

        Booking saved = bookingRepository.save(booking);

        paymentRequestPublisher.publish(new PaymentRequestEvent(
                saved.getId(), saved.getClientId(), saved.getTotalAmount(), CURRENCY));

        return toResponse(saved);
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
        booking.setStatus(status);
        return toResponse(bookingRepository.save(booking));
    }

    private Booking findEntity(String id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private BookingItem toItemEntity(BookingItemRequest request) {
        OfferResponse offer = fetchOffer(request.offerId());
        return BookingItem.builder()
                .offerId(offer.id())
                .quantity(request.quantity())
                .unitPrice(offer.price())
                .startDate(request.startDate())
                .build();
    }

    private OfferResponse fetchOffer(String offerId) {
        OfferResponse offer;
        try {
            offer = catalogueClient.getOffer(offerId);
        } catch (FeignException.NotFound ex) {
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
