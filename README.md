# Location Auto

Application de gestion des locations automobiles réalisée dans le cadre du TP. Un agent enregistre les clients et les véhicules, réserve un créneau, remet les clés et enregistre le retour. L’application suit également les retards, les pannes et leurs conséquences sur les contrats suivants.

## Architecture

Le projet adopte une **architecture en couches dans une application Spring Boot unique**, organisée par fonctionnalité autour des packages `client`, `vehicule` et `contrat`. Les contrôleurs Spring MVC traitent les requêtes et rendent les pages Thymeleaf. Les services appliquent les règles métier. Les repositories Spring Data JPA accèdent aux données avec Hibernate et PostgreSQL.

Ce choix donne aux parcours interactifs et aux tâches automatiques un accès aux mêmes règles de location. Il permet de définir les transactions au niveau des opérations métier, par exemple pour déclarer une panne et annuler tous les contrats concernés dans une seule transaction. Une architecture hexagonale aurait isolé la persistance derrière des ports propres à l’application. Pour ce TP, le périmètre est centré sur une interface web et une base relationnelle. L’accès direct aux repositories Spring Data réduit le nombre d’interfaces et de conversions à maintenir, et les tests d’intégration exercent les transactions sur PostgreSQL.

```mermaid
flowchart LR
    Agent["Agent de location"] --> Web["Spring MVC · Contrôleurs et pages Thymeleaf"]
    Web --> Services["Services métier"]
    Planification["Spring Scheduling · Vérification des échéances"] --> Services
    Services --> Repos["Spring Data JPA · Repositories"]
    Repos --> Base[("PostgreSQL")]
    Flyway["Flyway · Migrations SQL"] --> Base
```

| Choix technique | Justification dans le projet |
| --- | --- |
| Java 21, Spring Boot 4 et Maven Wrapper | Le framework configure le serveur web, l’accès aux données et les composants Spring. Le Wrapper fournit une version commune de Maven pour l’équipe. |
| Spring MVC, Thymeleaf et Bean Validation | Le rendu côté serveur couvre les trois écrans avec le même projet Java. Les formulaires appliquent les contraintes de saisie et affichent les erreurs au point où l’agent peut les corriger. |
| Spring Data JPA et PostgreSQL | Les repositories fournissent les accès courants et la requête de chevauchement. PostgreSQL garantit les unicités, l’intégrité des références et la cohérence des dates. |
| Flyway et validation du schéma par Hibernate | Les migrations SQL versionnent la structure de la base. Au démarrage, Hibernate vérifie la compatibilité des mappings avec le schéma. |
| Spring Scheduling et `Clock` injectée | Toutes les dix secondes par défaut, une tâche sélectionne les véhicules concernés par une échéance. Le service vérifie de nouveau leur situation sous verrou avant d’appliquer la transition. Les tests pilotent l’horloge pour reproduire les cas de retard avec des horaires précis. |

### Organisation des packages

La classe `LocationAutoApplication` se trouve à la racine `fr.ecole.location`. Spring Boot y démarre la détection des composants et des entités. Les fonctionnalités partagent la même structure de sous-packages. [Organisation du code Spring Boot](https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html)

| Package | Responsabilité |
| --- | --- |
| `client`, `vehicule`, `contrat` | Trois fonctionnalités. Chacune contient `web` pour les contrôleurs MVC, `dto` pour les données saisies, `service` pour les opérations métier, `model` pour les entités et `repository` pour l’accès aux données. |
| `contrat.scheduling` | Tâche qui sélectionne les échéances et délègue leur traitement au service des contrats. |
| `config` | Configuration de l’horloge, du fuseau de l’agence et de la planification. |
| `commun`, `web`, `demo` | Exception métier partagée, route d’accueil et chargement des données fictives. |

## Modèle de données

Chaque contrat concerne **un client et un véhicule**. Un client peut être associé à plusieurs contrats simultanés sur des véhicules différents. Un véhicule conserve l’historique de ses locations.

