# Margarita Travels — démonstration Payment

Depuis Frontend avec Node 24 et npm, lancer `npm ci` pour une installation neuve, puis `npm start`. Ouvrir http://localhost:4200. Un seul serveur à la fois. Le serveur Vite fournit aussi /demo, donc dist seul ne suffit pas. Utiliser uniquement sur localhost avec des données fictives.

## Parcours proposé

1. Choisir 3 fois et EUR. La démo utilise des taux fixes de 0,30 EUR et 0,32 USD par TND. Les calculs se font en centièmes de dinar comme dans le modèle Payment. Les échéances sont espacées de 30 jours. Un départ doit suivre la dernière échéance.
2. Essayer 0000, puis 4242. Consulter la facture dans Historique. Le QR et le lien ouvrent la transaction dans le registre sur le même ordinateur. Il ne s’agit pas d’une signature numérique.
3. Dans Administration, avancer de 27 jours pour le rappel. Régler le deuxième versement, puis avancer de 73 jours. Avec le départ initial à J+120, il reste alors 20 jours. Annuler pour créditer 75 % des 1 800 TND payés. Le solde est réutilisable pour une nouvelle réservation. Ce crédit ne déclenche aucun remboursement bancaire.
4. Filtrer les dates du tableau de bord. Exporter Excel ou choisir Enregistrer au format PDF dans la fenêtre d’impression. Le net représente les versements moins les crédits de la démo, y compris les versements par portefeuille.
5. Les rappels sont vérifiés chaque minute et au chargement, pendant le fonctionnement du serveur. L’horloge de simulation ajoute des jours au calendrier réel sans modifier Windows.

## Périmètre

Registre de démonstration partagé, distinct de Spring Boot et Keycloak. Les onglets ne sont pas des contrôles de rôles. Le nouveau registre est dans .demo/ledger.json et les brouillons sont dans .demo/*.eml. L’ancien historique localStorage est préservé et séparé. Ne pas exposer ce serveur sur un réseau.

## Options externes

Utiliser un fichier .env.local ignoré par Git, puis relancer le serveur. Ne jamais préfixer les secrets par VITE_. Aucune clé réelle de production.

- DEMO_STRIPE_KEY accepte uniquement une clé sk_test_. Stripe Checkout test revient sur le site local. Les TND sont convertis en EUR pour Checkout. Le paiement est validé au retour, sans webhook. Conserver une seule session en cours et terminer le retour avant une autre opération.
- Par défaut, Nodemailer produit des brouillons locaux avec PDF joint pour les paiements. Pour envoyer à une boîte de test fixe, configurer DEMO_SMTP_HOST, DEMO_SMTP_PORT (587 ou 465), DEMO_SMTP_USER, DEMO_SMTP_PASS, DEMO_FROM et DEMO_TO. Une fois activé, l’envoi est automatique pour les paiements réussis et rappels.

## Tests

`node check-demo.mjs` utilise Edge et le port 4288 avec des données isolées et sans services externes. `npm run build` compile les fichiers Angular. Les fichiers .demo/test.pdf et .demo/checkout.png sont des sorties de test.
