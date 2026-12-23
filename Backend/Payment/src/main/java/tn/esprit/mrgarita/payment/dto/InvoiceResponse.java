package tn.esprit.mrgarita.payment.dto;

import java.util.UUID;
import tn.esprit.mrgarita.payment.entity.Invoice;

import java.math.BigDecimal;
import java.time.Instant;

public record InvoiceResponse(Long id, String invoiceNumber, Long paymentId, UUID bookingId,
                              BigDecimal amount, String pdfUrl, Instant issuedAt, Instant refundedAt,
                              BigDecimal refundAmount, Integer installmentNumber, Integer installments,
                              BigDecimal convertedAmount, String currency) {

    public static InvoiceResponse from(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getPayment().getId(),
                i.getPayment().getBookingId(), i.getPayment().getAmount(), "/payment/invoices/" + i.getId() + "/pdf",
                i.getIssuedAt(), i.getPayment().getRefundedAt(), i.getPayment().getRefundAmount(),
                i.getPayment().getInstallmentNumber(),i.getPayment().getInstallments(),
                i.getPayment().getConvertedAmount(),i.getPayment().getCurrency());
    }
}
