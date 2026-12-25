package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.entity.ReviewEligibility;
import tn.esprit.mrgarita.reviews.messaging.EventEnvelope;
import tn.esprit.mrgarita.reviews.repository.ReviewEligibilityRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Records who travelled on which offer, from booking.completed. */
@Service
@RequiredArgsConstructor
public class EligibilityService {

    private final ReviewEligibilityRepository eligibilityRepository;

    /**
     * Reads data = {bookingId, userId, offerId} as in the contract, or offerIds = [..] when the booking
     * has several items. A message received twice is saved once.
     *
     * @return the number of new rows
     * @throws IllegalArgumentException when a field is missing
     */
    @Transactional
    public int register(EventEnvelope event) {
        if (event == null || event.data() == null) {
            throw new IllegalArgumentException("no data");
        }
        Map<String, Object> data = event.data();
        String bookingId = text(data.get("bookingId"), "bookingId");
        String userId = text(data.get("userId"), "userId");
        List<Long> offerIds = offerIds(data);
        Instant completedAt = event.occurredAt() != null ? event.occurredAt() : Instant.now();

        int added = 0;
        for (Long offerId : offerIds) {
            if (!eligibilityRepository.existsByBookingIdAndOfferId(bookingId, offerId)) {
                eligibilityRepository.save(new ReviewEligibility(userId, offerId, bookingId, event.eventId(),
                        completedAt));
                added++;
            }
        }
        return added;
    }

    private static List<Long> offerIds(Map<String, Object> data) {
        List<Long> ids = new ArrayList<>();
        if (data.get("offerIds") instanceof Collection<?> list) {
            list.forEach(o -> ids.add(number(o)));
        }
        if (data.get("offerId") != null) {
            ids.add(number(data.get("offerId")));
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("offerId is missing");
        }
        return ids.stream().distinct().toList();
    }

    /** Booking keeps offerId as a String, Cataloge as a Long: both are accepted. */
    private static Long number(Object value) {
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("offerId is not a number: " + value);
        }
    }

    private static String text(Object value, String field) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(field + " is missing");
        }
        return String.valueOf(value).trim();
    }
}
