package fr.ecole.location.contrat.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.dto.ContratOutput;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.service.ContratService;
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
 * Le départ, le retour et la récupération sont des {@code POST} d'actions :
 * ce sont des opérations métier avec des règles, pas la modification libre du statut.
 */
@RestController
@RequestMapping("/api/v1/contrats")
public class ContratController {
    private final ContratService contrats;
    private final HorairesAgence horaires;

    public ContratController(ContratService contrats, HorairesAgence horaires) {
        this.contrats = contrats;
        this.horaires = horaires;
    }

    @Operation(operationId = "listerContrats", summary = "Lister les contrats (du plus récent au plus ancien départ prévu)")
    @GetMapping
    public List<ContratOutput> lister() {
        return contrats.lister().stream().map(this::versOutput).toList();
    }

    @Operation(operationId = "trouverContrat", summary = "Lire un contrat")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @GetMapping("/{id}")
    public ContratOutput trouver(@PathVariable Long id) {
        return versOutput(contrats.trouver(id));
    }

    @Operation(operationId = "reserver", summary = "Réserver un créneau (contrat EN_ATTENTE)")
    @ApiResponse(responseCode = "201", description = "Création", useReturnTypeSchema = true,
            headers = @Header(name = "Location", description = "URI de la ressource créée",
                    schema = @Schema(type = "string", format = "uri")))
    @ApiResponse(ref = "#/components/responses/Erreur400", responseCode = "400")
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping
    public ResponseEntity<ContratOutput> reserver(@Valid @RequestBody NouvelleReservation saisie) {
        ContratOutput cree = versOutput(contrats.reserver(saisie.clientId(), saisie.vehiculeId(),
                saisie.debut().toInstant(), saisie.fin().toInstant()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @Operation(operationId = "remettreLesCles", summary = "Remettre les clés (EN_ATTENTE → EN_COURS)")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping("/{id}/depart")
    public ContratOutput remettreLesCles(@PathVariable Long id) {
        return versOutput(contrats.remettre(id));
    }

    @Operation(operationId = "enregistrerRetour", summary = "Enregistrer le retour (EN_COURS ou EN_RETARD → TERMINE)")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping("/{id}/retour")
    public ContratOutput enregistrerRetour(@PathVariable Long id) {
        return versOutput(contrats.enregistrerRetour(id));
    }

    @Operation(operationId = "enregistrerRecuperation", summary = "Enregistrer la récupération d'un véhicule après une panne en cours de location")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping("/{id}/recuperation")
    public ContratOutput enregistrerRecuperation(@PathVariable Long id) {
        return versOutput(contrats.enregistrerRecuperation(id));
    }

    private ContratOutput versOutput(Contrat contrat) {
        return ContratOutput.depuis(contrat, horaires);
    }
}
