# API Contracts - Margarita Agency

Source: team presentation (slides 9 to 15). Event payloads and shared rules are **proposed** and must be reviewed by the team before coding.

## 1. Shared rules

- **Access:** clients call only the API Gateway (`http://localhost:8080`). The gateway routes by service name from Eureka: `/<service-id in lowercase>/<path>`, for example `GET /cataloge/offers`. Inside a service, the path is the one listed below.
- **Format:** JSON, UTF-8. Dates in ISO 8601 (`2026-11-20T21:00:00Z`). IDs are `Long`, except `userId`, which is a String (Keycloak ID).
- **Entities vs DTOs:** controllers receive and return DTOs, never JPA entities.
- **No foreign keys across services.** Services reference each other by ID only (`userId`, `offerId`, `bookingId`).
- **Roles:** `CLIENT`, `AGENT`, `ADMIN`.

### Status codes

| Code | Meaning |
|---|---|
| 200 | OK |
| 201 | Created |
| 204 | No content (successful delete) |
| 400 | Invalid request or validation error |
| 401 | Not authenticated |
| 402 | Payment failed |
| 403 | Not allowed |
| 404 | Not found |
| 409 | Conflict (for example, no seats left, booking already cancelled) |
| 410 | Gone (expired promo code) |

### Error format (all services)

```json
{
  "timestamp": "2026-11-20T21:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Offer 12 not found",
  "path": "/offers/12"
}
```

## 2. Services

### User (port 8081, `user_db`) - built by the whole team

Entity: `UserProfile(id, userId, email, firstName, lastName, phone, address, createdAt)`

Registration, login, passwords and roles are handled by **Keycloak**, not by this service. New accounts get the role `CLIENT`. `userId` is the Keycloak ID (claim `sub` of the token, a String). It is the value every other service stores as `userId`.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /users/me | My profile, created from the token on the first call | 200, 401 |
| PUT | /users/me | Edit my profile, body `{firstName, lastName, phone, address}` | 200, 400, 401 |
| GET | /users | List users (ADMIN) | 200, 401, 403 |
| GET | /users/{userId} | One user (AGENT, ADMIN) | 200, 401, 403, 404 |

This service checks the token itself. A service that calls it with Feign must forward the `Authorization` header. A user who has never called `/users/me` has no profile yet, so `/users/{userId}` returns 404.

### Cataloge (port 8082, `cataloge_db`) - Othman Saula

Entities: `Offer(id, title, type, price, availableSeats)`, `Destination(id, country, city)`. One destination has many offers.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /offers | List and search offers | 200 |
| GET | /offers/{id} | Offer details | 200, 404 |
| POST | /offers | Create an offer (AGENT) | 201, 400, 401 |
| PUT | /offers/{id} | Update an offer (AGENT) | 200, 400, 404 |
| DELETE | /offers/{id} | Delete an offer (AGENT) | 204, 404 |
| GET | /offers/{id}/availability?seats=n | Enough seats? Returns `{id, available, availableSeats, price}` | 200, 404 |
| PATCH | /offers/{id}/reserve | Take seats, body `{"seats": n}` (called by Booking) | 200, 400, 404, 409 |
| PATCH | /offers/{id}/release | Give seats back, body `{"seats": n}` (called by Booking on cancel) | 200, 400, 404 |

`/destinations` (CRUD) and `/transportations` (CRUD, same `availability`, `reserve` and `release` endpoints) are also exposed. Every entity carries a `userId` (String, Keycloak id).

Called by: Booking (REST) to check availability.
Event published: `offer.updated` on exchange `margarita.events` (topic, routing key `offer.updated`), JSON body `{eventId, action, offerId, title, type, price, availableSeats, destinationId, userId, occurredAt}`. `action` is `CREATED`, `UPDATED`, `DELETED` or `SEATS_CHANGED`. Sent after the database commit.

### Booking (port 8083, `booking_db`) - Aziz Ben Rebai

Entities: `Booking(id, userId, offerId, status, totalPrice)`, `Traveler(id, fullName, age)`. One booking has one or more travelers.

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /bookings | Create a booking | 201, 400, 409 |
| GET | /bookings/{id} | Booking details | 200, 404 |
| PATCH | /bookings/{id}/cancel | Cancel a booking | 200, 404, 409 |

Calls: Cataloge (REST, check availability; fallback: answer 503 or refuse the booking if Cataloge is down).
Events published: `booking.created`, `booking.cancelled`, `booking.completed`.

### Payment (port 8084, `payment_db`) - Omaima Akari

