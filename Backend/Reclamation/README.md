# M5 — Gestion des réclamations

Module de Mohamed Bilel Nagati · Margarita Travels

## Contrats retenus

Le module utilise MySQL, JPA et la base `reclamation_db` sur le port `3312`, comme la configuration de l’équipe et les slides 5 et 7. Le diagramme Word représente le service Support sur MongoDB avec des identifiants chaîne. Pour M5, les identifiants de réclamation, de réservation et de réponse sont des `Long`. L’identité du client et de l’agent provient du claim Keycloak `sub` et reste une chaîne.

Les deux API servent les mêmes données. `/tickets` expose le vocabulaire de la slide 14 et renvoie notamment `userId` et `sender` sous forme d’identités JWT. `/api/reclamations` expose le CRUD et le suivi détaillé du cahier des charges. La slide et le contrat d’équipe indiquent l’ouverture et la fermeture mais ne définissent pas les valeurs JSON de statut. L’adaptateur accepte `OPEN`, `IN_PROGRESS`, `CLOSED` et `REJECTED`. Une clôture directe via `CLOSED` prend en charge puis résout atomiquement un ticket en attente.

## Démarrage local sous Windows

Avec Java 17, Maven, Node.js 24 et Docker Compose, démarrer MySQL, Keycloak et RabbitMQ depuis la racine du dépôt.

```powershell
docker compose up -d --no-recreate mysql-reclamation keycloak rabbitmq
```

Si Docker est installé dans Ubuntu sous WSL plutôt que dans Windows, exécuter cette commande depuis PowerShell.

```powershell
wsl.exe -d Ubuntu --cd /mnt/c/Users/bilel/IdeaProjects/Margarita-Travels -- docker compose up -d --no-recreate mysql-reclamation keycloak rabbitmq
```

Si Ubuntu s’arrête lorsque les commandes Docker se terminent, le maintenir actif dans un terminal pendant les essais. Vérifier aussi que le port Windows `8080` est libre avant de démarrer la Gateway.

Dans quatre terminaux, démarrer Eureka, Config Server, Reclamation puis API Gateway. Attendre le démarrage de chaque service avant de lancer le suivant. Exécuter depuis la racine du dépôt. Dans le terminal de Reclamation, définir `$env:RECLAMATION_EVENTS_ENABLED='true'` pour activer la publication RabbitMQ.

```powershell
mvn -f Backend/Eureka_Server/pom.xml spring-boot:run
mvn -f Backend/config-server/pom.xml spring-boot:run
mvn -f Backend/Reclamation/pom.xml spring-boot:run
mvn -f Backend/api-gateway/pom.xml spring-boot:run
```

Dans un autre terminal, installer les dépendances selon le verrou de la démo et démarrer Angular.

```powershell
Set-Location Frontend/reclamation-demo
npm.cmd ci
npm.cmd start
```

