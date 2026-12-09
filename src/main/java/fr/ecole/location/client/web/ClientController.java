package fr.ecole.location.client.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.client.dto.ClientOutput;
import fr.ecole.location.client.dto.NouveauClient;
import fr.ecole.location.client.service.ClientService;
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

    @GetMapping
    public List<ClientOutput> lister() {
        return clients.lister().stream().map(ClientOutput::depuis).toList();
    }

    @GetMapping("/{id}")
    public ClientOutput trouver(@PathVariable Long id) {
        return ClientOutput.depuis(clients.trouver(id));
    }

    @PostMapping
    public ResponseEntity<ClientOutput> creer(@Valid @RequestBody NouveauClient saisie) {
        ClientOutput cree = ClientOutput.depuis(clients.creer(saisie.versMetier()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }
}
