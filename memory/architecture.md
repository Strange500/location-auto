# Architecture et décisions techniques

## Organisation du code

L’application est un monolithe Spring Boot qui expose une API REST sous `/api/v1`, documentée par Springdoc depuis les contrôleurs et DTO. Un front React séparé, compilé en un seul fichier, est servi comme page d’accueil par la même application. Il ne communique qu’avec l’API.

- `client`, `vehicule` et `contrat` regroupent les couches de chaque fonctionnalité : `web` (contrôleurs REST), `dto` (entrées validées et sorties), `service` (métier), `model` (modèle métier sans JPA) et `infrastructure` (entités JPA, repositories Spring Data, mappers et services d’accès BDD).
- `contrat.listener` contient l’écouteur de l’événement de panne. `contrat.scheduling` déclenche le traitement des échéances.
- `commun` contient `HorairesAgence` (horloge et fuseau), `commun.validation` la base de la chaîne de responsabilité (`EtapeValidation`), `commun.exception` les exceptions métier et `commun.web` la traduction des erreurs (`GestionErreurs`, `Erreur`). `config` configure l’horloge, le fuseau et la planification. `demo` charge les données fictives avec le profil `demo`.
- `LocationAutoApplication` reste dans `fr.ecole.location` pour la découverte des composants et des entités. Le front publié est [static/index.html](../src/main/resources/static/index.html), ses sources sont dans [front](../front).

## Patterns retenus

- **Chaîne de responsabilité** : chaque règle de validation est une `EtapeValidation` (`client.service.validation`, `vehicule.service.validation`, `contrat.service.validation`). Les chaînes sont construites une fois dans le constructeur du service. La réservation garde la vérification « fin après début » avant le verrou, puis déroule créneau non passé → véhicule hors panne → véhicule rendu → absence de chevauchement.

- **Décorateur** : `ClientServiceValidant` et `VehiculeServiceValidant` (`@Primary`) enveloppent l’implémentation de base (injectée par `@Qualifier`) et vérifient l’unicité dans la même transaction.
- **Observer** : `VehiculeServiceImpl.declarerPanne` publie `VehiculeEnPanneEvent`. `AnnulationSurPanneListener` est synchrone et exige une transaction existante (`Propagation.MANDATORY`) : panne et annulations sont atomiques.
- **Inversion de dépendance** : `RecuperationsEnAttente` est déclarée dans `vehicule.service` et implémentée par `contrat.service.RecuperationsEnAttenteContrats`. Aucun code de `vehicule` n’importe `contrat`.
- **Mapper et DTO** : entité ↔ métier dans `infrastructure`, métier → DTO de sortie dans les contrôleurs.
- **OpenAPI** : `ConfigurationOpenApi` active `ModelResolver.enumsAsRef` pour nommer les énumérations sans annoter le modèle, et ajoute le schéma `Erreur` par un `OpenApiCustomizer` (dans le bean `OpenAPI`, sa Map faisait échouer la copie JSON de springdoc).

## Cohérence des données

PostgreSQL 17 porte les contraintes d’identité client, de permis et d’immatriculation, les clés étrangères, les contrôles d’état et de dates et l’index unique partiel des contrats actifs. Flyway applique le schéma versionné et Hibernate le valide au démarrage. [Migrations](../src/main/resources/db/migration)

Depuis la séparation métier / entités, rien n’est enregistré automatiquement : chaque opération appelle `enregistrer` sur le service d’accès BDD après ses transitions. Les relations de `ContratEntity` sont paresseuses et `open-in-view` est désactivé : les conversions vers le métier se font dans les services d’accès BDD, qui sont transactionnels.

L’interdiction du chevauchement passe par `ContratService.reserver`. La transaction verrouille la ligne du véhicule avant de lire les contrats et d’enregistrer la réservation. Les autres opérations qui touchent sa disponibilité prennent le même verrou, y compris la panne et la remise en service dans `VehiculeServiceImpl`. `VerificationEcheances` sélectionne les véhicules concernés sans verrou d’écriture, et le service vérifie de nouveau leur situation sous verrou avant toute transition. [Service des contrats](../src/main/java/fr/ecole/location/contrat/service/ContratService.java) · [Service des véhicules](../src/main/java/fr/ecole/location/vehicule/service/VehiculeServiceImpl.java) · [Accès aux contrats](../src/main/java/fr/ecole/location/contrat/infrastructure/ContratsBdd.java)
