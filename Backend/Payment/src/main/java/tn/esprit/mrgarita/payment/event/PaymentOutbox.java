package tn.esprit.mrgarita.payment.event;

import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.payment.config.RabbitConfig;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentOutbox {
    private final PendingEvents events;
    private final ObjectMapper mapper;
    private final RabbitTemplate rabbit;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(EventEnvelope event) {
        PendingEvent row = new PendingEvent();
        row.payload = mapper.writeValueAsString(event);
        events.save(row);
    }

    // Keep the original eventId on every retry. Consumers must tolerate redelivery.
    @Scheduled(cron = "${payment.outbox.cron:*/2 * * * * *}")
    public void dispatch() {
        for (PendingEvent row : events.findTop50ByOrderByLastAttemptAscIdAsc()) {
            try {
                var event = mapper.readValue(row.payload, EventEnvelope.class);
                var receipt = new CorrelationData();
                rabbit.convertAndSend(RabbitConfig.EXCHANGE, event.type(), event, receipt);
                if (!receipt.getFuture().get(5, TimeUnit.SECONDS).isAck() || receipt.getReturned() != null) {
                    row.lastAttempt = java.time.Instant.now();
                    events.save(row);
                    log.warn("Unconfirmed or unrouted payment event {}", event.eventId());
                    continue;
                }
                events.deleteById(row.id);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                row.lastAttempt = java.time.Instant.now();
                events.save(row);
                log.warn("Payment event {} pending retry: {}", row.id, ex.getMessage());
                return;
            }
        }
    }
}
