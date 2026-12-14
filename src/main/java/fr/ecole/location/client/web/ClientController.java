package fr.ecole.location.client.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.client.dto.ClientOutput;
import fr.ecole.location.client.dto.NouveauClient;
import fr.ecole.location.client.service.ClientService;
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

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {
    private final ClientService clients;

    public ClientController(ClientService clients) {
        this.clients = clients;
    }

    @Operation(operationId = "listerClients", summary = "Lister les clients (tri par nom puis prénom)")
    @GetMapping
    public List<ClientOutput> lister() {
        return clients.lister().stream().map(ClientOutput::depuis).toList();
    }

    @Operation(operationId = "trouverClient", summary = "Lire un client")
    @ApiResponse(responseCode = "200", description = "Succès", useReturnTypeSchema = true)
    @ApiResponse(ref = "#/components/responses/Erreur404", responseCode = "404")
    @GetMapping("/{id}")
    public ClientOutput trouver(@PathVariable Long id) {
        return ClientOutput.depuis(clients.trouver(id));
    }

    @Operation(operationId = "creerClient", summary = "Créer un client")
    @ApiResponse(responseCode = "201", description = "Création", useReturnTypeSchema = true,
            headers = @Header(name = "Location", description = "URI de la ressource créée",
                    schema = @Schema(type = "string", format = "uri")))
    @ApiResponse(ref = "#/components/responses/Erreur400", responseCode = "400")
    @ApiResponse(ref = "#/components/responses/Erreur409", responseCode = "409")
    @PostMapping
    public ResponseEntity<ClientOutput> creer(@Valid @RequestBody NouveauClient saisie) {
        ClientOutput cree = ClientOutput.depuis(clients.creer(saisie.versMetier()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }
}
