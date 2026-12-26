package tn.esprit.mrgarita.booking.messaging;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.mrgarita.booking.config.RabbitMQConfig;
import tn.esprit.mrgarita.booking.entity.Booking;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class BookingEventPublisherTest {

    @Test
    void eventIsPlainJsonThatAnyServiceCanRead() {
        RabbitTemplate template = spy(new RabbitTemplate(mock(ConnectionFactory.class)));
        template.setMessageConverter(new RabbitMQConfig().jsonMessageConverter());
        doNothing().when(template).send(any(String.class), any(String.class), any(Message.class), any());

        new BookingEventPublisher(template).publishCancelled(Booking.builder().id("b1").userId("u1").build(), 80);

        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(template).send(eq("margarita.events"), eq("booking.cancelled"), sent.capture(), any());
        assertFalse(sent.getValue().getMessageProperties().getHeaders().containsKey("__TypeId__"));

        JsonNode json = new JsonMapper().readTree(sent.getValue().getBody());
        assertEquals("booking.cancelled", json.get("type").asString());
        assertEquals("b1", json.get("data").get("bookingId").asString());
        assertEquals("u1", json.get("data").get("userId").asString());
        assertEquals(80, json.get("data").get("refundPercent").asInt());
    }
}
