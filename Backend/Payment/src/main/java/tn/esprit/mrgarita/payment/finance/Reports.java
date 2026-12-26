package tn.esprit.mrgarita.payment.finance;

import java.io.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.repository.PaymentRepository;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class Reports {
    private final PaymentRepository payments;
    private final Schedules schedules;

    public record Entry(LocalDate date,Long paymentId,UUID bookingId,String operation,String method,BigDecimal valueTnd){}
    public record Report(LocalDate from,LocalDate to,long successful,long failed,long overdueNow,
                         BigDecimal paidTnd,BigDecimal refundsTnd,BigDecimal netTnd,
                         Map<String,BigDecimal> monthlyNet,Map<String,BigDecimal> byMethod,List<Entry> entries){}

    @Transactional(readOnly=true)
    public Report report(LocalDate from,LocalDate to){
        if(to.isBefore(from)||to.isAfter(from.plusYears(1)))throw new ApiException(BAD_REQUEST,"Invalid period, maximum one year");
        Instant start=from.atStartOfDay(Checkout.TUNIS).toInstant(),end=to.plusDays(1).atStartOfDay(Checkout.TUNIS).toInstant();
        List<Entry> entries=new ArrayList<>();
        Map<String,BigDecimal> months=new TreeMap<>(),methods=new TreeMap<>();
        long success=0,failed=0;
        BigDecimal paid=BigDecimal.ZERO,refunds=BigDecimal.ZERO;
        for(var row:payments.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrRefundedAtGreaterThanEqualAndRefundedAtLessThan(start,end,start,end)){
            String method=row.getMethod().name();
            if(!row.getCreatedAt().isBefore(start)&&row.getCreatedAt().isBefore(end)){
                var date=row.getCreatedAt().atZone(Checkout.TUNIS).toLocalDate();
                if(row.getStatus()==PaymentStatus.FAILED){
                    failed++;
                    entries.add(new Entry(date,row.getId(),row.getBookingId(),"FAILED",method,BigDecimal.ZERO));
                }else if(row.getStatus()!=PaymentStatus.PENDING){
                    success++;
                    paid=paid.add(row.getAmount());
                    methods.merge(method,row.getAmount(),BigDecimal::add);
                    entries.add(new Entry(date,row.getId(),row.getBookingId(),"PAID",method,row.getAmount()));
                }
            }
            if(row.getRefundedAt()!=null&&!row.getRefundedAt().isBefore(start)&&row.getRefundedAt().isBefore(end)){
                var date=row.getRefundedAt().atZone(Checkout.TUNIS).toLocalDate();
                var amount=row.getRefundAmount()==null?row.getAmount():row.getRefundAmount();
                refunds=refunds.add(amount);
                entries.add(new Entry(date,row.getId(),row.getBookingId(),"REFUND",method,amount.negate()));
            }
        }
        entries.sort(Comparator.comparing(Entry::date).thenComparing(Entry::paymentId));
        entries.forEach(e->months.merge(YearMonth.from(e.date()).toString(),e.valueTnd(),BigDecimal::add));
        var today=LocalDate.now(Checkout.TUNIS);
        long late=schedules.open().stream().flatMap(p->p.summary(today).installments().stream())
                .filter(i->i.status().equals("OVERDUE")).count();
        return new Report(from,to,success,failed,late,paid,refunds,paid.subtract(refunds),months,methods,entries);
    }

    public static byte[] excel(Report r)throws IOException{
        try(var book=new XSSFWorkbook();var bytes=new ByteArrayOutputStream()){
            var sheet=book.createSheet("Transactions");
            var header=sheet.createRow(0);
            String[] titles={"Date","Paiement","Réservation","Opération","Mode","Net TND"};
            for(int i=0;i<titles.length;i++){
                header.createCell(i).setCellValue(titles[i]);
                sheet.setColumnWidth(i,i==2 ? 11500 : 5200);
            }
            sheet.createFreezePane(0,1);
            for(var e:r.entries()){
                var row=sheet.createRow(sheet.getLastRowNum()+1);
                row.createCell(0).setCellValue(e.date().toString());
                row.createCell(1).setCellValue(e.paymentId().toString());
                row.createCell(2).setCellValue(e.bookingId().toString());
                row.createCell(3).setCellValue(e.operation());
                row.createCell(4).setCellValue(e.method());
                row.createCell(5).setCellValue(e.valueTnd().doubleValue());
            }
            var total=sheet.createRow(sheet.getLastRowNum()+1);
            total.createCell(0).setCellValue("Total net");
            total.createCell(5).setCellValue(r.netTnd().doubleValue());
            book.write(bytes);
            return bytes.toByteArray();
        }
    }

    public static byte[] pdf(Report r)throws IOException{
        try(var doc=new PDDocument();var bytes=new ByteArrayOutputStream()){
            var page=new PDPage();
            doc.addPage(page);
            try(var out=new PDPageContentStream(doc,page)){
                out.setNonStrokingColor(0.04f,0.27f,0.34f);
                out.beginText();
                out.newLineAtOffset(42,730);
                out.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),19);
                out.showText("Margarita Travels   /   Rapport financier");
                out.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);
                out.setLeading(23);
                var lines=new ArrayList<>(List.of("Du "+r.from()+" au "+r.to()+"   /   TND",
                        "Paiements : "+r.successful()+"    Refus : "+r.failed()+"    Retards actuels : "+r.overdueNow(),
                        "Versé : "+r.paidTnd()+"    Crédits : "+r.refundsTnd()+"    Net : "+r.netTnd(),
                        "Par mode de paiement"));
                r.byMethod().forEach((k,v)->lines.add(k+"     "+v));
                lines.add("Net mensuel");
                r.monthlyNet().forEach((k,v)->lines.add(k+"     "+v));
                for(String line:lines){out.newLine();out.showText(line);}
                out.endText();
            }
            doc.save(bytes);
            return bytes.toByteArray();
        }
    }
}
