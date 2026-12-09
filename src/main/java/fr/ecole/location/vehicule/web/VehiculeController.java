package fr.ecole.location.vehicule.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.vehicule.dto.NouveauVehicule;
import fr.ecole.location.vehicule.dto.VehiculeOutput;
import fr.ecole.location.vehicule.service.VehiculeService;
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

    @GetMapping
    public List<VehiculeOutput> lister() {
        return vehicules.lister().stream().map(VehiculeOutput::depuis).toList();
    }

    @GetMapping("/{id}")
    public VehiculeOutput trouver(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.trouver(id));
    }

    @PostMapping
    public ResponseEntity<VehiculeOutput> creer(@Valid @RequestBody NouveauVehicule saisie) {
        VehiculeOutput cree = VehiculeOutput.depuis(vehicules.creer(saisie.versMetier()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PostMapping("/{id}/panne")
    public VehiculeOutput declarerPanne(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.declarerPanne(id));
    }

    @PostMapping("/{id}/remise-en-service")
    public VehiculeOutput remettreEnService(@PathVariable Long id) {
        return VehiculeOutput.depuis(vehicules.remettreEnService(id));
    }
}