```mermaid
erDiagram
    CLIENT ||--o{ CONTRAT : signe
    VEHICULE ||--o{ CONTRAT : concerne

    CLIENT {
        bigint id PK
        varchar nom
        varchar prenom
        date date_naissance
        varchar numero_permis UK
        varchar adresse
    }

    VEHICULE {
        bigint id PK
        varchar marque
        varchar modele
        varchar motorisation
        varchar couleur
        varchar immatriculation UK
        date date_acquisition
        varchar etat
    }

    CONTRAT {
        bigint id PK
        bigint client_id FK
        bigint vehicule_id FK
        timestamptz debut_prevu
        timestamptz fin_prevue
        timestamptz depart_reel
        timestamptz retour_reel
        timestamptz annule_le
        varchar motif_annulation
        varchar statut
    }
```

Le schéma impose aussi l’unicité du trio **nom, prénom et date de naissance**, avec comparaison insensible à la casse pour les noms. Le permis et l’immatriculation sont normalisés en majuscules à la saisie. Les horaires de location sont stockés sous forme d’instants et affichés dans le fuseau de l’agence, `Europe/Paris` par défaut. [Migration Flyway](src/main/resources/db/migration/V1__schema_initial.sql)

## Règles de location

### Disponibilité et concurrence

Le planning utilise des créneaux à borne de fin exclue. Un contrat qui se termine à 14 h et un contrat qui commence à 14 h peuvent donc coexister. La remise des clés exige que le véhicule soit disponible et que le créneau du contrat soit ouvert.

La disponibilité du planning est vérifiée dans `ContratService.reserver`. Le service prend un **verrou d’écriture sur le véhicule** (`PESSIMISTIC_WRITE`), vérifie ses réservations et enregistre la demande dans la même transaction. Une seconde demande concurrente pour ce véhicule attend la fin de la première transaction avant de vérifier le planning. La base protège également l’unicité d’un contrat actif par véhicule avec un index partiel sur les contrats `EN_COURS` et `EN_RETARD`. [Service de location](src/main/java/fr/ecole/location/contrat/service/ContratService.java) · [Verrou du véhicule](src/main/java/fr/ecole/location/vehicule/repository/VehiculeRepository.java)

### Cycle du contrat

```mermaid
stateDiagram-v2
    state "En attente" as ATTENTE
    state "En cours" as COURS
    state "En retard" as RETARD
    state "Terminé" as TERMINE
    state "Annulé" as ANNULE

    [*] --> ATTENTE : réservation
    ATTENTE --> COURS : remise des clés
    COURS --> TERMINE : retour
    COURS --> RETARD : échéance atteinte sans retour
    RETARD --> TERMINE : retour
    ATTENTE --> ANNULE : panne ou départ bloqué par un retard
    COURS --> ANNULE : panne
    RETARD --> ANNULE : panne
```

- **Retard.** Une location active passe en retard lorsque le véhicule manque à l’échéance. Le contrat suivant est annulé si le véhicule est toujours absent à l’heure prévue de ce départ. Un retour tardif effectué avant cet horaire conserve la réservation. Le service de retour vérifie également les départs bloqués entre deux exécutions de la tâche planifiée.
- **Panne.** Le véhicule passe à `EN_PANNE` et tous ses contrats en attente sont annulés. L’équipe a étendu la règle du sujet à la location déjà active, qui est interrompue avec le motif `PANNE`. Le système conserve l’heure d’arrêt et permet de saisir séparément l’heure de récupération. Un agent confirme ensuite la remise en service. Les contrats annulés restent dans l’historique.

## Couverture du sujet du TP

| Exigence initiale | Mise en œuvre et vérification |
| --- | --- |
| Gérer les clients avec nom, prénom, date de naissance, numéro de permis et adresse | L’entité `Client` et le formulaire `NouveauClient` couvrent les cinq champs. Le test MVC vérifie l’accès à l’écran et les tests d’intégrité contrôlent les doublons. |
| Gérer le parc avec marque, modèle, motorisation, couleur, immatriculation, date d’acquisition et état | L’entité `Vehicule` conserve les données demandées. Le parc affiche les états `DISPONIBLE`, `EN_LOCATION` et `EN_PANNE`. |
| Relier client et véhicule dans un contrat identifié, daté et doté d’un état | Les clés étrangères sont obligatoires. Le formulaire de réservation alimente les horaires prévus et le service gère les cinq statuts du sujet. Le test MVC suit un contrat de la réservation au retour. |
| Garantir l’unicité de l’identité client, du permis et de l’immatriculation | Les trois contraintes sont appliquées par PostgreSQL. Un test essaie chacun des trois doublons. |
| Autoriser plusieurs véhicules pour le même client et un seul contrat de location à la fois pour un véhicule | Les tests couvrent les réservations simultanées d’un client sur deux véhicules, les créneaux contigus, le refus d’un chevauchement et deux demandes concurrentes sur le même véhicule. |
| Empêcher la location d’un véhicule en panne | Le service refuse sa réservation et la remise des clés exige un véhicule disponible. Le test de panne vérifie le refus d’une nouvelle réservation. |
| Annuler les contrats en attente lors d’une panne | La transaction de panne annule les réservations en attente et interrompt la location active. Un test vérifie l’annulation de plusieurs contrats, la récupération et la remise en service. |
| Signaler les retards et annuler la réservation suivante si son départ est bloqué | Les tests avec horloge contrôlée vérifient le passage en retard, la conservation d’un départ encore possible et l’annulation d’un départ bloqué, y compris si le retour intervient avant le prochain passage de la tâche. |

