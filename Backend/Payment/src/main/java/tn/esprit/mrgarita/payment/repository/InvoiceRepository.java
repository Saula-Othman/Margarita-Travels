package tn.esprit.mrgarita.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.payment.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
}
