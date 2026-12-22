package tn.esprit.mrgarita.payment.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import tn.esprit.mrgarita.payment.dto.InvoiceResponse;

public final class InvoicePdf {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Africa/Tunis"));
    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final PDPageContentStream out;

    private InvoicePdf(PDPageContentStream out) {
        this.out = out;
    }

    public static byte[] render(InvoiceResponse invoice) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            doc.getDocumentInformation().setTitle("Facture " + invoice.invoiceNumber());
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                new InvoicePdf(stream).draw(invoice);
            }
            doc.save(bytes);
            return bytes.toByteArray();
        }
    }

    private void draw(InvoiceResponse i) throws IOException {
        out.setNonStrokingColor(0.05f, 0.19f, 0.29f);
        out.addRect(0, 650, 596, 192);
        out.fill();
        out.setNonStrokingColor(1f);
        text(48, 790, bold, 14, "MARGARITA   /   TRAVELS");
        text(48, 714, bold, 34, "Facture");
        text(48, 682, normal, 15, i.invoiceNumber());
        out.setNonStrokingColor(0.05f, 0.19f, 0.29f);
        row(590, "Date d’émission", DATE.format(i.issuedAt()) + " (Tunis)");
        row(545, "Réservation", "#" + i.bookingId());
        row(500, "Paiement", "#" + i.paymentId());
        row(455, "Statut", i.refundedAt() == null ? "Payé" : "Remboursé le " + DATE.format(i.refundedAt()));
        out.setNonStrokingColor(0.88f, 0.96f, 0.94f);
        out.addRect(48, 315, 499, 82);
        out.fill();
        out.setNonStrokingColor(0f, 0.35f, 0.32f);
        text(65, 351, bold, 14, "Montant initial");
        text(258, 348, bold, 22, String.format(Locale.FRANCE, "%.2f TND", i.amount()));
        text(48, 243, bold, 15, "Solde dû");
        text(258, 243, bold, 15, "0,00 TND");
        out.setNonStrokingColor(0.25f);
        text(48, 84, bold, 11, "SIMULATION PÉDAGOGIQUE");
        text(48, 62, normal, 10, "Document de démonstration sans valeur fiscale. Aucun débit bancaire réel.");
    }

    private void row(int y, String label, String value) throws IOException {
        text(48, y, normal, 13, label);
        text(258, y, bold, 13, value);
    }

    private void text(int x, int y, PDFont font, int size, String value) throws IOException {
        out.beginText();
        out.setFont(font, size);
        out.newLineAtOffset(x, y);
        out.showText(value);
        out.endText();
    }
}
