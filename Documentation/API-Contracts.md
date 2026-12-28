# API Contracts - Margarita Agency

These are the addresses, answers and events of the services in `main`. Tell the team before you change one of them.

## 1. Shared rules

- **Access:** clients call only the API Gateway (`http://localhost:8080`). The gateway routes by service name from Eureka: `/<service-id in lowercase>/<path>`, for example `GET /cataloge/offers`. Inside a service, the path is the one listed below.
- **Format:** JSON, UTF-8. Dates in ISO 8601 (`2026-11-20T21:00:00Z`). IDs are `Long`, except `userId` (a String, the Keycloak ID) and the IDs of Booking (UUID).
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

Entities: `Destination(id, country, city, userId)`, `Offer(id, title, type, price, availableSeats, userId, createdAt, destination, averageRating, reviewCount, bookingCount)`, `Transportation(id, mode, company, departureDestination, arrivalDestination, departureTime, arrivalTime, price, availableSeats, userId, createdAt)`. One destination has many offers. A trip links two destinations.

`type` is `FLIGHT`, `HOTEL` or `TOUR`. `mode` is `PLANE`, `TRAIN`, `BUS` or `FERRY`. `userId` is the agent who created the line: it comes from the token, never from the body.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /offers?q&type&destinationId&minPrice&maxPrice&available&sort | List and search offers (public). `sort`: `RATING` or `POPULAR` | 200, 400 |
| GET | /offers/{id} | Offer details with its rating (public) | 200, 404 |
| POST | /offers | Create an offer (AGENT, ADMIN) | 201, 400, 401, 403, 404 |
| PUT | /offers/{id} | Update an offer (the agent who created it, ADMIN) | 200, 400, 401, 403, 404 |
| DELETE | /offers/{id} | Delete an offer (the agent who created it, ADMIN) | 204, 401, 403, 404 |
| GET | /offers/{id}/availability?seats=n | Enough seats? Returns `{id, available, availableSeats, price}` | 200, 404 |
| PATCH | /offers/{id}/reserve | Take seats, body `{"seats": n}` (Booking only, closed on the gateway) | 200, 400, 404, 409 |
| PATCH | /offers/{id}/release | Give seats back, body `{"seats": n}` (Booking only, closed on the gateway) | 200, 400, 404 |
| GET / POST | /destinations | List (public), create (AGENT, ADMIN) | 200, 201, 400, 401, 403, 409 |
| GET / PUT / DELETE | /destinations/{id} | One destination. 409 if it already exists or is still used | 200, 204, 400, 401, 403, 404, 409 |
| GET / POST | /transportations?mode&departureId&arrivalId&departureAfter&minPrice&maxPrice&available | Search trips (public), create (AGENT, ADMIN) | 200, 201, 400, 401, 403, 404 |
| GET / PUT / DELETE | /transportations/{id} | One trip. Same `availability`, `reserve` and `release` as the offers | 200, 204, 400, 401, 403, 404 |

Called by: Booking (REST, OpenFeign) to check, take and give back seats. If Cataloge is off, Booking answers 503.
Calls: Reviews (REST, OpenFeign), `GET /offers/{id}/reviews/stats`. If Reviews is off, the last saved rating is shown.
Listens to: `review.created` (updates the rating), `booking.completed` (counts the finished trips).
Event published: `offer.updated` on exchange `margarita.events` (topic, routing key `offer.updated`), JSON body `{eventId, action, offerId, title, type, price, availableSeats, destinationId, userId, occurredAt}`. `action` is `CREATED`, `UPDATED`, `DELETED` or `SEATS_CHANGED`. Sent after the database commit. Reviews listens to it.

### Booking (port 8083, `booking_db`) - Aziz Ben Rebai

Entities: `Booking(id, userId, status, totalPrice, createdAt, cancellationPolicy)`, `BookingItem(id, offerId, quantity, unitPrice, startDate)`, `CancellationPolicy(id, deadlineHours, refundPercent)`. One booking has one or more items. The IDs of this service are UUIDs (text).

`status` is `PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED` or `REFUNDED`.

