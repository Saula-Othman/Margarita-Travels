package tn.esprit.mrgarita.payment.controller;

import lombok.RequiredArgsConstructor;
import java.io.IOException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.RequestHeader;
import tn.esprit.mrgarita.payment.service.InvoicePdf;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.payment.dto.InvoiceResponse;
import tn.esprit.mrgarita.payment.service.PaymentService;

/** Through the gateway: /payment/invoices/{id}. */
@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final PaymentService service;

    private final PaymentIdentity identity;

    @GetMapping("/{id}/verify/{number}")
    public InvoiceResponse verify(@PathVariable Long id,@PathVariable String number,
            @RequestHeader(value="Authorization",required=false) String header){
        InvoiceResponse invoice=get(id,header);
        if(!number.equals(invoice.invoiceNumber()))throw new tn.esprit.mrgarita.payment.exception.ApiException(
                HttpStatus.NOT_FOUND,"Unknown invoice");
        return invoice;
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String header) {
        return service.getInvoice(id, identity.owner(header));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String header) throws IOException {
        InvoiceResponse invoice = service.getInvoice(id, identity.owner(header));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"facture-" + id + ".pdf\"")
                .body(InvoicePdf.render(invoice));
    }
}
