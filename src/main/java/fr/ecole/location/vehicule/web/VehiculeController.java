package fr.ecole.location.vehicule.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.vehicule.dto.NouveauVehicule;
import fr.ecole.location.vehicule.dto.VehiculeOutput;
import fr.ecole.location.vehicule.service.VehiculeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Les changements d'état (panne, remise en service) sont des {@code POST} d'actions :
 * ce sont des opérations métier avec des règles, pas la modification libre d'un champ.
 */
@RestController
@RequestMapping("/api/v1/vehicules")
public class VehiculeController {
    private final VehiculeService vehicules;

    public VehiculeController(VehiculeService vehicules) {
        this.vehicules = vehicules;
    }

    @Operation(operationId = "listerVehicules", summary = "Lister le parc (tri par marque, modèle, immatriculation)")
    @GetMapping
    public List<VehiculeOutput> lister() {
        return vehicules.lister().stream().map(VehiculeOutput::depuis).toList();
    }

    @Operation(operationId = "trouverVehicule", summary = "Lire un véhicule")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @GetMapping("/{id}")
    public VehiculeOutput trouver(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.trouver(id));
    }

    @Operation(operationId = "creerVehicule", summary = "Ajouter un véhicule au parc (état initial DISPONIBLE)")
    @ApiResponse(responseCode = "201", description = "Création", useReturnTypeSchema = true,
            headers = @Header(name = "Location", description = "URI de la ressource créée",
                    schema = @Schema(type = "string", format = "uri")))
    @ApiResponse(ref = "#/components/responses/Erreur400", responseCode = "400")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping
    public ResponseEntity<VehiculeOutput> creer(@Valid @RequestBody NouveauVehicule saisie) {
        VehiculeOutput cree = VehiculeOutput.depuis(vehicules.creer(saisie.versMetier()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @Operation(operationId = "declarerPanne", summary = "Déclarer une panne")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping("/{id}/panne")
    public VehiculeOutput declarerPanne(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.declarerPanne(id));
    }

    @Operation(operationId = "remettreEnService", summary = "Remettre un véhicule en service")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping("/{id}/remise-en-service")
    public VehiculeOutput remettreEnService(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.remettreEnService(id));
    }
}
