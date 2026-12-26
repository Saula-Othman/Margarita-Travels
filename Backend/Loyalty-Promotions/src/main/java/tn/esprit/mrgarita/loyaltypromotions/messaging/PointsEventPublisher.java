package tn.esprit.mrgarita.loyaltypromotions.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.loyaltypromotions.config.RabbitConfig;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.PointsAddedData;

/** Publishes points.added on the margarita.events exchange. */
@Component
@RequiredArgsConstructor
public class PointsEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishPointsAdded(String userId, long points) {
        EventEnvelope<PointsAddedData> event =
                EventEnvelope.of(RabbitConfig.POINTS_ADDED, new PointsAddedData(userId, points));
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.POINTS_ADDED, event);
    }
}
