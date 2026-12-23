package tn.esprit.mrgarita.payment.finance;

import java.util.UUID;
import com.stripe.exception.*;
import com.stripe.model.PaymentIntent;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.mrgarita.payment.exception.ApiException;
import static org.springframework.http.HttpStatus.*;
import java.math.BigDecimal;

@Service
public class TestStripe {
    @Value("${payment.stripe.test-key:}") private String key;

    public String charge(UUID booking, int part, BigDecimal amount, String currency) {
        if (!key.startsWith("sk_test_")) throw new ApiException(SERVICE_UNAVAILABLE,"Stripe test disabled");
        if ("TND".equals(currency)) throw new ApiException(BAD_REQUEST,"Stripe test requires EUR or USD");
        long minor = Rates.convert(amount,currency).movePointRight(2).longValueExact();
        var params = PaymentIntentCreateParams.builder().setAmount(minor).setCurrency(currency.toLowerCase(java.util.Locale.ROOT))
                .addPaymentMethodType("card").setPaymentMethod("pm_card_visa").setConfirm(true).build();
        var options = RequestOptions.builder().setApiKey(key)
                .setIdempotencyKey("margarita-test-"+booking+"-"+part).build();
        try {
            var intent = PaymentIntent.create(params,options);
            if (!Boolean.FALSE.equals(intent.getLivemode()) || !"succeeded".equals(intent.getStatus())
                    || intent.getAmountReceived()!=minor || !currency.equalsIgnoreCase(intent.getCurrency()))
                throw new ApiException(BAD_GATEWAY,"Unconfirmed Stripe test payment");
            return intent.getId();
        } catch (CardException e) {
            return null;
        } catch (StripeException e) {
            throw new ApiException(BAD_GATEWAY,"Stripe test unavailable");
        }
    }
}
