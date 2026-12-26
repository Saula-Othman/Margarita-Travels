package tn.esprit.mrgarita.payment.finance;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.IntStream;

@Entity
@Table(name="payment_schedules")
public class Schedule {
    @Id
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(length = 36, nullable = false)
    UUID bookingId;
    @Version Long revision;
    String userId;
    LocalDate startDate, departureDate;
    int parts, paid;
    Integer refundPercent;
    String currency, email;
    /** Price to pay, after the discount. */
    BigDecimal total, credited;
    /** Price in Booking, before the discount. Null in plans created before the promo codes. */
    BigDecimal bookingTotal;
    String promoCode;
    Integer discountPct;
    Instant cancelledAt;

    public record Due(int number, LocalDate dueDate, BigDecimal amountTnd, String status) {}
    public record Summary(UUID bookingId, String currency, BigDecimal totalTnd, BigDecimal paidTnd,
                          BigDecimal remainingTnd, LocalDate departureDate, Instant cancelledAt,
                          BigDecimal creditedTnd, List<Due> installments,
                          BigDecimal bookingTotalTnd, String promoCode, Integer discountPct) {}

    BigDecimal priceInBooking() { return bookingTotal == null ? total : bookingTotal; }

    /** 1000 TND with 10% gives 900 TND. */
    void discount(String code, int percent) {
        promoCode = code;
        discountPct = percent;
        total = bookingTotal.subtract(bookingTotal.multiply(BigDecimal.valueOf(percent, 2))
                .setScale(2, RoundingMode.HALF_UP));
    }

    BigDecimal amount(int number) {
        BigDecimal base = total.divide(BigDecimal.valueOf(parts), 2, RoundingMode.DOWN);
        return number == parts ? total.subtract(base.multiply(BigDecimal.valueOf(parts-1))) : base;
    }

    LocalDate due(int number) { return startDate.plusDays(30L*(number-1)); }

    Summary summary(LocalDate today) {
        var list = IntStream.rangeClosed(1,parts).mapToObj(i -> new Due(i,due(i),amount(i),
                i<=paid ? "PAID" : cancelledAt!=null ? "CANCELLED" :
                due(i).isBefore(today) ? "OVERDUE" : "PENDING")).toList();
        BigDecimal collected = list.stream().limit(paid).map(Due::amountTnd).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new Summary(bookingId,currency,total,collected,cancelledAt==null ? total.subtract(collected) : BigDecimal.ZERO,
                departureDate,cancelledAt,credited,list,priceInBooking(),promoCode,discountPct);
    }
}
