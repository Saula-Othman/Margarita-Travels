# M6 – Loyalty & Promotions (Margarita Agency)

Responsable : Mohamed Salah Boughzela · Port 8087 · Base `loyalty_db` (MySQL, port hôte 3313) · Nom Eureka : `LOYALTY-PROMOTIONS`

## 1. Responsabilités (contexte borné)

Le service gère **deux choses uniquement** :

1. **La fidélité** : un solde de points par utilisateur, alimenté par les paiements réussis.
2. **Les promotions** : création et validation de codes promo (pourcentage de réduction, date d'expiration).

Il ne gère ni les utilisateurs, ni les réservations, ni les paiements. Il les référence par ID (`userId`, `paymentId`, `bookingId`), sans clé étrangère vers les autres services.

| Acteur | Ce qu'il fait avec ce service |
|---|---|
| CLIENT | Consulte son solde de points ; saisit un code promo (validation) |
| ADMIN | Crée des codes promo |
| Payment (service) | Publie `payment.done`, qui déclenche l'ajout de points |

## 2. Modèle de données (diagramme de classes)

```mermaid
classDiagram
    class LoyaltyAccount {
        +String userId  «PK = sub Keycloak»
        +long points
        +Instant updatedAt
        +Long version  «verrou optimiste»
        +addPoints(long earned)
    }
    class PromoCode {
        +String code  «PK, majuscules»
        +int discountPct  «1 à 100»
        +Instant expiresAt
        +boolean active
        +Instant createdAt
        +isExpired(Instant now) boolean
    }
    class ProcessedEvent {
        +String eventId  «PK»
        +Instant processedAt
    }

    class BookingPoints {
        +String bookingId  «PK»
        +String userId
        +long points
        +Integer refundPercent
        +pointsToRemove() long
    }

    class LoyaltyController
    class PromoController
    class LoyaltyService {
        +getAccount(String userId) LoyaltyAccountResponse
        +pointsFor(amount) long
        +handlePaymentDone(event) long
        +handleBookingCancelled(event) long
    }
    class PromoService {
        +create(request) PromoCodeResponse
        +validate(code) PromoValidateResponse
    }
    class PaymentDoneListener {
        +onPaymentDone(event)
    }
    class PointsEventPublisher {
        +publishPointsAdded(userId, points)
    }

    LoyaltyController --> LoyaltyService
    PromoController --> PromoService
    PaymentDoneListener --> LoyaltyService
    PaymentDoneListener --> PointsEventPublisher
    LoyaltyService --> LoyaltyAccount
    BookingCancelledListener --> LoyaltyService
    LoyaltyService --> ProcessedEvent
    LoyaltyService --> BookingPoints
    PromoService --> PromoCode
```

- `LoyaltyAccount` et `PromoCode` n'ont **aucune relation** entre eux : ce sont deux agrégats indépendants du même contexte.
- `ProcessedEvent` sert à l'**idempotence** : RabbitMQ peut livrer un message deux fois, l'`eventId` déjà traité est ignoré, donc les points ne sont jamais crédités deux fois.
- Les contrôleurs reçoivent et renvoient des **DTO** (records), jamais les entités JPA.

### Choix de la base : MySQL

- Le solde de points est une donnée **transactionnelle** : l'ajout de points et l'enregistrement de l'`eventId` se font dans la même transaction (tout ou rien). Une base relationnelle ACID est adaptée.
- Le modèle est simple et structuré (4 tables) : pas besoin de documents (MongoDB) ni de fonctions avancées (PostgreSQL).
- Même technologie que les autres services : un seul savoir-faire pour l'équipe, une image Docker `mysql:8` identique.
- **Une base par service** : `loyalty_db` est sur son propre serveur MySQL (conteneur `margarita-mysql-loyalty`), aucune base partagée.
- H2 en mémoire est utilisé uniquement pour les tests automatiques.

## 3. Contrat d'API

Les URI ci-dessous sont celles du service. Via la Gateway : `http://localhost:8080/loyalty-promotions<URI>`.
Format d'erreur commun : `{timestamp, status, error, message, path}`.

| Méthode | URI | Rôle | Corps | Réponses |
|---|---|---|---|---|
| GET | `/loyalty/me` | Solde de l'utilisateur connecté | – | **200** `{userId, points, updatedAt}` (**0 point** si aucun paiement encore) · **401** pas de token |
| GET | `/loyalty/{userId}` | Solde d'un utilisateur (propriétaire ou ADMIN) | – | **200** `{userId, points, updatedAt}` · **403** ni propriétaire ni ADMIN · **401** pas de token |
| GET | `/promos` | Liste des codes, les plus récents d'abord (ADMIN) | – | **200** `[{code, discountPct, expiresAt, active}]` · **401** · **403** pas ADMIN |
| POST | `/promos` | Créer un code promo (ADMIN) | `{code, discountPct, expiresAt}` | **201** code créé · **400** corps invalide · **409** code déjà existant · **401/403** non connecté ou pas ADMIN |
| POST | `/promos/validate` | Vérifier un code | `{code}` | **200** `{code, valid, active, discountPct, expiresAt}` · **400** corps invalide · **404** code inconnu · **410** code expiré **ou désactivé** |

Règles :
- Un code est stocké en **majuscules** (`summer26` → `SUMMER26`), donc la validation ne dépend pas de la casse.
- `discountPct` entre 1 et 100 ; `expiresAt` doit être dans le futur ; code de 3 à 32 caractères (lettres, chiffres, `-`, `_`).
- Points gagnés : **1 point par tranche de 10 TND**, arrondi à l'inférieur (`259,90 TND → 25 points`). Réglable avec `loyalty.points.amount-per-point`.
- Le compte est créé **automatiquement au premier paiement**. Avant cela, le solde est simplement **0** (réponse 200, pas d'erreur : la page « Points » du frontend n'a pas à gérer un cas d'erreur).

### Sécurité (Gateway + le service lui-même)

| Route | Accès |
|---|---|
| `POST /loyalty-promotions/promos` | ADMIN (Gateway **et** service) |
| `GET /loyalty-promotions/promos` | ADMIN (le service le vérifie ; **la Gateway n'a pas encore cette règle**, voir section 6) |
| `GET /loyalty-promotions/loyalty/me` | Utilisateur connecté (token JWT Keycloak valide) |
| `GET /loyalty-promotions/loyalty/{userId}` | Le propriétaire du compte (`userId` = `sub` du token) ou un ADMIN |
| `POST /loyalty-promotions/promos/validate` | Utilisateur connecté (le service lui-même laisse cette route ouverte, pour les appels entre services) |

Le service **revérifie le JWT** pour `/loyalty/**` (défense en profondeur : même un appel direct sur le port 8087 sans passer par la Gateway est refusé), car la réponse dépend de *qui* appelle.

## 4. Événements RabbitMQ

Exchange topic `margarita.events`, clé de routage = nom de l'événement, format commun `{eventId, type, occurredAt, data}`.

| Événement | Sens | Queue | `data` |
|---|---|---|---|
| `payment.done` | **Reçu** (publié par Payment) | `loyalty.payment-done` | `paymentId, bookingId, userId, amount` |
| `booking.cancelled` | **Reçu** (publié par Booking) | `loyalty.booking-cancelled` | `bookingId, userId, refundPercent` |
| `payment.refunded` | **Reçu** (publié par Payment) | `loyalty.booking-cancelled` | `bookingId, userId, refundPercent` |
| `points.added` | **Publié** | – (aucun consommateur pour l'instant) | `userId, points` |

## 5. Interactions avec les autres services

```mermaid
sequenceDiagram
    participant C as Client
    participant G as API Gateway
    participant L as Loyalty-Promotions
    participant P as Payment
    participant MQ as RabbitMQ
    participant DB as loyalty_db

    Note over P,L: Asynchrone : ajout des points
    P->>MQ: payment.done (userId, amount)
    MQ->>L: livraison (queue loyalty.payment-done)
    L->>DB: eventId déjà vu ?
    L->>DB: crédite les points + enregistre eventId (1 transaction)
    L->>MQ: points.added (userId, points)

    Note over C,L: Synchrone : consultation et validation
    C->>G: GET /loyalty-promotions/loyalty/42 (JWT)
    G->>L: GET /loyalty/42
    L-->>C: 200 {points}
```

| Avec | Sens | Mode | Pourquoi ce mode |
|---|---|---|---|
| Payment → Loyalty | `payment.done` | **Asynchrone** (RabbitMQ) | Le paiement ne doit pas attendre ni échouer à cause des points. Loyalty réagit quand il est prêt. |
| Loyalty → (futurs consommateurs) | `points.added` | **Asynchrone** | Annonce sans attendre de réponse (par exemple pour une notification). |
| Client → Loyalty (via Gateway) | consultation du solde, validation d'un code | **Synchrone** (REST) | Le client a besoin de la réponse immédiatement. |

Loyalty **n'appelle aucun autre service** : il n'a donc aucune dépendance synchrone qui puisse le faire échouer.

### Comportement en cas de panne

| Situation | Effet | Pourquoi c'est acceptable |
|---|---|---|
| **Loyalty est arrêté** pendant un paiement | Le message `payment.done` reste dans la queue durable `loyalty.payment-done`. Au redémarrage, les points sont crédités. | Le paiement n'est pas bloqué et aucun point n'est perdu. |
| **Payment est arrêté** | Aucun `payment.done`, donc aucun nouveau point. Le solde et les promos restent consultables. | Loyalty reste utilisable seul. |
| **RabbitMQ est arrêté** | Les points ne sont plus crédités et `points.added` n'est plus publié ; les endpoints REST fonctionnent. | Seule la partie asynchrone est touchée. |
| **Message reçu deux fois** | Ignoré grâce à `ProcessedEvent` (`eventId`). | Évite de créditer deux fois. |
| **Deux paiements simultanés du même client** | Le verrou optimiste (`@Version`) évite qu'une mise à jour écrase l'autre. | Le solde reste exact. |
| **MySQL (loyalty_db) est arrêté** | Les endpoints répondent en erreur ; le message RabbitMQ n'est pas acquitté, donc il reste disponible pour une nouvelle tentative. | Pas de perte de points. |

## 6. Points à décider avec l'équipe

1. **Type de `userId`** : le contrat utilise `Long`, mais Keycloak identifie les utilisateurs par un UUID (`sub` du token). **Dans Loyalty, `userId` est maintenant un `String`** (le `sub`), ce qui permet de vérifier le propriétaire d'un compte. Les anciens messages `payment.done` avec un `userId` numérique (`42`) restent acceptés (ils deviennent `"42"`). **À aligner avec l'équipe** : Payment doit envoyer le `sub` Keycloak comme `userId`, et `points.added` publie désormais `userId` en texte.
2. **Qui applique le code promo ?** Le contrat prévoit `POST /promos/validate` mais n'indique pas quel service l'appelle. Proposition : Booking (ou Payment) appelle Loyalty en synchrone (OpenFeign) avant de calculer le total. Dans ce cas, prévoir une réponse de secours si Loyalty est indisponible (par exemple : on continue sans réduction).
3. ~~Droits d'accès au solde~~ **Résolu** : `GET /loyalty/me` lit l'utilisateur dans le JWT, et `GET /loyalty/{userId}` est réservé au propriétaire ou à un ADMIN (403 sinon).
4. **Consommateur de `points.added`** : aucun pour l'instant.
5. **Règle de la Gateway** (fichier de l'équipe, non modifié) : ajouter `GET /loyalty-promotions/promos` réservé à ADMIN. Aujourd'hui le service protège déjà cette route, mais la règle doit aussi exister sur la Gateway.
6. ~~Code promo au paiement~~ **Résolu** : Payment appelle `POST /promos/validate` avec OpenFeign au premier versement, puis applique `discountPct`.
7. ~~Annulation et remboursement~~ **Résolu** : les points de chaque réservation sont mémorisés dans `booking_points`. Loyalty écoute `booking.cancelled` et retire les points au prorata de `refundPercent` (25 points remboursés à 50 % : 12 points retirés). Un remboursement fait par un agent dans Payment arrive avec `payment.refunded` : même file, même traitement, et les points ne sont retirés qu'une fois.

### Intégration avec les API des coéquipiers (vérifiée dans leur code)

| Service | Ce que Loyalty reçoit ou utilise | État |
|---|---|---|
| **Payment** | `payment.done` : `paymentId` (nombre), `bookingId` (UUID en texte), `userId` (= `sub` Keycloak), `amount` ; publié après le dernier versement ; les consommateurs dédupliquent par `eventId` | **Intégré** (format lu et testé) |
| **Booking** | `booking.cancelled` : `bookingId`, `userId`, `refundPercent` | **Intégré** (format lu et testé) |
| **Cataloge** | Aucun lien avec Loyalty (indiqué dans son README) | Rien à faire |
| **Frontend** | Page « Points » (`/loyalty/{userId}`, 0 point par défaut), page admin des codes (`GET`/`POST /promos`), vérification d'un code (`/promos/validate`) | **Couvert** par l'API ci-dessus |

## 7. Speech (environ 1 minute)

> Je suis responsable du microservice **Loyalty et Promotions**. Il a deux responsabilités : le **solde de points** de chaque client et les **codes promo**.
>
> Il gère quatre entités : le compte de fidélité, le code promo, les points de chaque réservation, et une table des événements déjà traités. La base est **MySQL**, une base dédiée par service, car le solde est une donnée transactionnelle.
>
> L'API a quatre endpoints : consulter son solde, lister et créer les codes promo, réservés à l'admin, et valider un code. Les codes de réponse sont 200, 201, 403, 409 et 410 pour un code expiré ou désactivé.
>
> Côté interactions : quand un paiement réussit, **Payment publie `payment.done` sur RabbitMQ**. Mon service l'écoute et ajoute les points, à raison d'un point par 10 dinars, puis publie `points.added`. J'ai choisi l'**asynchrone** pour que le paiement ne dépende jamais de la fidélité. Si mon service est arrêté, les messages attendent dans la queue, donc aucun point n'est perdu. Un identifiant d'événement évite de créditer deux fois.

## 8. Questions probables (critère I4) et réponses courtes

- **Qu'est-ce qu'un contexte borné ?** Une frontière métier où chaque terme a un sens précis. Ici : points et promotions. Les paiements et les réservations sont ailleurs.
- **Pourquoi une base par service ?** Pour que chaque service évolue et tombe en panne indépendamment, et que personne ne dépende du schéma d'un autre. Les services se réfèrent par ID, pas par clé étrangère.
- **Pourquoi asynchrone pour `payment.done` ?** L'appelant n'a pas besoin de la réponse et ne doit pas échouer si Loyalty est indisponible. Le synchrone est réservé aux cas où la réponse est nécessaire tout de suite.
- **Quel est le rôle de la Gateway ?** Point d'entrée unique : elle route vers les services (via Eureka) et vérifie le JWT et les rôles.
- **Quel est le rôle d'Eureka ?** Un annuaire : chaque service s'y inscrit, la Gateway y trouve son adresse.
- **Que se passe-t-il si Loyalty est en panne ?** Voir le tableau de la section 5 : les messages restent dans la queue durable.
- **Comment évitez-vous de créditer deux fois ?** Par l'`eventId` enregistré dans `processed_event`, dans la même transaction que le crédit de points.
- **Pourquoi des DTO ?** Pour ne pas exposer les entités JPA et pouvoir faire évoluer la base sans casser l'API, et pour valider les entrées.
