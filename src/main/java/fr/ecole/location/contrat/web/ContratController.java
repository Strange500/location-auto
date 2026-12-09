package fr.ecole.location.contrat.web;

import java.net.URI;
import java.util.List;

import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.dto.ContratOutput;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.service.ContratService;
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

    @GetMapping
    public List<ContratOutput> lister() {
        return contrats.lister().stream().map(this::versOutput).toList();
    }

    @GetMapping("/{id}")
    public ContratOutput trouver(@PathVariable Long id) {
        return versOutput(contrats.trouver(id));
    }

    @PostMapping
    public ResponseEntity<ContratOutput> reserver(@Valid @RequestBody NouvelleReservation saisie) {
        ContratOutput cree = versOutput(contrats.reserver(saisie.clientId(), saisie.vehiculeId(),
                saisie.debut().toInstant(), saisie.fin().toInstant()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PostMapping("/{id}/depart")
    public ContratOutput remettreLesCles(@PathVariable Long id) {
        return versOutput(contrats.remettre(id));
    }

    @PostMapping("/{id}/retour")
    public ContratOutput enregistrerRetour(@PathVariable Long id) {
        return versOutput(contrats.enregistrerRetour(id));
    }

    @PostMapping("/{id}/recuperation")
    public ContratOutput enregistrerRecuperation(@PathVariable Long id) {
        return versOutput(contrats.enregistrerRecuperation(id));
    }

    private ContratOutput versOutput(Contrat contrat) {
        return ContratOutput.depuis(contrat, horaires);
    }
}
