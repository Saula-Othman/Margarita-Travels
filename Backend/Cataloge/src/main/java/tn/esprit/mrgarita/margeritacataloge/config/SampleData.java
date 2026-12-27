package tn.esprit.mrgarita.margeritacataloge.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.margeritacataloge.entity.Destination;
import tn.esprit.mrgarita.margeritacataloge.entity.Offer;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;
import tn.esprit.mrgarita.margeritacataloge.entity.Transportation;
import tn.esprit.mrgarita.margeritacataloge.repository.DestinationRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.OfferRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.TransportationRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Fills an empty catalog at the first start, with the same data as the frontend demo.
 * When all the trips have left, the next start adds new ones, so the demo always has departures.
 * To start empty: cataloge.sample-data=false
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "cataloge.sample-data", matchIfMissing = true)
public class SampleData implements ApplicationRunner {

    /** agent1 in keycloak/margarita-realm.json: this agent can edit the sample data. */
    private static final String AGENT = "22222222-2222-4222-8222-222222222222";
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    private final DestinationRepository destinations;
    private final OfferRepository offers;
    private final TransportationRepository transportations;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (destinations.count() == 0) {
            addCatalog();
        } else if (transportations.count() > 0 && !transportations.existsByDepartureTimeAfter(Instant.now())) {
            addTrips(destinations.findAll());
        }
    }

    private void addCatalog() {
        Destination tunis = destination("Tunisia", "Tunis");
        Destination istanbul = destination("Türkiye", "Istanbul");
        Destination zermatt = destination("Switzerland", "Zermatt");
        Destination djerba = destination("Tunisia", "Djerba");
        Destination rome = destination("Italy", "Rome");
        Destination tozeur = destination("Tunisia", "Tozeur");
        Destination santorini = destination("Greece", "Santorini");
        Destination paris = destination("France", "Paris");
        Destination dubai = destination("United Arab Emirates", "Dubai");

        offer("Return flight from Tunis to Paris", OfferType.FLIGHT, 690, 14, paris);
        offer("4 nights near Montmartre", OfferType.HOTEL, 1450, 6, paris);
        offer("The Louvre and the Seine in one day", OfferType.TOUR, 320, 3, paris);
        offer("Return flight from Tunis to Istanbul", OfferType.FLIGHT, 780, 22, istanbul);
        offer("5 nights in Sultanahmet", OfferType.HOTEL, 1290, 9, istanbul);
        offer("Two days on the Bosphorus", OfferType.TOUR, 410, 12, istanbul);
        offer("Return flight from Tunis to Rome", OfferType.FLIGHT, 540, 18, rome);
        offer("3 nights in Trastevere", OfferType.HOTEL, 980, 0, rome);
        offer("Colosseum and Forum with a guide", OfferType.TOUR, 260, 8, rome);
        offer("7 nights by the beach", OfferType.HOTEL, 890, 15, djerba);
        offer("Kitesurf week on the lagoon", OfferType.TOUR, 1150, 4, djerba);
        offer("Two nights in the dunes", OfferType.TOUR, 420, 10, tozeur);
        offer("3 nights in an oasis guesthouse", OfferType.HOTEL, 510, 7, tozeur);
        offer("6 nights facing the caldera", OfferType.HOTEL, 2350, 5, santorini);
        offer("Ski week with lessons", OfferType.TOUR, 3200, 2, zermatt);
        offer("Return flight from Tunis to Dubai", OfferType.FLIGHT, 1490, 30, dubai);
        offer("Medina walk with a local cook", OfferType.TOUR, 95, 12, tunis);

        addTrips(List.of(tunis, istanbul, zermatt, djerba, rome, tozeur, santorini, paris, dubai));
    }

    private void addTrips(List<Destination> cities) {
        trip(cities, TransportMode.PLANE, "Tunisair", "Tunis", "Paris", 6, 8, 15, 150, 345, 21);
        trip(cities, TransportMode.PLANE, "Nouvelair", "Tunis", "Istanbul", 7, 13, 40, 165, 390, 34);
        trip(cities, TransportMode.PLANE, "Tunisair", "Tunis", "Rome", 9, 10, 5, 85, 270, 12);
        trip(cities, TransportMode.BUS, "SNTRI", "Tunis", "Djerba", 3, 21, 0, 510, 42, 26);
        trip(cities, TransportMode.BUS, "SNTRI", "Tunis", "Tozeur", 4, 7, 30, 420, 36, 4);
        trip(cities, TransportMode.PLANE, "Tunisair Express", "Tunis", "Djerba", 5, 17, 20, 60, 120, 0);
        trip(cities, TransportMode.TRAIN, "Trenitalia", "Rome", "Paris", 12, 6, 45, 660, 410, 17);
        trip(cities, TransportMode.FERRY, "Blue Star Ferries", "Istanbul", "Santorini", 14, 19, 0, 900, 330, 48);
        trip(cities, TransportMode.PLANE, "Emirates", "Tunis", "Dubai", 15, 15, 25, 340, 760, 40);
        trip(cities, TransportMode.PLANE, "Tunisair", "Paris", "Tunis", 11, 12, 10, 155, 350, 19);
    }

    private Destination destination(String country, String city) {
        return destinations.save(Destination.builder().country(country).city(city).userId(AGENT).build());
    }

    private void offer(String title, OfferType type, int price, int seats, Destination destination) {
        offers.save(Offer.builder().title(title).type(type).price(BigDecimal.valueOf(price)).availableSeats(seats)
                .destination(destination).userId(AGENT).build());
    }

    private void trip(List<Destination> cities, TransportMode mode, String company, String fromCity, String toCity,
                      int inDays, int hour, int minute, int durationMinutes, int price, int seats) {
        Destination from = find(cities, fromCity);
        Destination to = find(cities, toCity);
        if (from == null || to == null) {
            return; // an admin deleted this city
        }
        Instant departure = LocalDate.now(TUNIS).plusDays(inDays).atTime(hour, minute).atZone(TUNIS).toInstant();
        transportations.save(Transportation.builder().mode(mode).company(company).departureDestination(from)
                .arrivalDestination(to).departureTime(departure)
                .arrivalTime(departure.plus(Duration.ofMinutes(durationMinutes)))
                .price(BigDecimal.valueOf(price)).availableSeats(seats).userId(AGENT).build());
    }

    private static Destination find(List<Destination> cities, String city) {
        return cities.stream().filter(d -> d.getCity().equals(city)).findFirst().orElse(null);
    }
}
