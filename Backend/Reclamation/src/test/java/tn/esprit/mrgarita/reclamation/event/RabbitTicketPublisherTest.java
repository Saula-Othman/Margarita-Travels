package tn.esprit.mrgarita.reclamation.event;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "reclamation.events.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:rabbit-test;MODE=MySQL"
})
class RabbitTicketPublisherTest {
    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private JsonMapper json;

    @MockitoBean
    private RabbitTemplate rabbit;

    @Test
    void transmetLeContratApresCommitEtIgnoreLeRollback() {
        var event = TicketEvent.creer("ticket.opened", 42L, "e6ec599a-693a-423c-b52d-5d29f5d645b5");
        transaction.executeWithoutResult(status -> {
            events.publishEvent(event);
            verify(rabbit, never()).send(anyString(), anyString(), any(Message.class));
        });
        var message = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(eq("margarita.events"), eq("ticket.opened"), message.capture());
        var body = json.readTree(message.getValue().getBody());
        assertEquals("ticket.opened", body.get("type").asString());
        assertEquals(42L, body.at("/data/ticketId").asLong());
        assertEquals("e6ec599a-693a-423c-b52d-5d29f5d645b5", body.at("/data/bookingId").asString());

        transaction.executeWithoutResult(status -> {
            events.publishEvent(TicketEvent.creer("ticket.closed", 42L, "e6ec599a-693a-423c-b52d-5d29f5d645b5"));
            status.setRollbackOnly();
        });
        verify(rabbit, never()).send(eq("margarita.events"), eq("ticket.closed"), any(Message.class));
    }

    @Test
    void gardeLeCommitSiLeBrokerEstIndisponible() {
        doThrow(new AmqpConnectException(new java.net.ConnectException("Broker de test indisponible")))
                .when(rabbit).send(eq("margarita.events"), eq("ticket.closed"), any(Message.class));

        assertDoesNotThrow(() -> transaction.executeWithoutResult(status ->
                events.publishEvent(TicketEvent.creer("ticket.closed", 42L, null))));
        verify(rabbit).send(eq("margarita.events"), eq("ticket.closed"), any(Message.class));
    }
}
