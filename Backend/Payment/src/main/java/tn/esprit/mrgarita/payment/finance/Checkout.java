package tn.esprit.mrgarita.payment.finance;

import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.util.*;
import tn.esprit.mrgarita.payment.dto.*;
import tn.esprit.mrgarita.payment.entity.*;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.repository.PaymentRepository;
import tn.esprit.mrgarita.payment.service.PaymentService;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
public class Checkout {
    private final Schedules schedules;
    private final Notices notices;
    private final PaymentService service;
    private final PaymentRepository payments;
    private final TestStripe stripe;
    private final EntityManager em;
    static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    public record Refund(UUID bookingId, BigDecimal paidTnd, int percent, BigDecimal creditTnd) {}

    public Schedule.Summary summary(UUID id,String owner) {
        return schedules.findById(id).filter(p->owner.equals(p.userId))
                .orElseThrow(()->new ApiException(NOT_FOUND,"Unknown schedule")).summary(LocalDate.now(TUNIS));
    }

    public BigDecimal balance(String owner) {
        Wallet w=em.find(Wallet.class,owner);
        return w==null ? BigDecimal.ZERO : w.balance;
    }

    private Wallet wallet(String owner) {
        Wallet w=em.find(Wallet.class,owner,LockModeType.PESSIMISTIC_WRITE);
        if(w==null){
            w=new Wallet();
            w.userId=owner;
            em.persist(w);
        }
        return w;
    }

    @Transactional
    public PaymentResponse pay(PaymentRequest req,String owner,String email) {
        BookingDto booking=service.checkedBooking(req);
        if(!owner.equals(booking.userId())) throw new ApiException(NOT_FOUND,"Unknown booking");
        LocalDate today=LocalDate.now(TUNIS);
        Schedule p=schedules.findByBookingId(booking.id()).orElse(null);
        if(p==null){
            if(payments.existsByBookingIdAndStatus(booking.id(),PaymentStatus.COMPLETED))
                throw new ApiException(CONFLICT,"Booking already paid");
            p=new Schedule();
            p.bookingId=booking.id();
            p.userId=owner;
            p.parts=req.installments()==null?1:req.installments();
            p.startDate=today;
            p.total=booking.totalPrice().setScale(2,RoundingMode.UNNECESSARY);
            p.currency=req.currency()==null?"TND":req.currency();
            Rates.convert(p.total,p.currency);
            p.departureDate=booking.departureDate();
            if(p.amount(1).signum()<=0 || (p.parts>1 && (p.departureDate==null || !p.departureDate.isAfter(p.due(p.parts)))))
                throw new ApiException(CONFLICT,"Installments must precede the Booking departure date");
        }
        if(!owner.equals(p.userId) || p.cancelledAt!=null || p.paid>=p.parts || p.total.compareTo(booking.totalPrice())!=0
                || !Objects.equals(p.departureDate,booking.departureDate()) ||
                (p.departureDate!=null && !p.departureDate.isAfter(today)))
            throw new ApiException(CONFLICT,"Schedule closed or booking changed");
        int index=p.paid+1;
        if((req.installments()!=null && req.installments()!=p.parts) ||
           (req.currency()!=null && !p.currency.equals(req.currency())) ||
           (req.installmentNumber()==null?1:req.installmentNumber())!=index)
            throw new ApiException(CONFLICT,"Check next installment number, plan and currency");
        BigDecimal amount=p.amount(index);
        boolean declined=req.method()==PaymentMethod.CARD && req.cardNumber().endsWith("0000");
        String ref="TXN-"+UUID.randomUUID();
        if(req.method()==PaymentMethod.WALLET){
            Wallet w=wallet(owner);
            if(w.balance.compareTo(amount)<0)throw new ApiException(CONFLICT,"Insufficient balance");
            w.balance=w.balance.subtract(amount);
        }
        if(!declined && p.revision==null)schedules.saveAndFlush(p);
        if(req.method()==PaymentMethod.STRIPE_TEST){
            String intent=stripe.charge(p.bookingId,index,amount,p.currency);
            declined=intent==null;
            if(!declined)ref=intent;
        }
        var result=service.record(req,booking,amount,declined,ref,index,p.parts,p.currency);
        if(!declined){
            p.paid++;
            p.email=email;
            Notice n=new Notice();
            n.noticeId="bill-"+result.invoiceId();
            n.invoiceId=result.invoiceId();
            n.createdAt=Instant.now();
            n.userId=owner;
            n.recipient=email;
            n.message="Facture de réservation "+p.bookingId+" · Échéance "+index+"/"+p.parts+" · "+amount+" TND";
            em.persist(n);
        }
        return result;
    }

