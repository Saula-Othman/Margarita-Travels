package tn.esprit.mrgarita.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Temporary adapter for Booking before the shared contract is deployed. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LegacyBooking(UUID id, String clientId, BigDecimal totalAmount, String status, List<Item> items) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(LocalDate startDate) {}

    public BookingDto toBooking() {
        LocalDate departure = null;
        if (items != null && items.stream().allMatch(i -> i != null && i.startDate() != null)) {
            departure = items.stream().map(Item::startDate).min(LocalDate::compareTo).orElse(null);
        }
        return new BookingDto(id, clientId, totalAmount, status, departure);
    }
}
