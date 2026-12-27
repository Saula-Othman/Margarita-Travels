package tn.esprit.mrgarita.margeritacataloge;

import tn.esprit.mrgarita.margeritacataloge.config.BadRequestException;
import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;
import tn.esprit.mrgarita.margeritacataloge.service.DestinationService;
import tn.esprit.mrgarita.margeritacataloge.service.TransportationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TransportationServiceTests {

    private static final CurrentUser AGENT = new CurrentUser("agent-1", false);

    @Autowired
    DestinationService destinationService;

    @Autowired
    TransportationService transportationService;

    private TransportationRequest request(DestinationResponse from, DestinationResponse to,
                                          Instant departure, Instant arrival) {
        return new TransportationRequest(TransportMode.PLANE, "Tunisair", from.id(), to.id(),
                departure, arrival, new BigDecimal("199.90"), 50);
    }

    @Test
    void createSearchAndDeleteTransportation() {
        DestinationResponse tunis = destinationService.create(new DestinationRequest("Tunisia", "Tunis"), AGENT);
        DestinationResponse lyon = destinationService.create(new DestinationRequest("France", "Lyon"), AGENT);
        Instant departure = Instant.now().plus(10, ChronoUnit.DAYS);

        TransportationResponse created = transportationService.create(
                request(tunis, lyon, departure, departure.plus(2, ChronoUnit.HOURS)), AGENT);
        assertNotNull(created.id());

        assertFalse(transportationService.search(TransportMode.PLANE, tunis.id(), lyon.id(), null, null, null, true)
                .isEmpty());
        assertTrue(transportationService.search(TransportMode.TRAIN, null, null, null, null, null, null).isEmpty());

        assertThrows(ConflictException.class, () -> destinationService.delete(tunis.id(), AGENT));
        transportationService.delete(created.id(), AGENT);
        destinationService.delete(tunis.id(), AGENT);
        destinationService.delete(lyon.id(), AGENT);
    }

    @Test
    void invalidRouteIsRejected() {
        DestinationResponse a = destinationService.create(new DestinationRequest("Spain", "Madrid"), AGENT);
        DestinationResponse b = destinationService.create(new DestinationRequest("Spain", "Seville"), AGENT);
        Instant departure = Instant.now().plus(5, ChronoUnit.DAYS);

        assertThrows(BadRequestException.class,
                () -> transportationService.create(request(a, a, departure, departure.plus(1, ChronoUnit.HOURS)), AGENT));
        assertThrows(BadRequestException.class,
                () -> transportationService.create(request(a, b, departure, departure.minus(1, ChronoUnit.HOURS)), AGENT));
    }
}
