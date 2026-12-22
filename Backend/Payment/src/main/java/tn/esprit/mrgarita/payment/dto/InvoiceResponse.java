package tn.esprit.mrgarita.payment.dto;

import tn.esprit.mrgarita.payment.entity.Invoice;

import java.math.BigDecimal;
import java.time.Instant;

public record InvoiceResponse(Long id, String invoiceNumber, Long paymentId, Long bookingId,
                              BigDecimal amount, String pdfUrl, Instant issuedAt, Instant refundedAt) {

    public static InvoiceResponse from(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getPayment().getId(),
                i.getPayment().getBookingId(), i.getPayment().getAmount(), "/payment/invoices/" + i.getId() + "/pdf",
                i.getIssuedAt(), i.getPayment().getRefundedAt());
    }
}