Entities: `Payment(id, bookingId, amount, method, status)`, `Invoice(id, pdfUrl, issuedAt)`. One payment has one invoice.

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /payments | Pay a booking, or its next installment. Optional `promoCode`, with the first one | 201, 400, 401, 402, 404, 409, 503 |
| GET | /payments/me | Payments of the signed-in user (`page`, `size`) | 200, 400, 401 |
| GET | /payments/{id} | One payment (the owner) | 200, 401, 404 |
| GET | /payments/plans/{bookingId} | Installments of a booking | 200, 401, 404 |
| GET | /payments/plans/{bookingId}/refund | Result of a cancellation | 200, 401, 404, 409 |
| POST | /payments/plans/{bookingId}/cancel | Refund a booking (AGENT, ADMIN) | 200, 401, 403, 409 |
| POST | /payments/{id}/refund | Refund a payment (AGENT, ADMIN) | 200, 401, 403, 404, 409 |
| GET | /payments/wallet | Money in the wallet | 200, 401 |
| GET | /payments/notifications | Last messages of the user | 200, 401 |
| GET | /payments/convert | Price in EUR or USD (`amount`, `currency`) | 200, 400, 401 |
| GET | /payments/admin/dashboard | Figures of a period (AGENT, ADMIN) | 200, 400, 401, 403 |
| GET | /payments/admin/report.pdf, /payments/admin/report.xlsx | The same, as a file (AGENT, ADMIN) | 200, 400, 401, 403 |
| GET | /invoices/{id} | Get an invoice (the owner) | 200, 401, 404 |
| GET | /invoices/{id}/pdf | The invoice as a PDF | 200, 401, 404 |

Calls: Booking (REST, get amount and status), Loyalty-Promotions (REST, check the promo code).
Listens to: `booking.cancelled` (gives the money back to the wallet).
Events published: `payment.done`, `payment.failed`, `payment.refunded`.

### Reviews (port 8085, `reviews_db`) - Mohamed Hadrich

Entity: `Review(id, userId, offerId, rating, comment)`

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /reviews | Add a review | 201, 400, 403 |
| GET | /offers/{id}/reviews | Reviews of an offer | 200 |
| DELETE | /reviews/{id} | Delete a review | 204, 404 |

Listens to: `booking.completed` (a client can review only after a completed booking).
Event published: `review.created`.

### Reclamation (port 8086, `reclamation_db`) - Bilel Nagati

Entities: `Ticket(id, userId, bookingId, subject, status)`, `Message(id, sender, content)`. One ticket has many messages.

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /tickets | Open a ticket | 201, 400 |
| GET | /tickets/{id} | Ticket with messages | 200, 404 |
| POST | /tickets/{id}/messages | Add a message | 201, 404 |
| PATCH | /tickets/{id}/status | Change status (close) | 200, 404 |

Calls: Booking (REST, check that the booking exists).
Events published: `ticket.opened`, `ticket.closed`.

### Loyalty-Promotions (port 8087, `loyalty_db`) - Mohamed Salah Boughzela

Entities: `LoyaltyAccount(userId, points)`, `PromoCode(code, discountPct, expiresAt, active)`

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /loyalty/{userId} | Points balance | 200, 404 |
| POST | /promos | Create a promo code (ADMIN) | 201, 400 |
| POST | /promos/validate | Check a code | 200, 404, 410 |

Listens to: `payment.done` (adds points).
Event published: `points.added`.

## 3. Interactions

| From | To | Type | Purpose |
|---|---|---|---|
| Booking | Cataloge | Synchronous (REST / OpenFeign) | Check availability before booking |
| Payment | Booking | Synchronous (REST / OpenFeign) | Get amount and status |
| Payment | Loyalty-Promotions | Synchronous (REST / OpenFeign) | Check the promo code |
| Reclamation | Booking | Synchronous (REST / OpenFeign) | Check the booking exists |
| Booking | Reviews | Asynchronous (RabbitMQ) | `booking.completed` unlocks reviews |
| Payment | Loyalty-Promotions | Asynchronous (RabbitMQ) | `payment.done` adds points |

Synchronous is used when the caller needs the answer now. Asynchronous is used when the other service can react later and the caller must not wait or fail.

## 4. RabbitMQ events (proposed convention)

- One topic exchange: `margarita.events`. Routing key = event name (`booking.completed`).
- Each listener has its own queue, for example `reviews.booking-completed`.
- Message format:

```json
{
  "eventId": "uuid",
  "type": "booking.completed",
  "occurredAt": "2026-11-20T21:00:00Z",
  "data": { "bookingId": 5, "userId": "11111111-1111-4111-8111-111111111111", "offerId": 12 }
}
```

| Event | Published by | Listened by | `data` fields |
|---|---|---|---|
| booking.created | Booking | - | bookingId, userId, offerId, totalPrice |
| booking.cancelled | Booking | - | bookingId, userId, offerId |
| booking.completed | Booking | Reviews | bookingId, userId, offerId |
| payment.done | Payment | Loyalty-Promotions | paymentId, bookingId, userId, amount |
| payment.failed | Payment | Booking | paymentId, bookingId, reason |
| payment.refunded | Payment | Booking, Loyalty-Promotions | bookingId, userId, refundPercent |
| points.added | Loyalty-Promotions | - | userId, points |
| review.created | Reviews | - | reviewId, offerId, rating |
| ticket.opened / ticket.closed | Reclamation | - | ticketId, bookingId |
| offer.updated (optional) | Cataloge | - | offerId |

Note: `payment.done` needs `userId` so Loyalty can credit points. Payment gets it from Booking, so Booking's response must include `userId`.
