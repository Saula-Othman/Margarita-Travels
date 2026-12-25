package tn.esprit.mrgarita.payment;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tn.esprit.mrgarita.payment.client.BookingClient;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.address=127.0.0.1", "management.health.rabbit.enabled=false",
                "spring.datasource.url=jdbc:h2:mem:payment_startup;MODE=MySQL"})
class PaymentApplicationTests {
    private static final UUID ID = UUID.fromString("e6ec599a-693a-423c-b52d-5d29f5d645b5");
    private static HttpServer booking;

    @DynamicPropertySource
    static void bookingEndpoint(DynamicPropertyRegistry properties) throws IOException {
        booking = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        booking.createContext("/bookings/" + ID, exchange -> {
            try (exchange) {
                if (!"GET".equals(exchange.getRequestMethod()) ||
                        !("/bookings/" + ID).equals(exchange.getRequestURI().toString())) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                byte[] body = """
                        {"id":"%s","userId":"keycloak-client1","totalPrice":2700.00,
                         "status":"PENDING","departureDate":"2030-06-15"}
                        """.formatted(ID).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        booking.createContext("/api/bookings/" + ID, exchange -> {
            try (exchange) {
                byte[] body = """
                        {"id":"%s","clientId":"keycloak-client1","totalAmount":2700.00,"status":"PENDING",
                         "items":[{"startDate":"2030-06-18"},{"startDate":"2030-06-15"}]}
                        """.formatted(ID).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        booking.start();
        properties.add("payment.booking-url", () -> "http://127.0.0.1:" + booking.getAddress().getPort());
    }

    @Test
    void legacyBookingContract(@Autowired BookingClient client) {
        assertEquals(client.getBooking(ID), client.getLegacyBooking(ID).toBooking());
    }

    @AfterAll
    static void stopBooking() {
        if (booking != null) booking.stop(0);
    }

    @Test
    void paymentIsUp(@Value("${local.server.port}") int port) throws Exception {
        var url = URI.create("http://127.0.0.1:" + port + "/actuator/health");
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(url).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        System.out.println("Payment health " + response.statusCode() + " " + response.body());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"UP\""));
    }

    @Test
    void bookingContract(@Autowired BookingClient client) {
        var result = client.getBooking(ID);
        assertEquals(ID, result.id());
        assertEquals("keycloak-client1", result.userId());
        assertEquals(0, new BigDecimal("2700").compareTo(result.totalPrice()));
        assertEquals(LocalDate.of(2030, 6, 15), result.departureDate());
    }

    @Test
    void swaggerDocumentsRefunds(@Value("${local.server.port}") int port) throws Exception {
        String base = "http://127.0.0.1:" + port;
        var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        var docs = http.send(HttpRequest.newBuilder(URI.create(base + "/v3/api-docs")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("/payments/{id}/refund"));
        assertTrue(docs.body().contains("/payments/plans/{booking}/refund"));
        assertTrue(docs.body().contains("keycloak"));
        var ui = http.send(HttpRequest.newBuilder(URI.create(base + "/swagger-ui.html")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, ui.statusCode());
        assertTrue(ui.body().contains("swagger-ui"));
    }

}
