package tn.esprit.mrgarita.payment.dto;

import java.util.UUID;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentMethod;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id, UUID bookingId, String userId, BigDecimal amount,
        PaymentMethod method, PaymentStatus status, String transactionRef,
        String failureReason, Instant createdAt, Instant refundedAt, Long invoiceId,
        Integer installmentNumber, Integer installments, String currency,
        BigDecimal convertedAmount, BigDecimal refundAmount,
        String promoCode, Integer discountPct) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getBookingId(), p.getUserId(), p.getAmount(),
                p.getMethod(), p.getStatus(), p.getTransactionRef(), p.getFailureReason(),
                p.getCreatedAt(), p.getRefundedAt(),
                p.getInvoice() == null ? null : p.getInvoice().getId(), p.getInstallmentNumber(),
                p.getInstallments(), p.getCurrency(), p.getConvertedAmount(), p.getRefundAmount(),
                p.getPromoCode(), p.getDiscountPct());
    }
}
