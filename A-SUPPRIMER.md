# Fichiers à supprimer dans le dépôt

Ces fichiers ont été déplacés ou remplacés par les corrections. Supprimez-les avant de compiler, sinon ils créent des doublons de classes ou réintroduisent Thymeleaf.

```sh
git rm src/main/java/fr/ecole/location/client/repository/ClientRepository.java \
       src/main/java/fr/ecole/location/vehicule/repository/VehiculeRepository.java \
       src/main/java/fr/ecole/location/contrat/repository/ContratRepository.java \
       src/main/java/fr/ecole/location/commun/RegleMetierException.java \
       src/main/java/fr/ecole/location/contrat/service/HorairesAgence.java \
       src/main/java/fr/ecole/location/web/AccueilController.java \
       src/main/resources/templates/fragments.html \
       src/main/resources/templates/clients.html \
       src/main/resources/templates/vehicules.html \
       src/main/resources/templates/contrats.html \
       src/main/resources/static/css/application.css \
       src/test/java/fr/ecole/location/contrat/service/HorairesAgenceTest.java
```

| Ancien fichier | Remplacé par |
| --- | --- |
| `client/repository/ClientRepository.java` | `client/infrastructure/ClientRepository.java` (+ `ClientEntity`, `ClientMapper`, `ClientsBdd`) |
| `vehicule/repository/VehiculeRepository.java` | `vehicule/infrastructure/VehiculeRepository.java` (+ `VehiculeEntity`, `VehiculeMapper`, `VehiculesBdd`) |
| `contrat/repository/ContratRepository.java` | `contrat/infrastructure/ContratRepository.java` (+ `ContratEntity`, `ContratMapper`, `ContratsBdd`) |
| `commun/RegleMetierException.java` | `commun/exception/` (4 exceptions) |
| `contrat/service/HorairesAgence.java` | `commun/HorairesAgence.java` |
| `web/AccueilController.java` et `templates/` | Front React publié dans `static/index.html` |
| `contrat/service/HorairesAgenceTest.java` | `commun/HorairesAgenceTest.java` |

Fichiers inchangés, à garder tels quels : `compose.yml`, `mvnw`, `mvnw.cmd`, `LocationAutoApplication.java`, `config/ConfigurationHoraires.java`, `demo/DonneesDemo.java`, `application.yml`, `V1__schema_initial.sql`, `demo/donnees.sql`, `memory/README.md`, `DonneesDemoIntegrationTest.java`, `EtatVehicule.java`, `MotifAnnulation.java`.
