package tn.esprit.mrgarita.payment.finance;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Service;
import tn.esprit.mrgarita.payment.service.*;

@Service
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class Delivery {
    private final Notices notices;
    private final Schedules schedules;
    private final ObjectProvider<JavaMailSender> mail;
    private final PaymentService service;
    @Value("${payment.mail.from:}") private String from;

    @Scheduled(initialDelay=60000,fixedDelay=60000)
    public void process(){
        remind(LocalDate.now(Checkout.TUNIS));
        if(from.isBlank() || mail.getIfAvailable()==null)return;
        for(var n:notices.findTop25BySentAtIsNullAndRecipientIsNotNullAndAttemptsLessThanOrderByCreatedAt(3)){
            n.attempts++;
            try{
                var sender=mail.getObject();
                var message=sender.createMimeMessage();
                var helper=new MimeMessageHelper(message,true,"UTF-8");
                helper.setFrom(from);
                helper.setTo(n.recipient);
                helper.setSubject(n.invoiceId==null?"Margarita · Échéance":"Margarita · Facture");
                helper.setText(n.message);
                if(n.invoiceId!=null){
                    byte[] pdf=InvoicePdf.render(service.getInvoice(n.invoiceId,n.userId));
                    helper.addAttachment("facture.pdf",new ByteArrayResource(pdf),"application/pdf");
                }
                sender.send(message);
                n.sentAt=Instant.now();
            }catch(Exception ex){log.warn("Mail delivery failed for notice {}",n.noticeId);}
            notices.save(n);
        }
    }

    public void remind(LocalDate date){
        for(var p:schedules.open()){
            for(int i=p.paid+1;i<=p.parts;i++){
                var due=p.due(i);
                if(due.isAfter(date.plusDays(3)))break;
                String stage=due.isBefore(date)?"En retard":due.equals(date)?"Aujourd’hui":"À venir";
                Notice n=new Notice();
                n.noticeId=p.bookingId+"-"+i+"-"+stage;
                if(notices.existsById(n.noticeId))continue;
                n.userId=p.userId;
                n.message=stage+" · Réservation "+p.bookingId+" · Échéance "+i+"/"+p.parts+" du "+due+" · "+p.amount(i)+" TND";
                n.recipient=p.email;
                n.createdAt=Instant.now();
                notices.save(n);
            }
        }
    }
}
