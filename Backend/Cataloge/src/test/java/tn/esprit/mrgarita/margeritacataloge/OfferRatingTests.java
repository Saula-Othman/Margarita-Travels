package tn.esprit.mrgarita.margeritacataloge;

import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.margeritacataloge.client.ReviewsClient;
import tn.esprit.mrgarita.margeritacataloge.client.ReviewsClient.ReviewStats;
import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferSort;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferRatingListener;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferRatingListener.BookingCompletedEvent;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferRatingListener.ReviewCreatedEvent;
import tn.esprit.mrgarita.margeritacataloge.service.DestinationService;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class OfferRatingTests {

    private static final CurrentUser AGENT = new CurrentUser("agent-1", false);

    @Autowired
    WebApplicationContext context;

    @Autowired
    OfferRatingListener listener;

    @Autowired
    OfferService offerService;

    @Autowired
    DestinationService destinationService;

    @MockitoBean
    ReviewsClient reviewsClient;

    MockMvc mvc;
    Long destinationId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        destinationId = destinationService.create(
                new DestinationRequest("Test", UUID.randomUUID().toString()), AGENT).id();
    }

    private Long offer(String title) {
        return offerService.create(new OfferRequest(title, OfferType.TOUR, new BigDecimal("100"), 5, destinationId),
                AGENT).id();
    }

    /** Reads the exact JSON sent by the other services. */
    private static <T> T read(String data, Class<T> type) {
        String json = "{\"eventId\":\"e1\",\"type\":\"x\",\"occurredAt\":\"2026-12-27T10:00:00Z\",\"data\":" + data + "}";
        MessageProperties properties = new MessageProperties();
        properties.setContentType("application/json");
        properties.setInferredArgumentType(type);
        return type.cast(new JacksonJsonMessageConverter()
                .fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties)));
    }

    private void reviewCreated(Long offerId) {
        listener.onReviewCreated(read("{\"reviewId\":1,\"offerId\":" + offerId
                + ",\"userId\":\"u1\",\"rating\":5}", ReviewCreatedEvent.class));
    }

    private void tripCompleted(String bookingId, Long... offerIds) {
        String ids = String.join(",", List.of(offerIds).stream().map(id -> "\"" + id + "\"").toList());
        listener.onBookingCompleted(read("{\"bookingId\":\"" + bookingId + "\",\"userId\":\"u1\",\"offerIds\":["
                + ids + "]}", BookingCompletedEvent.class));
    }

    private List<String> titles(OfferSort sort) {
        return offerService.search(null, null, destinationId, null, null, null, sort).stream()
                .map(OfferResponse::title).toList();
    }

    @Test
    void openingAnOfferShowsItsRatingAndKeepsItWhenReviewsIsOff() throws Exception {
        Long id = offer("Rated");
        when(reviewsClient.getStats(id)).thenReturn(new ReviewStats(4.6, 12));
        mvc.perform(get("/offers/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.6))
                .andExpect(jsonPath("$.reviewCount").value(12));

        FeignException off = mock(FeignException.ServiceUnavailable.class);
        when(reviewsClient.getStats(id)).thenThrow(off);
        mvc.perform(get("/offers/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.6));
    }

    @Test
    void theRatingDisappearsWithTheLastReview() {
        Long id = offer("Forgotten");
        when(reviewsClient.getStats(id)).thenReturn(new ReviewStats(3, 1), new ReviewStats(0, 0));
        reviewCreated(id);
        assertEquals(3, offerService.findById(id).averageRating());
        reviewCreated(id);
        assertNull(offerService.findById(id).averageRating());
        assertEquals(0, offerService.findById(id).reviewCount());
    }

    @Test
    void aReviewMessageIsTriedAgainWhenReviewsIsOff() {
        Long id = offer("Unlucky");
        FeignException off = mock(FeignException.ServiceUnavailable.class);
        when(reviewsClient.getStats(id)).thenThrow(off);
        assertThrows(FeignException.class, () -> reviewCreated(id));
    }

    @Test
    void bestRatedComesFirstAndOffersWithoutReviewComeLast() {
        offer("None");
        Long good = offer("Good");
        Long best = offer("Best");
        when(reviewsClient.getStats(good)).thenReturn(new ReviewStats(4, 9));
        when(reviewsClient.getStats(best)).thenReturn(new ReviewStats(4.8, 2));
        reviewCreated(good);
        reviewCreated(best);

        assertEquals(List.of("Best", "Good", "None"), titles(OfferSort.RATING));
        assertEquals(List.of("None", "Good", "Best"), titles(null));
    }

    @Test
    void aFinishedTripIsCountedOnce() {
        Long quiet = offer("Quiet");
        Long popular = offer("Popular");
        tripCompleted("booking-a-" + popular, popular, quiet);
        tripCompleted("booking-a-" + popular, popular, quiet);
        tripCompleted("booking-b-" + popular, popular);
        tripCompleted("booking-c-" + popular, 999999L);

        assertEquals(2, offerService.findById(popular).bookingCount());
        assertEquals(1, offerService.findById(quiet).bookingCount());
        assertEquals(List.of("Popular", "Quiet"), titles(OfferSort.POPULAR));
    }
}
