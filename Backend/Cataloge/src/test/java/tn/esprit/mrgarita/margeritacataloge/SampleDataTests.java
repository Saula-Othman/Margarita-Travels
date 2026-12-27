package tn.esprit.mrgarita.margeritacataloge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import tn.esprit.mrgarita.margeritacataloge.config.SampleData;
import tn.esprit.mrgarita.margeritacataloge.repository.DestinationRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.TransportationRepository;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;
import tn.esprit.mrgarita.margeritacataloge.service.TransportationService;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(properties = {"cataloge.sample-data=true", "spring.datasource.url=jdbc:h2:mem:${random.uuid};MODE=MySQL"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class SampleDataTests {

    @Autowired
    SampleData sampleData;

    @Autowired
    DestinationRepository destinations;

    @Autowired
    TransportationRepository transportations;

    @Autowired
    OfferService offerService;

    @Autowired
    TransportationService transportationService;

    @Test
    void anEmptyCatalogIsFilledOnlyOnce() {
        sampleData.run(null);

        assertEquals(9, destinations.count());
        assertEquals(17, offerService.search(null, null, null, null, null, null, null).size());
        assertEquals("Return flight from Tunis to Paris", offerService.findById(1L).title());
        assertEquals(10, transportations.count());
        assertFalse(transportationService.search(null, null, null, Instant.now(), null, null, true).isEmpty());
    }

    @Test
    void newTripsAreAddedWhenAllHaveLeft() {
        long before = transportations.count();
        transportations.findAll().forEach(trip -> {
            trip.setDepartureTime(Instant.now().minusSeconds(60));
            transportations.save(trip);
        });

        sampleData.run(null);
        sampleData.run(null);

        assertEquals(before + 10, transportations.count());
    }
}
