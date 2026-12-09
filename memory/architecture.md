# Architecture et décisions techniques

## Organisation du code

L’application est un monolithe Spring Boot rendu côté serveur avec Spring MVC et Thymeleaf. Le TP couvre une interface d’agence et une base relationnelle. Les services utilisent directement Spring Data JPA, ce qui garde les transactions et les parcours faciles à suivre avec peu de code de liaison.

- `client`, `vehicule` et `contrat` regroupent les couches de chaque fonctionnalité. `web` traite les requêtes MVC, `dto` porte les saisies, `service` orchestre les opérations, `model` contient les entités et `repository` accède aux données.
- `contrat.scheduling` déclenche le traitement des échéances. `config` configure l’horloge, le fuseau de l’agence et la planification. `demo` charge les données fictives avec le profil `demo`.
- `LocationAutoApplication` reste dans `fr.ecole.location` pour la découverte des composants et des entités. Les vues sont dans [templates](../src/main/resources/templates).

## Cohérence des données

PostgreSQL 17 porte les contraintes d’identité client, de permis et d’immatriculation, les clés étrangères, les contrôles d’état et de dates et l’index unique partiel des contrats actifs. Flyway applique le schéma versionné et Hibernate le valide au démarrage. [Migrations](../src/main/resources/db/migration)

L’interdiction du chevauchement passe par `ContratService.reserver`. La transaction verrouille la ligne du véhicule avant de lire les contrats et d’enregistrer la réservation. Les autres opérations qui touchent sa disponibilité prennent le même verrou. `VerificationEcheances` sélectionne les véhicules concernés sans verrou d’écriture. Le service vérifie de nouveau leur situation sous verrou avant toute transition. [Service de location](../src/main/java/fr/ecole/location/contrat/service/ContratService.java) · [Requête des échéances](../src/main/java/fr/ecole/location/contrat/repository/ContratRepository.java) · [Verrou du véhicule](../src/main/java/fr/ecole/location/vehicule/repository/VehiculeRepository.java)
