# Développement et vérification

## Lancement local

Le projet requiert un JDK 21. Le wrapper `./mvnw` fournit Maven. PostgreSQL est disponible via Docker Compose. Les commandes et les variables de connexion se trouvent dans le [README](../README.md#démarrage-et-démonstration) et la [configuration de Spring Boot](../src/main/resources/application.yml). `DB_PASSWORD` doit être défini dans l’environnement local.

Le profil `demo` ajoute trois clients, quatre véhicules et six contrats fictifs au premier chargement. Son SQL utilise le premier numéro de permis fictif comme repère et insère le jeu en une instruction atomique. Un redémarrage conserve les contrats modifiés. Les échéances sont calculées au moment du premier chargement. Pour rejouer un scénario avec de nouvelles dates, utilisez une base de développement dédiée. [Jeu de démonstration](../src/main/resources/demo/donnees.sql)

## Vérification d’un changement

- `./mvnw clean verify` lance la suite sur PostgreSQL avec Testcontainers. Docker doit être disponible.
- La suite vérifie les formulaires MVC, les doublons, les créneaux contigus, les tentatives concurrentes de réserver un véhicule, les retards, les annulations et la récupération après panne.
- Les tests pilotent une `Clock` pour avancer jusqu’aux échéances. La tâche réelle est désactivée dans cette suite, qui exerce le service et la sélection des échéances de façon déterministe.
- Pour une vérification manuelle, le profil `demo` propose un départ immédiat, un véhicule déjà en retard et un couple de réservations à échéances rapprochées. En configuration standard, `LOCATION_INTERVALLE` vaut `10s` et règle le délai après chaque vérification.

[Suite d’intégration](../src/test/java/fr/ecole/location/LocationAutoIntegrationTest.java) · [Configuration des horaires](../src/main/java/fr/ecole/location/config/ConfigurationHoraires.java)