| Method | URI | Description | Responses |
|---|---|---|---|
| POST | /bookings | Create a booking and take the seats, body `{userId, cancellationPolicyId, items: [{offerId, quantity, startDate}]}` | 201, 400, 403, 404, 409, 503 |
| GET | /bookings?userId | A client gets his own bookings, AGENT and ADMIN get all | 200, 403 |
| GET | /bookings/{id} | Booking details (owner, AGENT, ADMIN, other services) | 200, 404 |
| PATCH | /bookings/{id}/cancel | Cancel, returns `{bookingId, status, refundPercent, refundAmount}` | 200, 404, 409 |
| PATCH | /bookings/{id}/status | Change the status, `COMPLETED` after the trip (AGENT, ADMIN) | 200, 403, 404, 409 |
| GET / POST | /cancellation-policies | List (signed-in user), create (AGENT, ADMIN) | 200, 201, 400, 403 |
| GET / PUT / DELETE | /cancellation-policies/{id} | One policy. 409 if a booking uses it | 200, 204, 403, 404, 409 |

Calls: Cataloge (REST, OpenFeign) to check, take and give back seats. If Cataloge is down: 503, nothing is saved.
Listens to: `payment.done` (CONFIRMED), `payment.failed` (CANCELLED), `payment.refunded` (REFUNDED).
Events published: `booking.cancelled`, `booking.completed`.

### Payment (port 8084, `payment_db`) - Omaima Akari

Entities: `Payment(id, bookingId, userId, amount, method, status, installments, currency, refundAmount, promoCode, createdAt)`, `Invoice(id, invoiceNumber, issuedAt)`. A successful payment has one invoice.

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

Entities: `Review(id, userId, offerId, rating, comment, originalLanguage, status)`, `AgencyReply(id, agentId, content, language)`, `Criterion(id, name, active)`, `ReviewCriterionRating`, `ReviewReport`, `ReviewTranslation`, `ReviewEligibility(userId, offerId, bookingId)`, `BadWord(id, word, language)`. One review has at most one reply, written by an agent or an admin.

`status` is `VISIBLE`, `REPORTED` or `HIDDEN`. `?lang=en|fr|ar` translates the comment and the reply (LibreTranslate, port 5000). The author always comes from the token.

| Method | URI | Description | Responses |
|---|---|---|---|
| GET | /offers/{offerId}/reviews?page&size&sort&rating&lang | Visible reviews of an offer (public). `sort`: `recent`, `best`, `worst` | 200, 400 |
| GET | /offers/{offerId}/reviews/stats | Average, number of reviews, stars, average by criterion (public) | 200 |
| GET | /reviews/{id}?lang | One review | 200, 404 |
| POST | /reviews | Add a review, body `{offerId, rating, comment, criteria}` (CLIENT, after the trip) | 201, 400, 403, 409 |
| PUT | /reviews/{id} | Edit my review (author) | 200, 400, 403, 404 |
| DELETE | /reviews/{id} | Delete a review (author, AGENT, ADMIN) | 204, 403, 404 |
| GET | /reviews/me | My reviews (CLIENT) | 200 |
| GET | /reviews/me/eligible | Offers I can still review (CLIENT) | 200 |
| POST | /reviews/{id}/report | Report a review, body `{reason}` (signed-in user) | 201, 400, 404, 409 |
| GET | /reviews?status&page&size | All the reviews, for moderation (AGENT, ADMIN) | 200, 403 |
| PATCH | /reviews/{id}/status | Show or hide a review, body `{status}` (AGENT, ADMIN) | 200, 400, 404 |
| POST / PUT | /reviews/{id}/reply | Write or edit the reply of the agency, body `{content}` (AGENT, ADMIN) | 200, 400, 403, 404 |
| DELETE | /reviews/{id}/reply | Delete the reply (AGENT, ADMIN) | 204, 404 |
| GET / POST | /criteria | List the criteria (signed-in user), add one (ADMIN) | 200, 201, 409 |
| DELETE | /criteria/{id} | Disable a criterion (ADMIN) | 204, 404 |
| GET / POST | /bad-words | List or add forbidden words (ADMIN) | 200, 201, 409 |
| DELETE | /bad-words/{id} | Remove a forbidden word (ADMIN) | 204, 404 |

