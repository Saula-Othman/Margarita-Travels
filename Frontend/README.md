# Margarita Agency: frontend

Angular 21 app for the whole team: a client site and a back office for agents and admins.

## Start

You need Node.js 20.19, 22.12, or 24 and newer (check with `node -v`).

```
docker compose up -d keycloak      (from the root of the repo, for the sign-in)
cd Frontend
npm install
npm start
```

Open http://localhost:4200. Keycloak is needed to sign in. The Cataloge pages call the gateway (port 8080), and show sample data when it is off. The other pages still use sample data.

| Username | Password | Opens |
|---|---|---|
| `client1` | `client1` | My bookings |
| `agent1` | `agent1` | Agent panel |
| `admin1` | `admin1` | Admin panel (agent pages, plus users and promo codes) |

"Create an account" opens the Keycloak page. A new account is always a client. To make an agent, give the role `AGENT` to the user in http://localhost:8180 (realm `margarita`, Users, Role mapping).

If `client1` has no booking in the list, Keycloak still has the old users: run `docker compose up -d --force-recreate keycloak`. This deletes the accounts created by hand.

| Command | What it does |
|---|---|
| `npm start` | Runs the app and reloads it when you save a file |
| `npm test` | Runs the tests |
| `npm run build` | Builds the final version in `dist/` |

## Where is my module?

Each member works only in their own folder in `src/app/features`.

| Module | Folder | Client pages | Back office pages |
|---|---|---|---|
| Cataloge (Othman) | `cataloge` | `/offers`, `/offers/:id`, `/transport` | `/admin/offers`, `/admin/destinations`, `/admin/transport` |
| Booking (Aziz) | `booking` | `/bookings`, `/bookings/:id`, `/bookings/new/:offerId` | `/admin/bookings`, `/admin/cancellation-policies` |
| Payment (Omaima) | `payment` | `/checkout/:bookingId`, `/invoices/:id` | `/admin/payments` |
| Reviews (Mohamed H.) | `reviews` | inside `/offers/:id` | `/admin/reviews` |
| Reclamation (Bilel) | `reclamation` | `/claims`, `/claims/:id` | `/admin/claims` |
| Loyalty (Mohamed Salah) | `loyalty` | `/points` | `/admin/promos` (admin) |
| User (everyone) | `user` | `/sign-in`, `/profile` | `/admin/users` (admin) |

In each folder:

```
booking/
  booking.models.ts    types, the same as the JSON of the API
  booking.service.ts   the calls to the API (sample data for now)
  booking.routes.ts    addresses of the pages
  pages/  admin/       the pages
```

Shared by everyone (tell the team before you change it):

```
src/app/core/       sign-in, protection by role, calls to the gateway (`api/`), sample data
src/app/layouts/    header, footer, back office menu
src/app/shared/ui/  popup, message, badge, stars, pagination, icons, pictures
src/styles/         colors, fonts, buttons, forms, tables, movement
public/scenes/      drawings of the cities
```

**Open http://localhost:4200/ui-kit to see every shared part.** Reuse them, so all modules look the same.

## The design

**Idea:** Margarita is a citrus drink, so the sun is a slice of citrus. It changes with the hour: grapefruit at sunrise, lemon at noon, blood orange at sunset, lime for the moon.

| Thing | Meaning | How to use it |
|---|---|---|
| Poster | a destination | `<app-poster>` |
| Ticket | a trip or a booking | `class="ticket"`, with a `.stub` |
| Fruit sticker | a price, or the last seats | `class="sticker"` or `sticker sticker-guava` |
| Airport board | live departures | `<app-flaps text="TUNIS" [length]="9" />` |
| Slice | the logo, the sun, the points | `<app-citrus fruit="lime" [filled]="3" />` |

Rules:

- Colors, sizes and speeds come from `src/styles/_tokens.scss`. Never write a color like `#0b62a0` in a page.
- Orange (`btn btn-sun`) and lime backgrounds always have dark text.
- Orange button: once per page, for the main action only.
- A button says what it does: "Save the offer", not "Submit".
- Ask before deleting, with `<app-confirm>`.
- `offer-admin` is the model for a back office page: table, search, form in a popup, confirmation.

### Pictures

The drawings are in `public/scenes`: three layers for each city (`far`, `mid`, `near`).

- In a list: `<app-scene [city]="city" />`. Light, it opens when you point at the card.
- At the top of a page: `<app-live-scene [city]="city" />`. Boats, camels and cable cars move. One per page.
- Both fill their parent: give it `position: relative` and a size.
- A new city gets the island automatically. To give it its own hour and sentence, add it in `shared/ui/places.ts`.
- To use a photo: `<app-scene [city]="city" [photo]="url" />`.

### Movement

- One or two moving things per page, no more. Use `--fast`, `--base`, `--slow`, `--ease` and `--spring`.
- Animate only `transform` and `opacity`: the rest is slow.
- For something that appears after a click: `animate.enter="my-class"` on the element.
- To move the cards of a list to their new place: `morph(app, () => ...)`, see `offer-list.ts`.
- Users can turn off animations in Windows (Settings, Accessibility, Visual effects). The site follows this setting: check your page with it.

## Connect my module to the real API

In your service, inject `HttpClient` and replace the body of each method. The address is written above it:

```ts
// before
/** GET /cataloge/offers/{id} */
get(id: number): Observable<Offer> {
  const offer = this.db.offers.find((o) => o.id === id);
  return offer ? respond(offer) : fail(404, `Offer ${id} not found`);
}

// after
get(id: number): Observable<Offer> {
  return this.http
    .get<Offer>(`${API_URL}/cataloge/offers/${id}`)
    .pipe(catchError((e) => throwError(() => toApiError(e))));
}
```

Everything for this is in `core/api/api.ts`: `API_URL`, `toParams()` for the filters, and `toApiError()` for the messages. The Keycloak token is added to every call and renewed before it ends, so there is nothing to do for it. **Example to copy:** `features/cataloge`.

For the team, before that:

- **Security:** hiding a page is not a protection. Each service must check the role and the owner. For example, a client must not open the invoice of someone else.

## Missing in the API contract

These pages need endpoints that are not in `Documentation/API-Contracts.md` yet:

| Module | Endpoint | Page |
|---|---|---|
| Booking | `GET /bookings/me` | My bookings |
| Payment | `GET /payments` (staff), `GET /payments/me` | Refunds, invoice link in My bookings |
| Payment | `promoCode` in the body of `POST /payments` | Checkout |
| Reviews | `GET /reviews` (staff) | Moderation |
| Reviews | name of the author in each review | Offer page |
| Reclamation | `GET /tickets` (own tickets, or all for staff) | Claims |
| Loyalty | `GET /promos` (admin) | Promo codes |
