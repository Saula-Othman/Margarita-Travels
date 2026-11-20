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
- **Config Server** (8888): centralized configuration (`config-server/src/main/resources/config-repo`).
- **Microservices** (Spring Boot 4.1.3, Java 17): one project and one MySQL database per service. Services reference each other by ID only.
- **Communication:** REST (OpenFeign) for synchronous calls, RabbitMQ for events.
- **Docker:** MySQL and RabbitMQ through `docker-compose.yml`.

| Service | Port | Database |
|---|---|---|
| api-gateway | 8080 | none |
| User | 8081 | user_db |
| Cataloge | 8082 | cataloge_db |
| Booking | 8083 | booking_db |
| Payment | 8084 | payment_db |
| Reviews | 8085 | reviews_db |
| Reclamation | 8086 | reclamation_db |
| Loyalty-Promotions | 8087 | loyalty_db |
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
```

## Run

1. Start MySQL and RabbitMQ: `docker compose up -d`
2. Start, in this order: `Eureka_Server`, `config-server` (the services and the gateway read their settings from it and will not start without it), then the 7 services, then `api-gateway`.
3. Open http://localhost:8761 to see the registered services.
4. Open http://localhost:8090 (phpMyAdmin, login is automatic) to browse the databases.

`mvnw` is not committed. Run the projects from IntelliJ, or install Maven and use `mvn spring-boot:run`.

## Git workflow

- Branches: `main` (stable), `develop` (integration), `feature/<service>-<task>`.
- Never push directly to `main` or `develop`. Open a Pull Request, reviewed by a teammate.
- Each member edits only their own service folder.
