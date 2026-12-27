# Payment et facturation

Toutes les routes ci-dessous passent par la passerelle à l'adresse http://localhost:8080/payment. Envoyer Authorization avec Bearer et le jeton d'accès Keycloak de margarita-app. Le compte client doit avoir un identifiant Keycloak correspondant au champ userId de Booking (claim sub du jeton, chaîne sans conversion numérique). Les opérations de gestion vérifient realm_access.roles (AGENT ou ADMIN).

## Parcours pour le frontend commun

1. Booking doit fournir id, userId, totalPrice en TND, status et departureDate au format AAAA-MM-JJ via GET /bookings/{id}. Sans date, seul le paiement intégral est disponible.
2. Envoyer POST /payments avec un exemple de corps de simulation.

```json
{"bookingId":"e6ec599a-693a-423c-b52d-5d29f5d645b5","method":"CARD","cardNumber":"4242424242424242","installments":3,"installmentNumber":1,"currency":"EUR"}
```

3. Lire GET /payments/plans/{bookingId} puis envoyer le numéro suivant avec le même choix de devise et de durée. Les échéances sont espacées de 30 jours et doivent précéder le départ. Un paiement anticipé est permis. Le dernier versement absorbe le reliquat d'arrondi en TND. La référence payment.done correspond au dernier versement et son montant à la réservation entière.
4. Lire GET /payments/me?page=0&size=20, GET /payments/{id}, GET /invoices/{id} et GET /invoices/{id}/pdf. Le QR encode GET /invoices/{id}/verify/{number}. Le client du scanner doit joindre son jeton. Comparer la réponse au document. PAYMENT_PUBLIC_URL définit la racine publique avec /payment, sans barre finale. Le QR vérifie le registre, sans signature du fichier.
5. Pour une annulation client, appeler Booking. GET /payments/plans/{bookingId}/refund renvoie le résultat après traitement (409 si aucune décision). Pour un remboursement manuel intégral, un agent ou admin utilise POST /payments/plans/{bookingId}/cancel ou POST /payments/{id}/refund. Les deux routes remboursent tous les versements réussis de la réservation dans le portefeuille, y compris pour Stripe test.
6. GET /payments/wallet donne le solde. Utiliser WALLET pour régler les échéances si le solde suffit. GET /payments/notifications liste les 100 derniers messages.

## Code promo

Ajouter promoCode (facultatif) au corps du premier POST /payments. Payment appelle POST /promos/validate de Loyalty avec OpenFeign, puis applique discountPct au prix de Booking. 1 000 TND avec SEA10 (10 %) donne 900 TND.

- La réduction est enregistrée dans le plan. Les versements suivants l'utilisent sans renvoyer le code.
- payment.done contient le prix réduit : les points suivent la somme réellement payée.
- Code inconnu ou expiré : 400. Loyalty arrêté : 503, le client peut réessayer ou payer sans code. Rien n'est débité.
- Pour un test isolé, payment.loyalty-url cible un serveur HTTP de test.

## Remboursement et RabbitMQ

Booking choisit le pourcentage entier de 0 à 100. Payment consomme depuis la file durable payment.booking.cancelled liée à margarita.events avec la clé booking.cancelled.

~~~json
{"eventId":"2c801408-c074-4748-b98a-ab762064c968","type":"booking.cancelled","occurredAt":"2026-12-20T12:00:00Z","data":{"bookingId":"e6ec599a-693a-423c-b52d-5d29f5d645b5","userId":"34b351aa-7142-4f04-9788-184a2fe4cc04","refundPercent":75}}
~~~

Avec deux versements de 900 TND sur trois, 75 % crédite 1 350 TND. Payment verrouille le plan et les transactions. Le premier traitement clôt le plan, même à 0 %. Un doublon, un propriétaire différent ou une réservation sans paiement réussi ne déclenche aucun crédit. Lors d’un refus, Payment émet payment.failed. Booking doit alors annuler et renvoyer booking.cancelled avec refundPercent égal à 100.

Pour tout crédit positif, y compris manuel, Payment émet payment.refunded avec data.bookingId (UUID en chaîne), userId et refundPercent. Booking écoute cette clé pour passer à REFUNDED, Loyalty pour retirer les points. Le remboursement ne provoque pas de virement bancaire.

