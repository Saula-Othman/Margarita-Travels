# Loyalty-Promotions (M6)

The loyalty points and the promo codes of Margarita Agency. Developed by **Mohamed Salah Boughzela**.

| | |
|---|---|
| Port | 8087 |
| Database | `loyalty_db`, MySQL on port 3313 |
| Name in Eureka | `LOYALTY-PROMOTIONS` |
| Through the gateway | `http://localhost:8080/loyalty-promotions/...` |
| API documentation | http://localhost:8087/swagger-ui.html |

**Contents:** [Role](#1-role) · [Data](#2-data) · [API](#3-api) · [Points](#4-points) · [Events](#5-events) · [Security](#6-security) · [Errors](#7-errors) · [Failures](#8-what-happens-when-something-stops) · [Run and test](#9-run-and-test)

## 1. Role

| Loyalty-Promotions does | It does not do |
|---|---|
| Keeps the points of each client | Payments and invoices (Payment) |
| Adds points when a payment is done | Bookings and cancellations (Booking) |
| Takes points back after a refund | Accounts, passwords and roles (Keycloak) |
| Creates and lists promo codes (admin) | Applying a discount to a price (Payment does it) |
| Checks a promo code (Payment calls it) | |

## 2. Data

```mermaid
erDiagram
    LOYALTY_ACCOUNT {
        string user_id PK "Keycloak sub"
        bigint points
        datetime updated_at
        bigint version "optimistic lock"
    }
    PROMO_CODE {
        string code PK "upper case"
        int discount_pct
        datetime expires_at
        boolean active
        datetime created_at
    }
    BOOKING_POINTS {
        string booking_id PK "UUID of the booking"
        string user_id
        bigint points "earned by the payment"
        int refund_percent "null until a refund"
    }
    PROCESSED_EVENT {
        string event_id PK
        datetime processed_at
    }
```

- `user_id` is the `sub` of the Keycloak token (a UUID, kept as text).
- `booking_points` remembers what each booking earned, so a refund can take back the right part.
- `processed_event` keeps the `eventId` of every message already handled, so a message that arrives twice counts once.
- The tables have no foreign keys between them.

## 3. API

Through the gateway, put `/loyalty-promotions` before each path.

| Method | Path | Who | What it does | Answers |
|---|---|---|---|---|
| GET | `/loyalty/me` | signed-in user | Points of the caller (0 before the first payment) | 200, 401 |
| GET | `/loyalty/{userId}` | the owner, or ADMIN | Points of one user | 200, 401, 403 |
| GET | `/promos` | ADMIN | All the codes, newest first | 200, 401, 403 |
| POST | `/promos` | ADMIN | Creates a code | 201, 400, 401, 403, 409 |
| POST | `/promos/validate` | anyone, Payment calls it | Checks a code | 200, 404, 410 |

Create a code:

```json
{ "code": "SUMMER26", "discountPct": 15, "expiresAt": "2030-06-30T23:59:59Z" }
```

Check a code (the answer of a good code):

```json
{ "code": "SUMMER26", "valid": true, "active": true, "discountPct": 15, "expiresAt": "2030-06-30T23:59:59Z" }
```

- The code is saved in upper case: `summer26` and `SUMMER26` are the same code.
- `discountPct` is between 1 and 100, and `expiresAt` must be in the future.
- `404` unknown code. `410` code switched off or expired.

## 4. Points

- **1 point for each 10 TND paid**, rounded down: 259.90 TND gives 25 points. The 10 can be changed with `loyalty.points.amount-per-point`.
- The account is created at the first payment. Before that, `/loyalty/me` answers 200 with 0 points.
- After a refund of `refundPercent` %, the service takes back that part of the points of the booking, rounded down. 25 points refunded at 50 % take back 12, so 13 remain.
- The balance never goes under 0.

## 5. Events

Messages go through the exchange `margarita.events` (RabbitMQ). Each one has the same envelope: `{ eventId, type, occurredAt, data }`.

| Event | Direction | Sent by | What Loyalty does |
|---|---|---|---|
| `payment.done` | listens, queue `loyalty.payment-done` | Payment | Adds the points |
| `booking.cancelled` | listens, queue `loyalty.booking-cancelled` | Booking | Takes back points (`refundPercent`) |
| `payment.refunded` | listens, same queue | Payment | Takes back points (`refundPercent`) |
| `points.added` | publishes | Loyalty | Tells that points were added |

`payment.done` data: `paymentId`, `bookingId` (UUID), `userId`, `amount`.
`booking.cancelled` and `payment.refunded` data: `bookingId`, `userId`, `refundPercent` (0 to 100).

Rules for the messages:

- A message already handled (same `eventId`) is skipped.
- A cancellation and a refund of the same booking take points back **once**.
- A cancellation that arrives before its payment is saved: the late payment then adds only the points the client keeps.
- A message with a missing `userId`, or a `refundPercent` outside 0 to 100, is skipped and logged. It is not retried, because retrying cannot repair it.
- A cancellation that names another user than the payment is skipped.

## 6. Security

- The gateway checks the token. The service checks it again with Keycloak (`issuer-uri` in `config-repo/Loyalty-Promotions.yml`), so a call that does not go through the gateway is also protected.
- `/loyalty/**` needs a token. `/loyalty/{userId}` answers 403 if the token is not the owner and not ADMIN.
- `GET /promos` and `POST /promos` need the role ADMIN.
- `POST /promos/validate` is open on purpose: Payment calls it from service to service, without a user token.
- `/actuator/**` is open.

## 7. Errors

All the errors have the same JSON:

```json
{ "timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "/promos/validate" }
```

| Status | When |
|---|---|
| 400 | A field is wrong (the message lists them) |
| 401 | No token, or a bad one |
| 403 | The token is not the owner and not ADMIN |
| 404 | Unknown promo code |
| 409 | The promo code already exists |
| 410 | Promo code expired or switched off |

## 8. What happens when something stops

| Stopped | Result |
|---|---|
| Loyalty-Promotions | The messages wait in its queues (durable). It reads them when it starts again. A payment with a promo code is refused, a payment without a code works |
| Payment or Booking | No new message. Loyalty keeps answering its API |
| RabbitMQ | The API works. No point is added or taken back until it starts again |
| MySQL `loyalty_db` | The service cannot answer. The messages stay in RabbitMQ |
| The gateway | The other services and RabbitMQ work. Loyalty is no longer reachable through the site |

## 9. Run and test

You need Docker Desktop, JDK 17 and Maven. From the root of the repo:

```
docker compose up -d
```

Then start, in this order: `Eureka_Server`, `config-server`, and this service:

```
cd Backend/Loyalty-Promotions
mvn spring-boot:run
```

Test:

```
mvn test
```

The tests do not need Docker. They run on H2 and do not connect to RabbitMQ.

| Test file | What it checks |
|---|---|
| `LoyaltyServiceTest` | Points, accounts, messages received twice |
| `CancellationTest` | Refunds, late payments, wrong user, invalid messages |
| `PromoServiceTest` | Creating, listing and checking codes |
| `PromoControllerTest` | Status codes and error JSON |
| `LoyaltySecurityTest` | Owner or ADMIN rule, ADMIN-only routes, 401 and 403 |
| `PaymentDoneEventFormatTest` | The real message of Payment is read correctly |

Docker image of this service: `docker build -t loyalty-promotions .` in this folder.
