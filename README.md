# Margarita Agency

Travel booking platform built with a microservices architecture.
Module AWD, ESPRIT, academic year 2026/2027. Team: Margarita (class 4SSA9).

## Team

| Member | Microservice |
|---|---|
| Othman Saula | M1 Catalog (`Cataloge`) |
| Aziz Ben Rebai | M2 Booking |
| Omaima Akari | M3 Payment |
| Mohamed Hadrich | M4 Reviews |
| Bilel Nagati | M5 Reclamation |
| Mohamed Salah Boughzela | M6 Loyalty & Promotions |

The `User` service is developed by the whole team.

## Subject

Margarita Agency gathers flight, hotel and tour offers in one platform. Clients search an offer, book and pay online, then leave reviews, open claims and earn loyalty points. Agents manage offers and claims. Admins manage users and promo codes.

## Architecture

- **Client:** Angular, calls only the API Gateway.
- **API Gateway** (8080): dynamic routing through Eureka, JWT security.
- **Eureka Server** (8761): service discovery.
- **Config Server** (8888): centralized configuration (`Backend/config-server/src/main/resources/config-repo`).
- **Microservices** (Spring Boot 4.1.3, Java 17): one project and one MySQL database per service. Services reference each other by ID only.
- **Keycloak** (8180): authentication, realm `margarita`, roles CLIENT / AGENT / ADMIN. The gateway validates the JWT tokens.
- **Communication:** REST (OpenFeign) for synchronous calls, RabbitMQ for events.
- **Docker:** `docker-compose.yml` runs one MySQL server per microservice (ports 3307 to 3313), RabbitMQ, phpMyAdmin and Keycloak.

| Service | Port | Database |
|---|---|---|
| api-gateway | 8080 | none |
| User | 8081 | user_db (MySQL port 3307) |
| Cataloge | 8082 | cataloge_db (MySQL port 3308) |
| Booking | 8083 | booking_db (MySQL port 3309) |
| Payment | 8084 | payment_db (MySQL port 3310) |
| Reviews | 8085 | reviews_db (MySQL port 3311) |
| Reclamation | 8086 | reclamation_db (MySQL port 3312) |
| Loyalty-Promotions | 8087 | loyalty_db (MySQL port 3313) |
| eureka-server | 8761 | none |
| config-server | 8888 | none |

## Repository structure

```
Backend/          one Spring Boot project per service (+ eureka, config, gateway)
Frontend/         Angular application
Documentation/
  Presentation/   slides
  Diagrams/       class and architecture diagrams
docker-compose.yml
keycloak/         realm import file (roles and test users)
```

## Run

### Prerequisites

- Docker Desktop (running), JDK 17, IntelliJ IDEA (or Maven).
- Stop WAMP/XAMPP MySQL if it blocks a port (the project does not use port 3306).

### Step 1: start the infrastructure

From the repo root:

```
docker compose up -d
docker compose ps
```

All containers must be `running` (7 MySQL, RabbitMQ, phpMyAdmin, Keycloak).

### Step 2: start the Spring Boot apps, in this order

1. `Eureka_Server` (wait until http://localhost:8761 opens)
2. `config-server` (the other apps read their settings from it and will not start without it)
3. The 7 services: User, Cataloge, Booking, Payment, Reviews, Reclamation, Loyalty-Promotions
4. `api-gateway` (last)

In IntelliJ: open the main class of each project and click Run. Or from a terminal: `cd Backend/<project>` then `mvn spring-boot:run`.

`mvnw` is not committed, so install Maven or use IntelliJ.

### Frontend (Angular)

It works with sample data for now and only needs Keycloak for the sign-in (`docker compose up -d keycloak`): `cd Frontend`, `npm install`, `npm start`, then open http://localhost:4200. Details in `Frontend/README.md`.

### Step 3: check that everything works

| What | URL | Login |
|---|---|---|
| Eureka (registered services) | http://localhost:8761 | none |
| phpMyAdmin (7 databases) | http://localhost:8090 | automatic |
| RabbitMQ | http://localhost:15672 | guest / guest |
| Keycloak admin | http://localhost:8180 | admin / admin |
| API Gateway | http://localhost:8080 | JWT token |

Eureka must show 9 apps `UP`.

### Get a test token (Keycloak)

```
POST http://localhost:8180/realms/margarita/protocol/openid-connect/token
Body (x-www-form-urlencoded):
  grant_type=password
  client_id=margarita-app
  username=client1      (or agent1 / admin1, the password is the same as the username)
  password=client1
```

Send the `access_token` in the header `Authorization: Bearer <token>` on every call to the gateway.

### Stop and restart

- Stop the apps from IntelliJ, then `docker compose stop`. Data is kept.
- `docker compose down -v` deletes the databases (full reset).

### Common problems

- **Port already in use:** another program uses the port. Check with `netstat -ano | findstr :<port>`.
- **Container name already in use:** `docker rm -f <name>` then `docker compose up -d`.
- **Changes in `keycloak/margarita-realm.json` are ignored:** the file is only read when the realm is created. Run `docker compose up -d --force-recreate keycloak`. Accounts registered by hand are deleted, the test users come back.
- **A service does not start:** check that `config-server` is running and that Docker is up.

## Git workflow

- Branches: `main` (stable), `develop` (integration), `feature/<service>-<task>`.
- Never push directly to `main` or `develop`. Open a Pull Request, reviewed by a teammate.
- Each member edits only their own service folder.
