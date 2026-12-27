# API Contracts - Margarita Agency

Source: team presentation (slides 9 to 15). Event payloads and shared rules are **proposed** and must be reviewed by the team before coding.

## 1. Shared rules

- **Access:** clients call only the API Gateway (`http://localhost:8080`). The gateway routes by service name from Eureka: `/<service-id in lowercase>/<path>`, for example `GET /cataloge/offers`. Inside a service, the path is the one listed below.
- **Format:** JSON, UTF-8. Dates in ISO 8601 (`2026-11-20T21:00:00Z`). IDs are `Long`.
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

Entity: `User(id, email, passwordHash, role)`

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /auth/register | Create an account | 201, 400, 409 |
| POST | /auth/login | Returns access and refresh tokens | 200, 401 |
| POST | /auth/refresh | New access token | 200, 401 |

Event published (optional): `user.registered`.

### Cataloge (port 8082, `cataloge_db`) - Othman Saula

Entities: `Offer(id, title, type, price, availableSeats)`, `Destination(id, country, city)`. One destination has many offers.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /offers | List and search offers | 200 |
| GET | /offers/{id} | Offer details | 200, 404 |
| POST | /offers | Create an offer (AGENT) | 201, 400, 401 |
| PUT | /offers/{id} | Update an offer (AGENT) | 200, 400, 404 |
| DELETE | /offers/{id} | Delete an offer (AGENT) | 204, 404 |

Called by: Booking (REST) to check availability.
Event published (optional): `offer.updated`.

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
| POST | /payments | Pay a booking | 201, 400, 402 |
| POST | /payments/{id}/refund | Refund a payment | 200, 404 |
| GET | /invoices/{id} | Get an invoice | 200, 404 |

Calls: Booking (REST, get amount and status).
Events published: `payment.done`, `payment.failed`.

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

Entities: `Reclamation(id, clientId, bookingId, sujet, description, categorie, priorite, statut, dates)`, `Reponse(id, auteurId, message, dateReponse)`. One claim has many answers. `bookingId` is the UUID of Booking and can be empty.

`/tickets` shows the claims in the team format: `Ticket(id, userId, bookingId, subject, status, messages)`, `Message(id, sender, content)`. `status` is `OPEN`, `IN_PROGRESS`, `CLOSED` or `REJECTED`. `sender` is `CLIENT` or `AGENCY`. The first message is the description of the client.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /tickets?page&size | A client gets their own tickets, AGENT and ADMIN get all | 200, 401 |
| POST | /tickets | Open a ticket, body `{subject, content, bookingId, category}` (CLIENT) | 201, 400, 403, 404, 503 |
| GET | /tickets/{id} | Ticket with messages (owner, AGENT, ADMIN) | 200, 403, 404 |
| POST | /tickets/{id}/messages | Add a message, body `{content}` (owner, AGENT, ADMIN) | 201, 400, 403, 404, 409 |
| PATCH | /tickets/{id}/status | Change status, body `{status}` (AGENT, ADMIN) | 200, 400, 403, 404, 409 |

The same claims with filters, priority and statistics are under `/api/reclamations`: see `Backend/Reclamation/README.md`.

Calls: Booking (REST, OpenFeign) to check that the booking exists and belongs to the client. If Booking is off: 503, nothing is saved.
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
  "data": { "bookingId": 5, "userId": 2, "offerId": 12 }
}
```

| Event | Published by | Listened by | `data` fields |
|---|---|---|---|
| booking.created | Booking | - | bookingId, userId, offerId, totalPrice |
| booking.cancelled | Booking | - | bookingId, userId, offerId |
| booking.completed | Booking | Reviews | bookingId, userId, offerId |
| payment.done | Payment | Loyalty-Promotions | paymentId, bookingId, userId, amount |
| payment.failed | Payment | - | paymentId, bookingId, reason |
| points.added | Loyalty-Promotions | - | userId, points |
| review.created | Reviews | - | reviewId, offerId, rating |
| ticket.opened / ticket.closed | Reclamation | - | ticketId, bookingId |
| user.registered (optional) | User | - | userId, email |
| offer.updated (optional) | Cataloge | - | offerId |

Note: `payment.done` needs `userId` so Loyalty can credit points. Payment gets it from Booking, so Booking's response must include `userId`.
