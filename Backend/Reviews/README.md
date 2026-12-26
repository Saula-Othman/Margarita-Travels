# Reviews

Client reviews of the offers, with the reply of the agency, moderation and translation. Port **8085**, database `reviews_db` (MySQL, port 3311). Author: Mohamed Hadrich.

## Start

1. `docker compose up -d` at the root: MySQL, RabbitMQ, Keycloak and LibreTranslate. The first time, LibreTranslate downloads its models, so wait a few minutes.
2. Start the Config Server, Eureka and the Gateway, then `ReviewsApplication`.
3. Swagger: http://localhost:8085/swagger-ui.html. Through the gateway: http://localhost:8080/reviews/...

If LibreTranslate is off, everything works and the reviews stay in their language.

## What it does

- A client reviews an offer **only after the trip**: 1 to 5 stars, a comment, a score by criterion. One review by offer.
- An **agent or an admin writes the reply** of the agency. No AI.
- Forbidden words (English, French, Arabic) are refused, also when written with tricks.
- Anyone signed in can report a review. An agent hides it or shows it again.
- `?lang=en|fr|ar` translates the comment and the reply. A translation is saved, then reused.

## Who can do what

| Role | Actions |
|---|---|
| Visitor | Read the reviews and the statistics of an offer |
| CLIENT | Write, edit and delete own reviews, report |
| AGENT | Reply, hide or show, delete |
| ADMIN | Same as the agent, plus the criteria and the forbidden words |

All the addresses are in `Documentation/API-Contracts.md`.

## RabbitMQ (exchange `margarita.events`)

| Event | Direction | Effect |
|---|---|---|
| `booking.completed` | received from Booking | The client can review each offer of the trip |
| `offer.updated` | received from Cataloge | Action `DELETED`: the reviews of the offer are hidden |
| `review.created` | sent | reviewId, offerId, rating |

## Code

Each service is an interface (`ReviewService`) with its implementation (`ReviewServiceImpl`). Controllers use the interface and exchange DTOs only.

## If your database existed before the AI was removed

Run this once on `reviews_db` (phpMyAdmin, http://localhost:8090), or no reply can be saved:

```sql
ALTER TABLE agency_replies DROP COLUMN author_type;
```

## Tests

IntelliJ, Maven panel: Reviews, Lifecycle, `test`. No Docker needed (H2 in memory).
