# Développement et vérification

## Lancement local

Le projet requiert un JDK 21. Le wrapper `./mvnw` fournit Maven. PostgreSQL est disponible via Docker Compose. Les commandes et les variables de connexion se trouvent dans le [README](../README.md#démarrage-et-démonstration) et la [configuration de Spring Boot](../src/main/resources/application.yml). Définissez `DB_PASSWORD` dans l’environnement ou dans le fichier local `.env`, que Compose et Spring Boot lisent depuis la racine. `DB_PORT` règle le port publié par Compose et celui de l’URL JDBC par défaut.

Le profil `demo` ajoute trois clients, quatre véhicules et six contrats fictifs au premier chargement. Son SQL utilise le premier numéro de permis fictif comme repère et insère le jeu en une instruction atomique. Un redémarrage conserve les contrats modifiés. Les échéances sont calculées au moment du premier chargement. Pour rejouer un scénario avec de nouvelles dates, utilisez une base de développement dédiée. [Jeu de démonstration](../src/main/resources/demo/donnees.sql)

## Vérification d’un changement

- `./mvnw clean verify` lance la suite sur PostgreSQL avec Testcontainers. Docker doit être disponible.
- `./mvnw test -Dtest='*,!**/*IntegrationTest'` lance les tests unitaires sans conteneur. Le rapport JaCoCo produit par `verify` agrège les tests unitaires et d’intégration dans `target/site/jacoco/index.html`.
- La suite vérifie les formulaires MVC, les doublons, les créneaux contigus, les tentatives concurrentes de réserver un véhicule, les retards, les annulations et la récupération après panne.
- Les tests pilotent une `Clock` pour avancer jusqu’aux échéances. La tâche réelle est désactivée dans cette suite, qui exerce le service et la sélection des échéances de façon déterministe.
- Les tests de frontière distinguent le retour enregistré exactement au départ suivant et le passage de la tâche à la même échéance quand le véhicule est encore absent. Ils vérifient également qu’un second passage conserve l’heure d’annulation.
- Pour une vérification manuelle, le profil `demo` propose un départ immédiat, un véhicule déjà en retard et un couple de réservations à échéances rapprochées. En configuration standard, `LOCATION_INTERVALLE` vaut `10s` et règle le délai après chaque vérification.

[Suite d’intégration](../src/test/java/fr/ecole/location/LocationAutoIntegrationTest.java) · [Configuration des horaires](../src/main/java/fr/ecole/location/config/ConfigurationHoraires.java)