    public List<Notice.Item> messages(String owner) {
        return notices.findTop100ByUserIdOrderByCreatedAtDesc(owner).stream().map(Notice::item).toList();
    }

    private Refund calculate(UUID booking, List<Payment> rows, int percent) {
        BigDecimal paid = rows.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = paid.multiply(BigDecimal.valueOf(percent, 2)).setScale(2, RoundingMode.HALF_UP);
        return new Refund(booking, paid, percent, credit);
    }

    public Refund refundResult(UUID booking, String owner) {
        Schedule plan = schedules.findById(booking).filter(p -> owner.equals(p.userId))
                .orElseThrow(() -> new ApiException(NOT_FOUND, "Unknown schedule"));
        if (plan.refundPercent == null) {
            throw new ApiException(CONFLICT, "No refund decision recorded");
        }
        return new Refund(booking, plan.summary(LocalDate.now(TUNIS)).paidTnd(), plan.refundPercent, plan.credited);
    }

    @Transactional
    public void onCancellation(UUID booking, String owner, int percent) {
        if (owner == null || owner.isBlank() || percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Invalid booking cancellation");
        }
        applyRefund(booking, owner, percent);
    }

    @Transactional
    public Refund cancel(UUID booking) {
        return applyRefund(booking, null, 100)
                .orElseThrow(() -> new ApiException(CONFLICT, "Already cancelled or unpaid"));
    }

    // Serialize with installment payments. For legacy payments without a plan, lock the rows themselves.
    private Optional<Refund> applyRefund(UUID booking, String expectedOwner, int percent) {
        Schedule plan = schedules.findByBookingId(booking).orElse(null);
        if (plan != null && plan.cancelledAt != null) return Optional.empty();
        var rows = payments.lockCompleted(booking, PaymentStatus.COMPLETED);
        if (rows.isEmpty()) return Optional.empty();
        String owner = rows.get(0).getUserId();
        if (expectedOwner != null && !expectedOwner.equals(owner)) return Optional.empty();
        if ((plan != null && (!owner.equals(plan.userId) || plan.paid != rows.size()))
                || rows.stream().anyMatch(row -> !owner.equals(row.getUserId()))) {
            throw new ApiException(CONFLICT, "Inconsistent booking payments");
        }

        Refund refund = calculate(booking, rows, percent);
        Instant now = Instant.now();
        if (plan != null) {
            plan.cancelledAt = now;
            plan.credited = refund.creditTnd();
            plan.refundPercent = percent;
        }
        // Round cumulative amounts so the sum of row credits matches the total to the cent.
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal allocated = BigDecimal.ZERO;
        for (Payment row : rows) {
            paid = paid.add(row.getAmount());
            BigDecimal cumulative = paid.multiply(BigDecimal.valueOf(percent, 2)).setScale(2, RoundingMode.HALF_UP);
            row.setRefundAmount(cumulative.subtract(allocated));
            allocated = cumulative;
            row.setRefundedAt(now);
            row.setStatus(percent == 100 ? PaymentStatus.REFUNDED : PaymentStatus.CANCELLED);
        }
        if (refund.creditTnd().signum() > 0) {
            Wallet wallet = wallet(owner);
            wallet.balance = wallet.balance.add(refund.creditTnd());
            service.recordRefund(booking);
        }
        return Optional.of(refund);
    }

    @Transactional
    public PaymentResponse refundByPayment(long id) {
        Payment payment = payments.findById(id)
                .orElseThrow(() -> new ApiException(NOT_FOUND, "Payment not found"));
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new ApiException(CONFLICT, "Payment not completed");
        }
        cancel(payment.getBookingId());
        return PaymentResponse.from(payment);
    }
}
