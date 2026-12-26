package tn.esprit.mrgarita.loyaltypromotions.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.loyaltypromotions.config.RabbitConfig;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;
import tn.esprit.mrgarita.loyaltypromotions.service.LoyaltyService;

/** Listens to payment.done (published by Payment) and credits loyalty points. */
@Component
@RequiredArgsConstructor
public class PaymentDoneListener {

    private final LoyaltyService loyaltyService;
    private final PointsEventPublisher publisher;

    @RabbitListener(queues = RabbitConfig.PAYMENT_DONE_QUEUE)
    public void onPaymentDone(EventEnvelope<PaymentDoneData> event) {
        long earned = loyaltyService.handlePaymentDone(event);
        // Published after the transaction above has committed.
        if (earned > 0) {
            publisher.publishPointsAdded(event.data().userId(), earned);
        }
    }
}