Listens to: `booking.completed` (a client can review only after a completed booking; `data` is `{bookingId, userId, offerIds}`, a list because a booking can have several offers), `offer.updated` (hides the reviews of a deleted offer).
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
| GET | /loyalty/me | Points balance of the signed-in user (0 before the first payment) | 200, 401 |
| GET | /loyalty/{userId} | Points balance (the owner or an ADMIN) | 200, 401, 403 |
| GET | /promos | List of the promo codes (ADMIN) | 200, 401, 403 |
| POST | /promos | Create a promo code (ADMIN) | 201, 400, 401, 403, 409 |
| POST | /promos/validate | Check a code | 200, 404, 410 |

Listens to: `payment.done` (adds points), `booking.cancelled` and `payment.refunded` (take back the points, in proportion to the refund).
Event published: `points.added`.

## 3. Interactions

| From | To | Type | Purpose |
|---|---|---|---|
| Booking | Cataloge | Synchronous (REST / OpenFeign) | Check, reserve and release seats |
| Cataloge | Reviews | Synchronous (REST / OpenFeign) | Get the rating of an offer |
| Payment | Booking | Synchronous (REST / OpenFeign) | Get amount and status |
| Payment | Loyalty-Promotions | Synchronous (REST / OpenFeign) | Check the promo code |
| Reclamation | Booking | Synchronous (REST / OpenFeign) | Check the booking exists |
| Booking | Reviews, Cataloge | Asynchronous (RabbitMQ) | `booking.completed` unlocks reviews and counts the trip |
| Payment | Booking, Loyalty-Promotions | Asynchronous (RabbitMQ) | `payment.done` confirms the booking and adds points |
| Payment | Booking | Asynchronous (RabbitMQ) | `payment.failed` cancels the booking |
| Payment | Booking, Loyalty-Promotions | Asynchronous (RabbitMQ) | `payment.refunded` updates the booking and takes back points |
| Booking | Payment, Loyalty-Promotions | Asynchronous (RabbitMQ) | `booking.cancelled` gives the money back and takes back points |
| Reviews | Cataloge | Asynchronous (RabbitMQ) | `review.created` updates the rating |
| Cataloge | Reviews | Asynchronous (RabbitMQ) | `offer.updated` hides the reviews of a deleted offer |

Synchronous is used when the caller needs the answer now. Asynchronous is used when the other service can react later and the caller must not wait or fail.

## 4. RabbitMQ events

- One topic exchange: `margarita.events`. Routing key = event name (`booking.completed`).
- Each listener has its own queue, for example `reviews.booking-completed`.
- Message format:

```json
{
  "eventId": "uuid",
  "type": "booking.completed",
  "occurredAt": "2026-11-20T21:00:00Z",
  "data": { "bookingId": "uuid", "userId": "11111111-1111-4111-8111-111111111111", "offerIds": ["12"] }
}
```

| Event | Published by | Listened by | `data` fields |
|---|---|---|---|
| booking.cancelled | Booking | Payment, Loyalty-Promotions | bookingId, userId, refundPercent |
| booking.completed | Booking | Reviews, Cataloge | bookingId, userId, offerIds |
| payment.done | Payment | Booking, Loyalty-Promotions | paymentId, bookingId, userId, amount |
| payment.failed | Payment | Booking | paymentId, bookingId, reason |
| payment.refunded | Payment | Booking, Loyalty-Promotions | bookingId, userId, refundPercent |
| points.added | Loyalty-Promotions | - | userId, points |
| review.created | Reviews | Cataloge | reviewId, offerId, rating |
| ticket.opened / ticket.closed | Reclamation | - | ticketId, bookingId |
| offer.updated | Cataloge | Reviews | see Cataloge above: this event has no `data` block |

Note: `payment.done` needs `userId` so Loyalty can credit points. Payment gets it from Booking, so Booking's response must include `userId`.
