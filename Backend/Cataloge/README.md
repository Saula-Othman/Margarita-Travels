# Cataloge (M1)

The catalog of Margarita Agency: everything the agency sells. Developed by **Othman Saula**.

| | |
|---|---|
| Port | 8082 |
| Database | `cataloge_db`, MySQL on port 3308 |
| Name in Eureka | `CATALOGE` |
| Through the gateway | `http://localhost:8080/cataloge/...` |
| API documentation | http://localhost:8082/swagger-ui.html |

**Contents:** [Role](#1-role) · [Data](#2-data) · [API](#3-api) · [Errors](#4-errors) · [Seats](#5-seats-no-overbooking) · [Other modules](#6-relations-with-the-other-modules) · [Security](#7-security) · [Choices](#8-technical-choices) · [Code](#9-code) · [Run](#10-run) · [Test](#11-test) · [Frontend](#12-frontend) · [What is left](#13-what-is-left)

## 1. Role

| Cataloge does | Cataloge does not do |
|---|---|
| Destinations (country, city) | Bookings and travelers (Booking) |
| Offers: flights, hotels, tours | Payments and invoices (Payment) |
| Transport: plane, train, bus, ferry | Ratings and comments (Reviews) |
| Search with filters | Accounts, passwords and roles (Keycloak) |
| Available seats: check, reserve, release | |
| Tells the others when an offer changes (`offer.updated`) | |

## 2. Data

```mermaid
erDiagram
    DESTINATION ||--o{ OFFER : "has"
    DESTINATION ||--o{ TRANSPORTATION : "departure"
    DESTINATION ||--o{ TRANSPORTATION : "arrival"
    DESTINATION {
        bigint id PK
        string country
        string city
        string user_id
    }
    OFFER {
        bigint id PK
        string title
        enum type
        decimal price
        int available_seats
        string user_id
        datetime created_at
        bigint destination_id FK
    }
    TRANSPORTATION {
        bigint id PK
        enum mode
        string company
        bigint departure_destination_id FK
        bigint arrival_destination_id FK
        datetime departure_time
        datetime arrival_time
        decimal price
        int available_seats
        string user_id
        datetime created_at
    }
```

- `type`: `FLIGHT`, `HOTEL` or `TOUR`. `mode`: `PLANE`, `TRAIN`, `BUS` or `FERRY`.
- **`user_id`** is the Keycloak ID of the agent who created the line. It is a String and **not a foreign key**, because users are in another database.
- `price` is for one person, in TND.

**Rules**

| Rule | Answer if it is broken |
|---|---|
| The price is above 0, the seats are 0 or more, the title is not empty | 400 |
| Departure and arrival are two different cities | 400 |
| The arrival is after the departure | 400 |
| The same city and country cannot exist twice (upper and lower case are the same) | 409 |
| A destination used by an offer or a trip cannot be deleted | 409 |
| Nobody can take more seats than there are left | 409 |

## 3. API

The addresses below are inside the service. Through the gateway, add `/cataloge` in front: `/offers` becomes `/cataloge/offers`.

### Offers

| Method | Address | What it does | Answers |
|---|---|---|---|
| GET | `/offers` | List and search | 200 |
| GET | `/offers/{id}` | One offer | 200, 404 |
| POST | `/offers` | Create | 201, 400, 404 |
| PUT | `/offers/{id}` | Update | 200, 400, 404 |
| DELETE | `/offers/{id}` | Delete | 204, 404 |
| GET | `/offers/{id}/availability?seats=2` | Are there enough seats? | 200, 404 |
| PATCH | `/offers/{id}/reserve` | Take seats | 200, 400, 404, 409 |
| PATCH | `/offers/{id}/release` | Give seats back | 200, 400, 404 |

Filters of `GET /offers`, all optional and used together:

| Filter | Example |
|---|---|
| `q`: word in the title | `?q=night` |
| `type` | `?type=HOTEL` |
| `destinationId` | `?destinationId=1` |
| `minPrice`, `maxPrice` | `?minPrice=100&maxPrice=2000` |
| `available`: only with free seats | `?available=true` |

### Destinations

`GET`, `POST` on `/destinations`, and `GET`, `PUT`, `DELETE` on `/destinations/{id}`.

### Transport

The same addresses as the offers, with `/transportations`. Filters: `mode`, `departureId`, `arrivalId`, `departureAfter` (`2027-01-01T00:00:00Z`), `minPrice`, `maxPrice`, `available`. The earliest departure comes first.

### Examples

Create a destination: `POST /destinations`

```json
{ "country": "France", "city": "Paris", "userId": "22222222-2222-4222-8222-222222222222" }
```

Create an offer: `POST /offers`

```json
{
  "title": "4 nights near Montmartre",
  "type": "HOTEL",
  "price": 1450,
  "availableSeats": 6,
  "destinationId": 1,
  "userId": "22222222-2222-4222-8222-222222222222"
}
```

Answer (201):

```json
{
  "id": 1,
  "title": "4 nights near Montmartre",
  "type": "HOTEL",
  "price": 1450,
  "availableSeats": 6,
  "userId": "22222222-2222-4222-8222-222222222222",
  "createdAt": "2026-12-22T15:04:35.407Z",
  "destination": { "id": 1, "country": "France", "city": "Paris", "userId": "22222222-2222-4222-8222-222222222222" }
}
```

Create a trip: `POST /transportations`

```json
{
  "mode": "PLANE",
  "company": "Tunisair",
  "departureDestinationId": 2,
  "arrivalDestinationId": 1,
  "departureTime": "2027-01-10T08:15:00Z",
  "arrivalTime": "2027-01-10T10:45:00Z",
  "price": 345,
  "availableSeats": 21,
  "userId": "22222222-2222-4222-8222-222222222222"
}
```

`22222222-2222-4222-8222-222222222222` is the test user `agent1`.

## 4. Errors

Every error has the same format, shared by all the services:

```json
{
  "timestamp": "2026-12-22T15:04:35.560Z",
  "status": 409,
  "error": "Conflict",
  "message": "Offer 1 does not have 50 seat(s) left",
  "path": "/offers/1/reserve"
}
```

`400` invalid data, `404` not found, `409` against a rule. It is done in one place: `GlobalExceptionHandler`.

## 5. Seats: no overbooking

Two clients can ask for the last seat at the same moment. Reading the seats and then writing them would sell it twice. The check and the change are in **one SQL update**, so the database accepts only the first one:

```sql
update offer set available_seats = available_seats - :seats
where id = :id and available_seats >= :seats
```

If no line changed, there were not enough seats: the answer is `409`.

## 6. Relations with the other modules

```mermaid
flowchart LR
    Booking["Booking"] -->|"availability, reserve, release<br/>OpenFeign"| Cataloge["Cataloge"]
    Cataloge -->|"offer.updated"| Rabbit[("RabbitMQ<br/>margarita.events")]
    Reviews["Reviews"] -.->|"keeps offerId"| Cataloge
    Cataloge -.->|"keeps userId"| Keycloak["Keycloak / User"]
```

Cataloge does not call any service. Payment, Reclamation and Loyalty have no direct link with it: they work with the booking.

### How Booking calls Cataloge

```java
@FeignClient(name = "CATALOGE")
public interface CatalogeClient {

    @PatchMapping("/offers/{id}/reserve")
    OfferDto reserve(@PathVariable("id") Long id, @RequestBody SeatsDto seats);

    @PatchMapping("/offers/{id}/release")
    OfferDto release(@PathVariable("id") Long id, @RequestBody SeatsDto seats);
}

record SeatsDto(int seats) {}
record OfferDto(Long id, String title, BigDecimal price, int availableSeats) {}
```

- **Dependency needed:** `io.github.openfeign:feign-hc5`. Without it, Feign answers "Invalid HTTP method: PATCH".
- `reserve` checks the seats, takes them and returns the price: one call is enough to create a booking.
- `409` means not enough seats. When a booking is cancelled, call `release` with the same number.
- The call goes from service to service, found by Eureka. It does not pass through the gateway.

### Event `offer.updated`

Sent to the exchange `margarita.events` (type topic) with the routing key `offer.updated`, when an offer is created, updated or deleted, or when its seats change. Trips do not send events.

```json
{
  "eventId": "0b6f0c0e-6f2e-4a59-9a8b-0f1d0a7c5e11",
  "action": "SEATS_CHANGED",
  "offerId": 1,
  "title": "4 nights near Montmartre",
  "type": "HOTEL",
  "price": 1450.00,
  "availableSeats": 4,
  "destinationId": 1,
  "userId": "22222222-2222-4222-8222-222222222222",
  "occurredAt": "2026-12-22T15:04:35.534Z"
}
```

`action` is `CREATED`, `UPDATED`, `DELETED` or `SEATS_CHANGED`. The message leaves **after** the database has saved the change, so the others never hear about a change that failed. No service listens to it yet.

### If something is down

| Down | What happens |
|---|---|
| RabbitMQ | Offers still work. The event is lost, and a warning is written in the logs |
| MySQL | Cataloge cannot answer |
| Cataloge | Booking cannot check the seats, so it must refuse the booking with a clear message |

## 7. Security

The gateway checks the Keycloak token and the role:

| Request through the gateway | Who |
|---|---|
| `GET /cataloge/offers/**` | Everyone |
| Other `GET`, and `PATCH` | Any signed-in user |
| `POST`, `PUT`, `DELETE` | AGENT, ADMIN |

Cataloge does not check the token itself yet. See [what is left](#13-what-is-left).

## 8. Technical choices

| Choice | Why |
|---|---|
| **MySQL** | The data is linked (a destination has many offers), the seats need safe transactions, and the search combines filters. A relational database does this well |
| **Its own database** | The other services cannot read or break our tables. They must use the API |
| **IDs only** between services | A foreign key cannot point to another database |
| **OpenFeign** for the seats | Booking needs the answer before it can continue |
| **RabbitMQ** for `offer.updated` | The others only need to know. Cataloge must not wait for them |
| **DTO** (records) | The API does not change when the tables change, and nothing internal is shown |
| **JPA Specification** | One method for every mix of filters, instead of one query for each |
| **Interface + Impl** | The controller depends on what the service does, not on how |

**Tools:** Java 17, Spring Boot 4.1.3 (Web MVC, Data JPA, Validation, AMQP, Actuator), Spring Cloud 2025.1.4 (Eureka client, Config client), MySQL 8, Lombok, springdoc (Swagger), JUnit 5, Mockito, H2 for the tests.

## 9. Code

```
src/main/java/tn/esprit/mrgarita/margeritacataloge/
  controller/   addresses of the API
  service/      business rules (interface + Impl)
  repository/   access to the database
  entity/       tables
  dto/          JSON received and sent
  messaging/    offer.updated event and its publisher
  config/       errors, RabbitMQ, Swagger
```

A request goes through: `controller` → `service` → `repository` → MySQL.

## 10. Run

1. From the root of the repo: `docker compose up -d mysql-cataloge rabbitmq`
2. Start `Eureka_Server`, then `config-server`.
3. Start `MargeritaCatalogeApplication` in IntelliJ, or `mvn spring-boot:run` in `Backend/Cataloge`.
4. Open http://localhost:8082/swagger-ui.html and create a destination, then an offer.

The tables are created at the first start. They are empty: there is no sample data yet.

The port and the database address are not here. They are in the Config Server: `Backend/config-server/src/main/resources/config-repo/Cataloge.yml`.

| Problem | Solution |
|---|---|
| "Unable to load config data" | Start `config-server` first |
| "Communications link failure" | MySQL is off: `docker compose up -d mysql-cataloge` |
| `/actuator/health` says `DOWN` but the offers work | RabbitMQ is off: `docker compose up -d rabbitmq` |
| See the tables | http://localhost:8090 (phpMyAdmin), choose the Cataloge server |

## 11. Test

`mvn test` in `Backend/Cataloge`, or right click on `src/test/java` in IntelliJ, then "Run". Docker is not needed: the tests use H2, a database in memory.

| Class | Checks |
|---|---|
| `CatalogeServiceTests` | Create, search, update, delete, and the 409 rules |
| `TransportationServiceTests` | Trips, search, wrong route or times |
| `SeatsServiceTests` | Availability, reserve, not enough seats, release |
| `OfferEventPublisherTests` | The right message is sent, and RabbitMQ off does not block |
| `MargeritaCatalogeApplicationTests` | The application starts |

## 12. Frontend

In `Frontend/src/app/features/cataloge`:

| Page | Address | Who |
|---|---|---|
| Offers with filters | `/offers` | Everyone |
| One offer, with transport and reviews | `/offers/:id` | Everyone |
| Transport search | `/transport` | Everyone |
| Manage offers, destinations, transport | `/admin/offers`, `/admin/destinations`, `/admin/transport` | AGENT, ADMIN |

These pages still use sample data. They are not connected to this API yet.

## 13. What is left

- [ ] Take `userId` from the Keycloak token instead of the request
- [ ] Check the role in Cataloge too, because port 8082 can be called without the gateway
- [ ] An agent changes only their own offers, an admin changes all
- [ ] Gateway: destinations and transport public, and `PATCH` (seats) closed to clients
- [ ] Connect the frontend pages
- [ ] Address `/micro1` (`server.servlet.context-path`), once the value is confirmed
- [ ] Dates and status of an offer (draft, published, expired)
- [ ] Pages in the answer of `GET /offers`