Les événements sortants sont inscrits dans payment_outbox dans la transaction métier. Un traitement toutes les deux secondes réessaie les événements sans confirmation RabbitMQ ou sans routage. Conserver les confirmations corrélées et les retours obligatoires. Prévoir une instance de diffusion. Les consommateurs doivent dédupliquer par eventId en cas de nouvelle livraison.

## Démonstration

- CARD simule un refus HTTP 402 avec un numéro fictif finissant par 0000. Ne jamais saisir de vraie carte. CASH et BANK_TRANSFER simulent un règlement immédiat.
- GET /payments/convert?amount=900&currency=EUR utilise les taux pédagogiques fixes de 0,30 EUR ou 0,32 USD par TND. La comptabilité interne reste en TND.
- STRIPE_TEST utilise le moyen de test pm_card_visa via PaymentIntent en EUR ou USD avec une clé sk_test_ uniquement. Définir PAYMENT_STRIPE_TESTKEY ou la propriété payment.stripe.test-key. Aucun formulaire Stripe réel ni clé dans le dépôt.
- Les notifications sont enregistrées en base. Les rappels démarrent trois jours avant la date, puis le jour même et une fois en retard. Le serveur vérifie chaque minute. Un envoi SMTP nécessite payment.mail.from, les propriétés spring.mail.host, port et les paramètres d'authentification/TLS adaptés au serveur de test. Utiliser une boîte de test. Le destinataire vient du jeton avec email_verified vrai. En cas d'échec, trois tentatives au maximum. Les factures sont jointes au format PDF.
- GET /payments/admin/dashboard?from=2026-01-01&to=2026-12-31 fournit les indicateurs et données des graphiques. Même période sur /payments/admin/report.xlsx et /payments/admin/report.pdf. Les dates sont inclusives (un an maximum). Le net des opérations inclut les paiements par portefeuille et déduit les crédits à leur date effective. Les retards sont ceux du jour.

## Tests et intégration

Lancer `mvn test` avec Java 17 ou supérieur. Les tests utilisent H2, Booking et RabbitMQ simulés. La configuration MySQL de développement utilise Hibernate update. Vérifier les colonnes enum method et status sur une base déjà créée et préparer les migrations avant déploiement. Les rappels supposent une instance de Payment. Aucune donnée du registre de l'ancienne démo Angular n'est importée.

## Contrat Booking

Par défaut, Payment appelle GET /bookings/{id} via Eureka. Pour un test isolé, payment.booking-url permet de cibler un serveur HTTP de test. Exemple de réponse attendue pour le premier versement.

~~~json
{"id":"e6ec599a-693a-423c-b52d-5d29f5d645b5","userId":"34b351aa-7142-4f04-9788-184a2fe4cc04","totalPrice":2700.00,"status":"PENDING","departureDate":"2030-06-15"}
~~~

Pour tester avec l’ancienne version de Booking, activer payment.legacy-booking=true. Cette option utilise GET /api/bookings/{id}, clientId et totalAmount. Si chaque prestation possède un startDate, la première date sert de départ. Sinon la date est absente. Le clientId doit déjà correspondre au sub Keycloak. Désactiver cette option dès le déploiement du nouveau contrat. Booking doit aussi publier booking.cancelled et consommer payment.refunded.

Le champ bookingId est un UUID, userId est le sub Keycloak exact. Les identifiants de paiement et facture restent numériques. Sur margarita.events, les messages JSON contiennent eventId, type, occurredAt et data. payment.done fournit paymentId, bookingId, userId et amount. payment.failed fournit paymentId, bookingId et reason.

### Base existante

Sur une base MySQL neuve Hibernate crée les colonnes booking_id en VARCHAR(36) et user_id en chaîne. Avant toute mise à niveau d’une ancienne base contenant des identifiants numériques, faire une sauvegarde et établir la correspondance réelle avec Booking et Keycloak. Migrer ensemble payments, payment_schedules, payment_wallets et payment_notices (y compris les clés des rappels). Une simple conversion SQL des nombres en texte ne suffit pas. Éviter le démarrage avec ddl-auto=update sur des données non migrées.