La suite [LocationAutoIntegrationTest](src/test/java/fr/ecole/location/LocationAutoIntegrationTest.java) exerce Spring MVC et un PostgreSQL isolé dans Testcontainers. [DonneesDemoIntegrationTest](src/test/java/fr/ecole/location/demo/DonneesDemoIntegrationTest.java) vérifie le chargement du profil `demo` et la conservation des données lors d’un nouveau chargement. Les tests unitaires couvrent les validations du service de location, les conversions horaires et la délégation des échéances.

## Démarrage et démonstration

La procédure locale requiert **un JDK 21, Docker et Docker Compose**. Depuis la racine du projet, en Bash ou Zsh, choisissez un mot de passe local et lancez PostgreSQL puis l’application.

```sh
export DB_PASSWORD='choisir-un-mot-de-passe-local'
docker compose up -d --wait
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Ouvrez [Location Auto sur le port local 3000](http://localhost:3000). Sous Windows, définissez la variable avec `$env:DB_PASSWORD = 'choisir-un-mot-de-passe-local'` dans PowerShell et lancez `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"`. Le lancement standard avec `./mvnw spring-boot:run` convient pour travailler sur une base sans jeu de démonstration.

Le profil `demo` ajoute trois clients, quatre véhicules et six contrats au premier chargement. Les dates sont calculées à ce moment et les redémarrages conservent les actions déjà réalisées. Utilisez une base de développement dédiée pour repartir avec des échéances neuves.

1. **Réservation et retour.** Remettez les clés pour la Renault Clio `DEMO-001` et enregistrez son retour dans **Contrats**.
2. **Retard.** Au premier chargement, le retour de la Peugeot `DEMO-002` est prévu après cinq minutes et son départ suivant après dix minutes. Laissez passer les échéances, puis rechargez le planning pour voir le retard et l’annulation. Le contrat de la Toyota `DEMO-003` est déjà en retard.
3. **Panne.** Sur un véhicule avec une location active et une réservation en attente, déclarez une panne depuis **Véhicules**. Vérifiez les annulations dans **Contrats**, enregistrez la récupération, puis confirmez la remise en service.

### Configuration et tests

| Variable | Valeur par défaut |
| --- | --- |
| `DB_PASSWORD` | Obligatoire |
| `DB_USER` | `location` |
| `DB_URL` | `jdbc:postgresql://localhost:5432/location` |
| `DB_PORT` | `5432` pour le port hôte publié par Compose |
| `PORT` | `3000` pour l’application |
| `LOCATION_ZONE` | `Europe/Paris` |
| `LOCATION_INTERVALLE` | `10s` entre deux vérifications |

Depuis la racine du projet, Compose et Spring Boot peuvent lire les variables dans `.env`. Utilisez des lignes simples `NOM=valeur`, sans guillemets. Si le port 5432 est occupé, définissez par exemple `DB_PORT=5433`. L’URL JDBC par défaut suit ce port. Si vous avez défini `DB_URL`, vérifiez qu’elle pointe vers la bonne instance. Pour arrêter PostgreSQL, utilisez `docker compose down`.

Avec Docker actif, lancez la suite d’intégration.

```sh
./mvnw verify
```

Le rapport JaCoCo est généré dans `target/site/jacoco/index.html`. Pour exécuter uniquement les tests unitaires, utilisez `./mvnw test -Dtest='*,!**/*IntegrationTest'`.
