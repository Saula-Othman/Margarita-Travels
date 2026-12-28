# Margarita Agency

Travel booking platform built with microservices: flights, hotels and tours from Tunisia.

Module AWD, ESPRIT, academic year 2026/2027. Team **Margarita**, class 4SSA9.

**Contents:** [Subject](#1-subject) · [Team](#2-team-and-modules) · [Architecture](#3-architecture) · [Communication](#4-communication-between-services) · [Security](#5-security) · [Repository](#6-repository) · [Run](#7-run) · [Frontend](#8-frontend) · [Problems](#9-common-problems) · [Git](#10-git-workflow) · [State](#11-state-of-the-project)

## 1. Subject

To plan a trip, a client often compares several sites, pays on another one and has nobody to talk to when something goes wrong. Margarita Agency puts everything in one place.

| Actor | Can do |
|---|---|
| **Visitor** | Search offers and transport, read reviews |
| **Client** | Book, pay, cancel, review a finished trip, make a claim, earn points |
| **Agent** | Manage offers, destinations and transport, refund, answer claims |
| **Admin** | Everything an agent does, plus users and promo codes |

## 2. Team and modules

| Module | Member | Responsibility |
|---|---|---|
| M1 [Cataloge](Backend/Cataloge/README.md) | Othman Saula | Destinations, offers, transport, seats |
| M2 Booking | Aziz Ben Rebai | Bookings and travelers |
| M3 Payment | Omaima Akari | Payments, refunds, invoices |
| M4 Reviews | Mohamed Hadrich | Ratings and comments |
| M5 Reclamation | Bilel Nagati | Claims and messages |
| M6 Loyalty & Promotions | Mohamed Salah Boughzela | Points and promo codes |
| User | The whole team | User profile (accounts are in Keycloak) |

## 3. Architecture

```mermaid
flowchart TB
    Browser["Angular frontend<br/>4200"]
    Keycloak["Keycloak<br/>8180"]
    Gateway["API Gateway<br/>8080"]

    Browser -->|"sign-in"| Keycloak
    Browser -->|"REST + token"| Gateway
    Gateway -.->|"checks the token"| Keycloak

    subgraph Services["Microservices (Spring Boot)"]
        direction LR
        User["User<br/>8081"]
        Cataloge["Cataloge<br/>8082"]
        Booking["Booking<br/>8083"]
        Payment["Payment<br/>8084"]
        Reviews["Reviews<br/>8085"]
        Reclamation["Reclamation<br/>8086"]
        Loyalty["Loyalty<br/>8087"]
    end

    Gateway --> Services

    subgraph Infra["Infrastructure"]
        direction LR
        Eureka["Eureka<br/>8761"]
        Config["Config Server<br/>8888"]
        Rabbit[("RabbitMQ<br/>5672")]
    end

    Services -->|"register, find each other"| Eureka
    Services -->|"read settings"| Config
    Services <-->|"events"| Rabbit

    subgraph Databases["Docker: one MySQL server for each service"]
        direction LR
        D1[("user_db<br/>3307")]
        D2[("cataloge_db<br/>3308")]
        D3[("booking_db<br/>3309")]
        D4[("payment_db<br/>3310")]
        D5[("reviews_db<br/>3311")]
        D6[("reclamation_db<br/>3312")]
        D7[("loyalty_db<br/>3313")]
    end

    User --> D1
    Cataloge --> D2
    Booking --> D3
    Payment --> D4
    Reviews --> D5
    Reclamation --> D6
    Loyalty --> D7
```

| Part | Role |
|---|---|
| **Angular** | The site and the back office. It calls only the gateway, and Keycloak for the sign-in |
| **API Gateway** | The only entrance. It checks the token and sends each request to the right service |
| **Eureka** | The list of the services that are running. They find each other by name, not by address |
| **Config Server** | The settings of all the services in one place: `config-repo/application.yml` is shared, and each service has its own `.yml` |
| **Keycloak** | Accounts, passwords and roles |
| **RabbitMQ** | Carries the events between services |
| **MySQL** | One separate server for each service. No service reads the database of another one |
| **LibreTranslate** | Translates the reviews |
| **Docker** | Runs MySQL, RabbitMQ, Keycloak, LibreTranslate and phpMyAdmin |

**Tools:** Java 17, Spring Boot 4.1.3, Spring Cloud 2025.1.4, Maven, Angular 21, MySQL 8, RabbitMQ 3, Keycloak 26, Docker Compose.

## 4. Communication between services

A service never uses a foreign key to another service. It keeps only the ID (`userId`, `offerId`, `bookingId`).

| From | To | Type | Why |
|---|---|---|---|
| Booking | Cataloge | OpenFeign | Check and reserve the seats |
| Payment | Booking | OpenFeign | Get the amount |
| Payment | Loyalty | OpenFeign | Check a promo code |
| Reclamation | Booking | OpenFeign | Check that the booking exists |
| Cataloge | Reviews | OpenFeign | Get the rating of an offer |
| Booking | Reviews, Cataloge | RabbitMQ, `booking.completed` | The client can now write a review, the trip is counted |
| Booking | Payment, Loyalty | RabbitMQ, `booking.cancelled` | Give the money back, take back the points |
| Payment | Booking, Loyalty | RabbitMQ, `payment.done` | Confirm the booking, add the points |
| Payment | Booking | RabbitMQ, `payment.failed` | Cancel the booking, give back the seats |
| Payment | Booking, Loyalty | RabbitMQ, `payment.refunded` | Update the booking, take back the points |
| Reviews | Cataloge | RabbitMQ, `review.created` | Update the rating of the offer |
| Cataloge | Reviews | RabbitMQ, `offer.updated` | Hide the reviews of a deleted offer |

- **OpenFeign (synchronous):** the caller needs the answer now, and waits for it.
- **RabbitMQ (asynchronous):** the others react later, and the sender does not wait.

All the addresses, answers and events are in [Documentation/API-Contracts.md](Documentation/API-Contracts.md).

## 5. Security

1. The user signs in on the site. Keycloak checks the password and gives a token with the role.
2. The frontend opens the right panel: client, agent or admin.
3. The gateway checks the token and the role of each request.

| Through the gateway | Who |
|---|---|
| `GET` on `/cataloge/offers`, `/destinations`, `/transportations`, and `GET /reviews/offers/**` | Everyone |
| `POST`, `PUT`, `DELETE /cataloge/**` | AGENT, ADMIN |
| `PATCH /cataloge/**` (seats) | Nobody: only Booking, from service to service |
| `/user/users/me` | Any signed-in user |
| `GET /user/users/{userId}` | AGENT, ADMIN |
| `GET /user/users`, `POST /loyalty-promotions/promos` | ADMIN |
| Everything else | Any signed-in user |

**Test accounts** (only for development)

| Username | Password | Role |
|---|---|---|
| `client1` | `client1` | CLIENT |
| `agent1` | `agent1` | AGENT |
| `admin1` | `admin1` | ADMIN |

A new account is always a client. To make an agent: http://localhost:8180, realm `margarita`, Users, choose the user, Role mapping, then add `AGENT`.

## 6. Repository

```
Backend/
  Eureka_Server/  config-server/  api-gateway/
  User/  Cataloge/  Booking/  Payment/  Reviews/  Reclamation/  Loyalty-Promotions/
Frontend/                 Angular app: client site and back office
Documentation/
  API-Contracts.md        addresses, answers and events of every service
  Document-technique.docx technical document (French)
  Diagrams/               architecture and class diagrams
  Presentation/           slides
keycloak/                 realm file: roles, test accounts
docker-compose.yml        MySQL, RabbitMQ, Keycloak, LibreTranslate, phpMyAdmin
```

## 7. Run

**You need:** Docker Desktop, JDK 17, IntelliJ IDEA (or Maven), and Node.js 20.19, 22.12, or 24 and newer for the frontend.

### Step 1: Docker

From the root of the repo:

```
docker compose up -d
docker compose ps
```

11 containers must be running: 7 MySQL, RabbitMQ, Keycloak, LibreTranslate and phpMyAdmin.

### Step 2: backend, in this order

1. `Eureka_Server`: wait until http://localhost:8761 opens
2. `config-server`: the others do not start without it
3. The services you need, for example `User` and `Cataloge`
4. `api-gateway`

In IntelliJ, run the main class of each project. Or in a terminal: `cd Backend/Cataloge`, then `mvn spring-boot:run`. There is no `mvnw` in the repo.

### Step 3: frontend

```
cd Frontend
npm install
npm start
```

Open http://localhost:4200.

### Step 4: check

| What | Address | Login |
|---|---|---|
| Site | http://localhost:4200 | test accounts above |
| API Gateway | http://localhost:8080/cataloge/offers | none for this address |
| Eureka | http://localhost:8761 | none |
| Swagger of Cataloge | http://localhost:8082/swagger-ui.html | none |
| Swagger of User | http://localhost:8081/swagger-ui.html | token |
| phpMyAdmin | http://localhost:8090 | automatic |
| RabbitMQ | http://localhost:15672 | guest / guest |
| Keycloak | http://localhost:8180 | admin / admin |

With everything started, Eureka shows 9 applications `UP`.

### Call the API with Postman

1. Get a token:

   ```
   POST http://localhost:8180/realms/margarita/protocol/openid-connect/token
   Body, x-www-form-urlencoded:
     grant_type = password
     client_id  = margarita-app
     username   = agent1
     password   = agent1
   ```

2. Copy `access_token` and send it with each request: `Authorization: Bearer <token>`. It is valid for 5 minutes.
3. Try `GET http://localhost:8080/user/users/me`.

### Tests

| Where | Command |
|---|---|
| A service | `mvn test` in its folder. Docker is not needed |
| Frontend | `npm test` in `Frontend` |

### Stop

- `docker compose stop` stops the containers and keeps the data.
- `docker compose down -v` deletes the databases too.

| Service | Port | Database | MySQL port |
|---|---|---|---|
| api-gateway | 8080 | none | |
| User | 8081 | `user_db` | 3307 |
| Cataloge | 8082 | `cataloge_db` | 3308 |
| Booking | 8083 | `booking_db` | 3309 |
| Payment | 8084 | `payment_db` | 3310 |
| Reviews | 8085 | `reviews_db` | 3311 |
| Reclamation | 8086 | `reclamation_db` | 3312 |
| Loyalty-Promotions | 8087 | `loyalty_db` | 3313 |
| Eureka_Server | 8761 | none | |
| config-server | 8888 | none | |

MySQL login: `root` / `root`.

## 8. Frontend

One Angular app for the whole team, with two parts:

| Part | Pages | Who |
|---|---|---|
| **Client site** | Home, offers, transport, booking, payment, invoice, reviews, points, claims, profile | Visitors and clients |
| **Back office** (`/admin`) | Dashboard, offers, destinations, transport, payments, reviews, claims | Agents and admins |
| | Promo codes, users | Admins |

- Each module has its own folder in `Frontend/src/app/features`.
- http://localhost:4200/ui-kit shows the shared parts: buttons, forms, popups, icons, colors.
- **Real today:** the sign-in (Keycloak) and the Cataloge pages. The other pages use sample data, and a refresh resets it.
- If the backend is off, the Cataloge pages show sample data too, with a message.

The guide for the team is in [Frontend/README.md](Frontend/README.md): where to work, design rules, and how to connect a page to its API.

## 9. Common problems

| Problem | Solution |
|---|---|
| A service does not start: "Unable to load config data" | Start `config-server` first |
| "Communications link failure" | MySQL is off: `docker compose up -d` |
| Port already in use | `netstat -ano \| findstr :8082` shows the program that uses it |
| "Container name already in use" | `docker rm -f <name>`, then `docker compose up -d` |
| "The sign-in server does not answer" | Keycloak is off or still starting: `docker compose up -d keycloak`, then wait 30 seconds |
| A change in `keycloak/margarita-realm.json` does nothing | The file is read only once. Run `docker compose up -d --force-recreate keycloak`. It deletes the accounts created by hand |
| XAMPP or WAMP | They are not needed. The project does not use port 3306 |

## 10. Git workflow

- `main` is the stable version. Nobody pushes directly to it.
- One branch for each task: `feature/<service>-<task>`, for example `feature/booking-cancel`.
- When it works, open a Pull Request on GitHub. A teammate reads it, then it is merged into `main`.
- Each member changes only the folders of their module: `Backend/<service>` and `Frontend/src/app/features/<module>`.
- Tell the team before you change something shared: `docker-compose.yml`, `config-repo`, the gateway, `keycloak`, or the shared parts of the frontend.
- Commit message: `feat(cataloge): add transport search`. Also `fix`, `docs` and `test`.

```
git switch main
git pull
git switch -c feature/booking-cancel
git add Backend/Booking
git commit -m "feat(booking): cancel a booking"
git push -u origin feature/booking-cancel
```

## 11. State of the project

On 28 December 2026:

| Part | State |
|---|---|
| Eureka, Config Server, Gateway, Keycloak | Done |
| User, Cataloge, Booking, Payment, Reviews, Reclamation, Loyalty & Promotions | Done, in `main`, and their tests pass |
| Docker | MySQL and the tools start with `docker compose`. Each service has its own `Dockerfile` |
| Frontend | All the pages, with a real sign-in. The Cataloge pages use the real service, the others use sample data |

**Next:** connect the other pages to their services, add the services to `docker-compose.yml`, and test one complete trip: offer, booking, payment, points, review.
