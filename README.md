# Location Auto

Application de gestion des clients, du parc et des contrats de location. Le projet utilise Java 21, Spring Boot 4, Thymeleaf et PostgreSQL.

## Lancer le MVP

Prérequis indispensables pour cette procédure : un JDK 21, Docker et Docker Compose. Depuis la racine du projet, en Bash ou Zsh :

```sh
export DB_PASSWORD='choisir-un-mot-de-passe-local'
docker compose up -d --wait
./mvnw spring-boot:run
```

Ouvrez [http://localhost:3000](http://localhost:3000). Flyway crée les tables au premier démarrage. La base conserve les données entre les lancements de Compose.

Sous Windows, définissez la variable avec `$env:DB_PASSWORD = 'choisir-un-mot-de-passe-local'` dans PowerShell et lancez `.\mvnw.cmd spring-boot:run`.

| Variable | Valeur par défaut |
| --- | --- |
| `DB_PASSWORD` | Obligatoire |
| `DB_USER` | `location` |
| `DB_URL` | `jdbc:postgresql://localhost:5432/location` |
| `DB_PORT` | `5432` pour le port local publié par Compose |
| `PORT` | `3000` pour l’application |
| `LOCATION_ZONE` | `Europe/Paris` pour la saisie et l’affichage |
| `LOCATION_INTERVALLE` | `10s` entre les vérifications des échéances |

Si vous changez `DB_PORT`, alignez aussi le port de `DB_URL`. Après avoir arrêté l’application, utilisez `docker compose down` pour arrêter PostgreSQL.

## Démarrer avec des données de démonstration

Après avoir démarré PostgreSQL, lancez l’application avec le profil `demo`.

```sh
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Le premier lancement ajoute trois clients, quatre véhicules et six contrats fictifs. L’écran **Contrats** contient un départ prêt à être enregistré, une location en cours qui arrive à échéance après cinq minutes, une location déjà en retard et des contrats dans l’historique. Dans **Véhicules**, la Citroën C3 est en panne et peut être remise en service.

Les dates sont calculées au moment du premier chargement. Les redémarrages conservent les exemples et les actions déjà réalisées. Utilisez une base de développement dédiée pour repartir avec des échéances neuves.

## Essayer les parcours

1. Créez un client fictif et un véhicule dans leurs écrans respectifs.
2. Dans **Contrats**, créez une réservation dont le départ prévu est à la minute courante et dont le retour est ultérieur. Remettez les clés, puis enregistrez le retour.
3. Créez deux réservations contiguës sur le même véhicule et faites démarrer la première. Laissez passer son échéance et l’heure du départ suivant. Rechargez la page après la vérification des échéances pour constater le retard et l’annulation de la réservation bloquée.
4. Sur une location active avec d’autres réservations en attente, déclarez une panne depuis **Véhicules**. L’arrêt et les annulations apparaissent dans **Contrats**. Enregistrez la récupération depuis le contrat interrompu, puis confirmez la remise en service depuis **Véhicules**.

## Architecture et données

- Les packages `client`, `vehicule` et `contrat` regroupent les contrôleurs MVC, les services et les repositories Spring Data JPA. Les vues Thymeleaf se trouvent dans `src/main/resources/templates`.
- Flyway versionne le schéma. PostgreSQL applique les unicités, la validité des périodes, les liens entre tables et l’unicité d’un contrat actif par véhicule.
- Le service des contrats prend un verrou d’écriture sur le véhicule avant les vérifications et les changements de disponibilité. Il applique chaque opération métier dans une transaction.
- Les créneaux commencent à l’heure prévue et excluent leur borne de fin. Un agent peut enregistrer le départ pendant le créneau prévu. Le traitement planifié marque les retards et annule les départs bloqués. Un retour vérifie également les départs déjà bloqués depuis la dernière vérification.
- Le numéro de permis et l’immatriculation sont enregistrés en majuscules. L’unicité du nom et du prénom est insensible à la casse. Les états annulés restent consultables après la remise en service.

## Tests

`./mvnw verify` lance les tests MVC et métier avec un PostgreSQL isolé dans Testcontainers. Docker doit être disponible. Les tests utilisent une horloge contrôlée pour vérifier les échéances et vérifient également deux demandes de réservation concurrentes.
