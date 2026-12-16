# Location Auto

[Présentation du projet](https://strange500.github.io/location-auto/) · [Fichier HTML de présentation](https://strange500.github.io/location-auto/#slide-1)

Application de gestion des locations automobiles réalisée dans le cadre du TP. Un agent enregistre les clients et les véhicules, réserve un créneau, remet les clés et enregistre le retour. L’application suit aussi les retards, les pannes et leurs conséquences sur les contrats suivants.

Le projet est composé d’une **API REST Spring Boot** et d’un **front web séparé** qui ne communique qu’avec cette API. Les deux sont livrés par la même application : le front est compilé en un seul fichier servi comme page d’accueil.

## Architecture

### Vue d’ensemble

Architecture **en couches**, organisée **par fonctionnalité** (`client`, `vehicule`, `contrat`). Chaque fonctionnalité contient les mêmes couches, et les dépendances vont toujours de l’interface vers l’infrastructure, en passant par le métier.

```mermaid
flowchart LR
    Agent["Agent de location"] --> Front["Front web · React (front/)"]
    Front -->|"JSON · /api/v1"| Web["Interface REST · contrôleurs + DTO"]
    Web --> Metier["Métier · services, décorateurs, modèle"]
    Planif["Tâche planifiée · échéances"] --> Metier
    Metier --> Infra["Infrastructure · BDD services, mappers, entités JPA"]
    Infra --> Base[("PostgreSQL")]
    Flyway["Flyway · migrations"] --> Base
    Web -.->|"springdoc génère les types"| Front
```

| Couche | Package | Rôle |
| --- | --- | --- |
| Interface | `*.web`, `*.dto`, `commun.web` | Contrôleurs REST, DTO d’entrée (validés) et de sortie, traduction des exceptions en codes HTTP |
| Métier | `*.service`, `*.service.validation`, `*.model`, `contrat.listener`, `contrat.scheduling` | Règles du sujet, transitions du contrat, verrous et transactions. **Aucune dépendance à JPA ni à swagger** |
| Infrastructure | `*.infrastructure` | Entités JPA, repositories Spring Data, mappers entité ↔ métier, services d’accès BDD (`ClientsBdd`, `VehiculesBdd`, `ContratsBdd`) |
| Commun | `commun`, `commun.exception`, `commun.validation`, `config`, `demo` | Exceptions métier, horloge et fuseau de l’agence, configuration, données de démonstration |

### Patterns et principes

| Pattern / principe | Où | Pourquoi |
| --- | --- | --- |
| **Chaîne de responsabilité** | `EtapeValidation` (`commun.validation`), étapes dans `*.service.validation` | Une règle par maillon (identité, permis, immatriculation ; créneau, panne, véhicule rendu, chevauchement). La première règle non respectée arrête la chaîne. Exercice 4 du TD |
| **Décorateur** | `ClientServiceValidant`, `VehiculeServiceValidant` | Ajoute les règles d’unicité autour du service de base sans le modifier (ouvert/fermé). Composition derrière une interface, et non héritage |
| **Observer** (événements Spring) | `VehiculeEnPanneEvent` → `AnnulationSurPanneListener` | Le véhicule n’a pas besoin de connaître les contrats. Écouteur **synchrone** : panne et annulations sont dans la même transaction |
| **Inversion de dépendance** | `RecuperationsEnAttente` (déclarée dans `vehicule`, implémentée dans `contrat`) | Supprime le cycle `vehicule` ↔ `contrat` : toutes les dépendances vont de `contrat` vers `vehicule` |
| **Mapper** | `ClientMapper`, `VehiculeMapper`, `ContratMapper` | Le modèle métier reste indépendant de JPA, donc testable sans base |
| **DTO** | `NouveauClient`, `ContratOutput`… | L’API n’expose jamais d’entité ni d’objet métier |
| **Repository** | Spring Data JPA | Accès aux données standard, verrou `PESSIMISTIC_WRITE` sur le véhicule |
| **OpenAPI généré** | Contrôleurs et DTO Java, springdoc, `ConfigurationOpenApi` | Le front génère ses types depuis le document exposé sur `/v3/api-docs.yaml`. Les énumérations deviennent des schémas nommés sans annoter le modèle (`ModelResolver.enumsAsRef`) |

### Choix techniques et justification

| Choix | Justification |
| --- | --- |
| Une seule application Spring Boot (Java 21, Spring Boot 4) | Le périmètre (trois notions, une base) ne justifie ni microservices ni broker. Une transaction couvre une opération métier complète |
| API REST sous `/api/v1` | Le sujet demande un back. Les actions métier (départ, retour, panne…) sont des `POST` d’actions et non un `PATCH` du statut, car elles appliquent des règles |
| PostgreSQL + Flyway | Les contraintes SQL (unicités, clés étrangères, cohérence des dates, index unique partiel des contrats actifs) servent de filet de sécurité derrière les règles métier |
| Modèle métier séparé des entités | Métier testable unitairement sans base. Contrepartie assumée : chaque opération enregistre explicitement ses changements (plus d’enregistrement automatique par Hibernate) |
| `Clock` injectée | Les tests pilotent l’heure pour reproduire les retards à la seconde près |
| Front React compilé en un seul fichier | Même origine que l’API : pas de CORS ni de deuxième serveur au lancement. npm n’est nécessaire que pour **reconstruire** le front |
| Pas d’authentification | Hors périmètre du TP, déclaré explicitement dans le contrat (`security: []`) |

## API

Springdoc expose la spécification de l’API générée depuis les contrôleurs et DTO sur `/v3/api-docs`.

| Ressource | Route | Verbe | Réponse |
| --- | --- | --- | --- |
| Clients | `/api/v1/clients` | `GET` / `POST` | 200 / 201 + `Location` |
| | `/api/v1/clients/{id}` | `GET` | 200 ou 404 |
| Véhicules | `/api/v1/vehicules` | `GET` / `POST` | 200 / 201 + `Location` |
| | `/api/v1/vehicules/{id}` | `GET` | 200 ou 404 |
| | `/api/v1/vehicules/{id}/panne` | `POST` | 200, véhicule mis à jour |
| | `/api/v1/vehicules/{id}/remise-en-service` | `POST` | 200, véhicule mis à jour |
| Contrats | `/api/v1/contrats` | `GET` / `POST` | 200 / 201 + `Location` |
| | `/api/v1/contrats/{id}` | `GET` | 200 ou 404 |
| | `/api/v1/contrats/{id}/depart` | `POST` | 200, contrat mis à jour |
| | `/api/v1/contrats/{id}/retour` | `POST` | 200, contrat mis à jour |
| | `/api/v1/contrats/{id}/recuperation` | `POST` | 200, contrat mis à jour |

- **Dates** : en entrée, avec décalage (`2026-12-01T14:00:00+01:00`), ce qui supprime toute ambiguïté au changement d’heure. En sortie, exprimées dans le fuseau de l’agence (`Europe/Paris` par défaut).
- **Erreurs** : toujours `{ "statut", "message", "champs" }`. `champs` n’apparaît que pour une saisie invalide.

| Code | Cas |
| --- | --- |
| 400 | Saisie invalide (champ manquant, format), fin avant le début, créneau déjà passé |
| 404 | Client, véhicule ou contrat introuvable |
| 409 | Doublon (identité, permis, immatriculation), chevauchement, véhicule en panne ou encore loué, transition interdite |

## Front

Sources dans [front/](front) : React, TypeScript, Tailwind et shadcn/ui. Trois écrans : **Contrats** (réservation, remise des clés, retour, récupération), **Véhicules** (ajout, panne avec confirmation, remise en service) et **Clients** (ajout).

- Le client HTTP est **généré** depuis Springdoc (`openapi-typescript` + `openapi-fetch`). Aucun type d’API n’est écrit à la main : si le contrat change, la compilation signale les écarts.
- Le front propose l’action correspondant au statut, mais **l’API reste seule juge** : un refus est affiché avec le message renvoyé.
- Le planning se recharge toutes les 20 secondes, seulement quand l’onglet est visible.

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

Le schéma impose aussi l’unicité du trio **nom, prénom et date de naissance**, avec comparaison insensible à la casse. Le permis et l’immatriculation sont normalisés en majuscules par le modèle métier. [Migration Flyway](src/main/resources/db/migration/V1__schema_initial.sql)

## Règles de location

### Unicité

Les décorateurs déroulent une chaîne de responsabilité (`IdentiteUniqueEtape` → `PermisUniqueEtape`, `ImmatriculationUniqueEtape`). Ils vérifient les doublons **sur les valeurs normalisées** et renvoient un message précis (identité, permis ou immatriculation). Les contraintes SQL restent en place : si deux créations simultanées passent la vérification, la base tranche et l’API renvoie 409.

### Disponibilité et concurrence

Le planning utilise des créneaux à borne de fin exclue : un contrat qui se termine à 14 h et un contrat qui commence à 14 h peuvent coexister. Toute opération qui touche la disponibilité d’un véhicule (réservation, départ, retour, panne, remise en service, échéances) prend d’abord un **verrou d’écriture sur le véhicule**, puis vérifie les règles dans la même transaction. Une seconde demande concurrente attend la fin de la première. [Service des contrats](src/main/java/fr/ecole/location/contrat/service/ContratService.java)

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

L’objet métier `Contrat` refuse lui-même les transitions absentes de ce diagramme (409). [Modèle Contrat](src/main/java/fr/ecole/location/contrat/model/Contrat.java)

- **Retard.** Une location active passe en retard quand le véhicule manque à l’échéance. Le contrat suivant est annulé si le véhicule est toujours absent à l’heure prévue de ce départ. Un retour tardif effectué avant cet horaire conserve la réservation. Le retour traite aussi les départs bloqués entre deux passages de la tâche planifiée.
- **Panne.** Le véhicule passe à `EN_PANNE` et publie un événement. L’écouteur des contrats annule les réservations en attente (règle du sujet) et interrompt la location en cours avec le motif `PANNE` (ajout de l’équipe). L’agent enregistre ensuite la récupération du véhicule, puis confirme la remise en service, refusée tant que la récupération n’est pas faite. Les contrats annulés restent dans l’historique.

## Couverture du sujet du TP

| Exigence | Mise en œuvre | Test unitaire | Test d’intégration |
| --- | --- | --- | --- |
| Clients, véhicules, contrats et leurs attributs | Modèle métier, entités, migration Flyway | `ClientMapperTest`, `VehiculeMapperTest`, `ContratMapperTest` | `creeEtClotureUnContratParLApi` |
| Client unique (nom, prénom, naissance) | `IdentiteUniqueEtape` (chaîne de `ClientServiceValidant`) + index SQL | `ClientServiceValidantTest.refuseUnClientDejaExistant` | `refuseLesDoublonsDeClientDePermisEtDeVehicule` |
| Permis unique | `PermisUniqueEtape` (chaîne de `ClientServiceValidant`) + contrainte SQL | `ClientServiceValidantTest.refuseUnPermisDejaUtilise` | `refuseLesDoublonsDeClientDePermisEtDeVehicule` |
| Véhicule unique (immatriculation) | `ImmatriculationUniqueEtape` (chaîne de `VehiculeServiceValidant`) + contrainte SQL | `VehiculeServiceValidantTest.refuseUneImmatriculationExistante` | `refuseLesDoublonsDeClientDePermisEtDeVehicule` |
| Un client peut louer plusieurs véhicules, un véhicule un seul client par période | `SansChevauchementEtape`, sous verrou du véhicule | `ContratServiceTest.refuseUnCreneauQuiChevaucheUnContrat` | `autoriseLesCreneauxContigusEtPlusieursVehiculesPourUnClient`, `arbitreDeuxReservationsConcurrentesSurLeMemeCreneau` |
| Véhicule en panne non louable | `VehiculeHorsPanneEtape` (chaîne de `ContratService.reserver`) | `ContratServiceTest.refuseLaReservationDunVehiculeEnPanne` | `interromptLaLocationEtAnnuleToutesLesReservationsEnCasDePanne` |
| Panne → contrats en attente annulés | Événement + `AnnulationSurPanneListener` | `AnnulationSurPanneListenerTest`, `VehiculeServiceImplTest.declarerPannePasseEnPanneEtPublieLEvenement` | `interromptLaLocationEtAnnuleToutesLesReservationsEnCasDePanne` |
| Retard si le véhicule n’est pas rendu à l’échéance | `ContratService.actualiserEcheances` + tâche planifiée | `ContratServiceTest.passeEnRetardApresLEcheance` | `conserveLaReservationSuivanteSiLeVehiculeEstRenduAvantSonDepart` |
| Contrat suivant annulé si le retard bloque son départ | `ContratService.traiterRetard` | `ContratServiceTest.annuleLaReservationSuivanteBloqueeParLeRetard` | `annuleSeulementLesDepartsDejaBloquesParLeRetard`, `leRetourTraiteAussiLesDepartsManquesEntreDeuxVerifications` |
| Cohérence des transitions | Garde-fous de `Contrat` | `ContratTest` | `creeEtClotureUnContratParLApi` (second retour refusé) |
| API décrite par Springdoc | Contrôleurs REST + `GestionErreurs` | `ClientControllerTest`, `VehiculeControllerTest`, `ContratControllerTest` et `GestionErreursTest` | Appels REST dans `LocationAutoIntegrationTest` |

## Démarrage et démonstration

La procédure locale requiert **un JDK 21, Docker et Docker Compose**. Depuis la racine du projet, en Bash ou Zsh :

```sh
export DB_PASSWORD='choisir-un-mot-de-passe-local'
docker compose up -d --wait
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Ouvrez [Location Auto sur le port local 3000](http://localhost:3000). Sous Windows, définissez la variable avec `$env:DB_PASSWORD = 'choisir-un-mot-de-passe-local'` dans PowerShell et lancez `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"`.

Le profil `demo` ajoute trois clients, quatre véhicules et six contrats au premier chargement. Les dates sont calculées à ce moment, et les redémarrages conservent les actions déjà réalisées. Utilisez une base de développement dédiée pour repartir avec des échéances neuves.

1. **Réservation et retour.** Dans **Contrats**, remettez les clés pour la Renault Clio `DEMO-001`, puis enregistrez son retour.
2. **Retard.** Au premier chargement, le retour de la Peugeot `DEMO-002` est prévu après cinq minutes et son départ suivant après dix minutes. Laissez passer les échéances : le planning se recharge seul et montre le retard, puis l’annulation. Le contrat de la Toyota `DEMO-003` est déjà en retard.
3. **Panne.** Dans **Véhicules**, déclarez une panne sur un véhicule avec une location active et une réservation en attente. Vérifiez les annulations dans **Contrats**, enregistrez la récupération, puis remettez le véhicule en service.

### Déployer la pile complète

Avec Docker Engine et Docker Compose v2, définissez `DB_PASSWORD` dans le fichier `.env` ou dans l’environnement, puis lancez depuis la racine :

```sh
./mvnw clean verify
docker compose -f compose.prod.yml up -d --build --wait
```

Avec Podman sans privilèges et `podman-compose`, utilisez cette variante depuis la racine. Le service temporaire reste disponible entre les tests PostgreSQL et s’arrête à la sortie du sous-shell. Le fichier `.env` doit contenir `DB_PASSWORD` si la variable n’est pas déjà exportée.

```sh
(
  set -e
  dossier=$(mktemp -d "$XDG_RUNTIME_DIR/location.XXXXXX")
  export DOCKER_HOST="unix://$dossier/podman.sock" TESTCONTAINERS_RYUK_DISABLED=true
  podman system service --time=0 "$DOCKER_HOST" &
  pid=$!
  trap 'kill "$pid"' EXIT
  ./mvnw clean verify
) && podman-compose -f compose.prod.yml up -d --build
podman-compose -f compose.prod.yml ps
curl -fsS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8088/
curl -fsS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8088/api/v1/vehicules
```

Nginx sert le front et l’API sur `http://127.0.0.1:8088`. Le JAR contient le front publié. PostgreSQL conserve ses données dans un volume propre à cette pile. `HTTP_BIND` et `HTTP_PORT` règlent l’écoute de Nginx. Pour une exposition publique, prévoyez TLS et un contrôle d’accès en amont : l’API du TP est sans authentification.

### Exporter le contrat Java

Démarrez la nouvelle version du back, puis exécutez `pnpm run api:exporter` dans `front/` après installation des dépendances. La commande lit `/v3/api-docs.yaml` et génère les types utilisés par le client. `API_URL` permet de viser une autre instance. La suite d’intégration compare les routes générées aux contrôleurs.

### Reconstruire le front

Le front publié est déjà dans `src/main/resources/static/index.html`. Après une modification dans `front/` (Node 18+ et pnpm requis) :

```sh
cd front
pnpm install
pnpm run publier   # régénère le client depuis springdoc, vérifie les types, compile et installe le fichier
```

En développement, `pnpm dev` lance le front avec rechargement à chaud et redirige `/api` vers le back sur le port 3000.

### Configuration

| Variable | Valeur par défaut |
| --- | --- |
| `DB_PASSWORD` | Obligatoire |
| `DB_USER` | `location` |
| `DB_URL` | `jdbc:postgresql://localhost:5432/location` |
| `DB_PORT` | `5432` pour le port hôte publié par Compose |
| `PORT` | `3000` pour l’application |
| `LOCATION_ZONE` | `Europe/Paris` |
| `LOCATION_INTERVALLE` | `10s` entre deux vérifications des échéances |

Si `DB_PORT` change, alignez le port dans `DB_URL`. Pour arrêter PostgreSQL, utilisez `docker compose down`.

## Tests

```sh
./mvnw test -Dtest='*,!**/*IntegrationTest'   # tests unitaires, sans Docker
./mvnw verify                                   # toute la suite, avec PostgreSQL via Testcontainers (Docker requis)
```

`./mvnw verify` produit aussi le rapport de couverture JaCoCo dans `target/site/jacoco/index.html`.

L’intégration continue ([.github/workflows/ci.yml](.github/workflows/ci.yml)) lance `./mvnw verify` et vérifie les types du front à chaque push sur `main` et à chaque pull request. Le rapport de couverture est publié comme artefact `couverture-jacoco`.

| Type | Classes |
| --- | --- |
| Unitaires · métier | `EtapeValidationTest`, `ContratTest`, `ContratServiceTest`, `ClientServiceImplTest`, `ClientServiceValidantTest`, `VehiculeServiceImplTest`, `VehiculeServiceValidantTest`, `AnnulationSurPanneListenerTest`, `RecuperationsEnAttenteContratsTest`, `HorairesAgenceTest`, `VerificationEcheancesTest` |
| Unitaires · infrastructure | `ClientMapperTest`, `VehiculeMapperTest`, `ContratMapperTest` |
| Unitaires · interface REST | `ClientControllerTest`, `VehiculeControllerTest`, `ContratControllerTest` et `GestionErreursTest` |
| Intégration (Docker) | `LocationAutoIntegrationTest`, `DonneesDemoIntegrationTest` |
| Front | `pnpm run publier` compile le front contre le client généré depuis Springdoc |
