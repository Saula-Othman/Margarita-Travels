package tn.esprit.mrgarita.payment.controller;

import java.time.LocalDate;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.payment.finance.Reports;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments/admin")
public class ReportController {
    private final PaymentIdentity identity;
    private final Reports reports;

    @GetMapping("/dashboard")
    public Reports.Report dashboard(@RequestHeader(value="Authorization",required=false) String token,
            @RequestParam LocalDate from,@RequestParam LocalDate to){
        identity.staff(token);
        return reports.report(from,to);
    }

    @GetMapping("/report.{format:pdf|xlsx}")
    public ResponseEntity<byte[]> report(@RequestHeader(value="Authorization",required=false) String token,
            @PathVariable String format,@RequestParam LocalDate from,@RequestParam LocalDate to)throws IOException{
        var data=dashboard(token,from,to);
        boolean pdf="pdf".equals(format);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=payments."+format)
                .contentType(pdf?MediaType.APPLICATION_PDF:MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(pdf?Reports.pdf(data):Reports.excel(data));
    }
}
