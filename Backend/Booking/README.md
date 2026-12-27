# Booking (M2)

Bookings and cancellation policies of Margarita Agency. Developed by **Aziz Ben Rebai**.

| | |
|---|---|
| Port | 8083 |
| Database | `booking_db`, MySQL on port 3309 |
| Name in Eureka | `BOOKING` |
| Through the gateway | `http://localhost:8080/booking/...` |
| API documentation | http://localhost:8083/swagger-ui.html |

## 1. Data

```mermaid
erDiagram
    CANCELLATION_POLICIES ||--o{ BOOKINGS : "decides the refund of"
    BOOKINGS ||--|{ BOOKING_ITEMS : "contains"
    BOOKINGS {
        string id PK "UUID"
        string client_id "userId, from Keycloak"
        enum status
        decimal total_amount
        datetime created_at
        string cancellation_policy_id FK
    }
    BOOKING_ITEMS {
        string id PK "UUID"
        string offer_id "from Cataloge"
        int quantity
        decimal unit_price
        date start_date
        string booking_id FK
    }
    CANCELLATION_POLICIES {
        string id PK "UUID"
        int deadline_hours
        int refund_percent
    }
```

- The IDs of the user and of the offer are **not foreign keys**: they are in other databases.
- `unit_price` is a copy of the price on the day of the booking. If the agency changes the offer later, the client keeps this price.

## 2. Status

```mermaid
stateDiagram-v2
    [*] --> PENDING: seats taken
    PENDING --> CONFIRMED: payment.done
    PENDING --> CANCELLED: client cancels, or payment.failed
    CONFIRMED --> CANCELLED: client cancels
    CONFIRMED --> REFUNDED: payment.refunded
    CONFIRMED --> COMPLETED: agent, after the trip
```

- The seats go back to Cataloge when a booking is cancelled or refunded, and only once.
- A cancelled booking cannot become active again, and only a paid trip can be completed (409).

## 3. API

| Method | URI | Who | Responses |
|---|---|---|---|
| POST | `/bookings` | Signed in. A client books only for himself | 201, 400, 403, 404, 409, 503 |
| GET | `/bookings?userId` | A client sees his own bookings, AGENT and ADMIN see all | 200, 403 |
| GET | `/bookings/{id}` | Owner, AGENT, ADMIN, other services | 200, 404 |
| PATCH | `/bookings/{id}/cancel` | Owner, AGENT, ADMIN. Returns `refundPercent` and `refundAmount` | 200, 404, 409 |
| PATCH | `/bookings/{id}/status` | AGENT, ADMIN | 200, 403, 404, 409 |
| GET | `/cancellation-policies`, `/cancellation-policies/{id}` | Signed in | 200, 404 |
| POST | `/cancellation-policies` | AGENT, ADMIN | 201, 400, 403 |
| PUT, DELETE | `/cancellation-policies/{id}` | AGENT, ADMIN. 409 if a booking uses it | 200, 204, 403, 404, 409 |

```json
{
  "userId": "11111111-1111-4111-8111-111111111111",
  "cancellationPolicyId": "<id from GET /cancellation-policies>",
  "items": [{ "offerId": "12", "quantity": 2, "startDate": "2027-03-01" }]
}
```

`startDate` cannot be in the past (400). Errors have the format of the team: `timestamp`, `status`, `error`, `message`, `path`.

**Cancellation policy:** `deadlineHours: 72, refundPercent: 50` gives back 50% if the client cancels at least 72 hours before the trip, then nothing. An empty database gets three policies at the first start: 168 h and 100%, 72 h and 50%, 24 h and 25%.

## 4. Relations with the other modules

| With | How | Why |
|---|---|---|
| Cataloge | REST (OpenFeign): `availability`, `reserve`, `release` | The client must know now if there are seats |
| Payment, Reclamation | They call `GET /bookings/{id}` | To read the amount or check the owner |
| Payment | Listens to `payment.done`, `payment.failed`, `payment.refunded` | The payment can take time, nobody waits |
| Payment, Loyalty-Promotions | Sends `booking.cancelled` (bookingId, userId, refundPercent) | Refund the client, take back the points |
| Reviews, Cataloge | Sends `booking.completed` (bookingId, userId, offerIds) | Allow the review, count the finished trips |

**If something is down**

- **Cataloge:** the answer is 503 and nothing is saved. If a booking fails after taking seats, they are given back.
- **RabbitMQ:** the booking still works, and the error is written in the logs.
- **Paid after a cancellation:** Booking asks for a full refund.

## 5. Run

1. At the root: `docker compose up -d`.
2. Start Eureka, the Config Server, the Gateway, Cataloge, then `BookingApplication`.

Docker image: `docker build -t margarita-booking Backend/Booking`.

**Tests:** IntelliJ, Maven panel, Booking, Lifecycle, `test`. No Docker needed (H2 in memory).
