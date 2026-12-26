package tn.esprit.mrgarita.payment.finance;

import java.math.*;
import java.util.Map;
import org.springframework.http.HttpStatus;
import tn.esprit.mrgarita.payment.exception.ApiException;

public final class Rates {
    public static final Map<String,BigDecimal> DEMO = Map.of("TND",BigDecimal.ONE,
            "EUR",new BigDecimal("0.30"),"USD",new BigDecimal("0.32"));

    public static BigDecimal convert(BigDecimal amount, String currency) {
        if(amount.signum()<0 || !DEMO.containsKey(currency))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Expected TND, EUR or USD and a positive amount");
        return amount.multiply(DEMO.get(currency)).setScale(2,RoundingMode.HALF_UP);
    }
}