| Service | Adresse locale |
| --- | --- |
| Frontend Angular | [localhost:4200](http://localhost:4200) |
| Swagger UI | [localhost:8086/swagger-ui/index.html](http://localhost:8086/swagger-ui/index.html) |
| OpenAPI JSON | [localhost:8086/v3/api-docs](http://localhost:8086/v3/api-docs) |
| API M5 via Gateway | [localhost:8080/reclamation/api/reclamations](http://localhost:8080/reclamation/api/reclamations) |
| API d’équipe via Gateway | [localhost:8080/reclamation/tickets](http://localhost:8080/reclamation/tickets) |

Le proxy de développement Angular transmet les requêtes `/reclamation/**` à la Gateway sur `8080`. Pour héberger le build statique, configurer la même route sur l’hôte du frontend. Le navigateur utilise le client public Keycloak `margarita-app` et le flux Authorization Code avec PKCE. Le module utilise `RECLAMATION_DDL_AUTO=update` par défaut.

## API M5 et exemples JSON

Envoyer un JWT du realm `margarita` dans `Authorization: Bearer <token>`. Un client peut voir ses réclamations, et modifier ou supprimer celles en attente. Les agents et administrateurs peuvent consulter l’ensemble, répondre et traiter les dossiers.

Une réclamation est créée en `EN_ATTENTE`, avec une priorité `MOYENNE`. Elle peut passer en `EN_COURS` ou être rejetée. Une réclamation en cours peut être résolue ou rejetée. Les réclamations résolues et rejetées n’acceptent plus de réponses. La résolution enregistre sa date. Les urgences correspondent aux réclamations ouvertes de priorité haute.

| Méthode | Chemin interne | Corps JSON ou paramètres d’exemple | Succès |
| --- | --- | --- | --- |
| POST | `/api/reclamations` | `{"sujet":"Montant prélevé","description":"Le montant diffère de la confirmation.","categorie":"PAIEMENT","bookingId":null}` | 201 |
| GET | `/api/reclamations` | `?page=0&size=20&direction=DESC` | 200 |
| GET | `/api/reclamations/12` | — | 200 |
| PUT | `/api/reclamations/12` | `{"sujet":"Montant prélevé","description":"Le débit a eu lieu lundi.","categorie":"PAIEMENT","bookingId":null}` | 200 |
| DELETE | `/api/reclamations/12` | — | 204 |
| GET | `/api/reclamations/me` | `?page=0&size=10` | 200 |
| GET | `/api/reclamations/filtre` | `?statut=EN_ATTENTE&priorite=HAUTE&categorie=PAIEMENT&sujet=montant&bookingId=27` | 200 |
| GET | `/api/reclamations/urgentes` | `?size=10` | 200 |
| PATCH | `/api/reclamations/12/statut` | `{"statut":"EN_COURS"}` puis `{"statut":"RESOLUE"}` | 200 |
| PATCH | `/api/reclamations/12/priorite` | `{"priorite":"HAUTE"}` | 200 |
| GET | `/api/reclamations/statistiques` | — | 200 |
| POST | `/api/reclamations/12/reponses` | `{"message":"Nous vérifions le paiement."}` | 201 |
| GET | `/api/reclamations/12/reponses` | — | 200 |

| Méthode | Chemin interne | Corps JSON d’exemple | Succès |
| --- | --- | --- | --- |
| POST | `/tickets` | `{"subject":"Vérification du paiement"}` | 201 |
| GET | `/tickets/12` | — | 200 |
| POST | `/tickets/12/messages` | `{"content":"Votre dossier est en cours de traitement."}` | 201 |
| PATCH | `/tickets/12/status` | `{"status":"CLOSED"}` | 200 |

## Intégrations à valider avec l’équipe

- Feign appelle `GET /bookings/{id}` en transmettant le JWT. La réponse attendue contient `id` et `userId` numériques. Pour comparer ce propriétaire à celui du JWT, Booking et Keycloak doivent fournir une correspondance signée avec le claim `user_id`. Les sources locales consultées ne contiennent ni le contrôleur Booking correspondant ni le mapper Keycloak. Une demande liée à une réservation sans contrat vérifiable est refusée. Une demande sans réservation reste possible.
- Avec `RECLAMATION_EVENTS_ENABLED=true`, Reclamation déclare l’échange topic durable `margarita.events` et publie `ticket.opened` et `ticket.closed` après validation de la transaction. Le module ne consomme aucun événement. L’adaptateur journalise les échecs, sans réémission durable.
- L’équipe doit valider les représentations du statut de `/tickets` et le format de `userId` si un consommateur attend un identifiant numérique au lieu du sujet JWT.

## Tests

```powershell
mvn -U -f Backend/Reclamation/pom.xml clean compile
mvn -f Backend/Reclamation/pom.xml test
mvn -f Backend/Reclamation/pom.xml verify
Set-Location Frontend/reclamation-demo
npm.cmd ci
npm.cmd run typecheck
npm.cmd test
npm.cmd run build
```

La suite couvre les transitions, le mapping des rôles Keycloak, la vérification Booking avec Mockito, les repositories H2, les validations HTTP, les permissions et la compatibilité des deux API.

### Validation locale du 7 décembre 2026

- Java 17, Spring Boot 4.1.3 et Spring Cloud 2025.1.4 ont compilé avec les versions du projet. Maven `verify` a exécuté 23 tests sans échec, dont les réponses HTTP `405` et `415`, les jetons signés invalides ou expirés et la publication RabbitMQ après validation de la transaction.
- Angular a réussi le typage, les cinq tests Vitest et la compilation. Les tests couvrent le routage HTTP vers la Gateway, le filtrage, le changement de statut, le traitement des erreurs et la soumission du formulaire de réponse sans rechargement.
- Swagger UI et OpenAPI ont répondu en HTTP 200. OpenAPI contient les 17 opérations et le schéma Bearer JWT. Config Server a fourni les sources de configuration et Eureka a enregistré Reclamation en état `UP`.
- Sur MySQL, Keycloak et la Gateway sur `8080`, les 34 requêtes de la matrice ont renvoyé les codes attendus. Cinq requêtes d’un second client de test ont renvoyé `403`. RabbitMQ a reçu les événements d’ouverture et de clôture dans une file d’audit. Le parcours navigateur de la création à la résolution et à la relecture de la réponse a réussi sur le dossier d’audit `1`.
- Oracle XML DB utilise aussi `8080` sur le poste de validation. Le port HTTP XDB a été déplacé uniquement pendant les tests de la Gateway. Avant une autre démonstration, prévoir une fenêtre pendant laquelle `8080` est disponible.
