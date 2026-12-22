package tn.esprit.mrgarita.booking.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.booking.config.RabbitMQConfig;
import tn.esprit.mrgarita.booking.event.PaymentRequestEvent;

@Component
public class PaymentRequestPublisher {

    private final RabbitTemplate rabbitTemplate;

    public PaymentRequestPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(PaymentRequestEvent event) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.PAYMENT_EXCHANGE, RabbitMQConfig.PAYMENT_REQUEST_ROUTING_KEY, event);
    }
}
