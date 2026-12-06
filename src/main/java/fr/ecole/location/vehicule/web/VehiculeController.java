package fr.ecole.location.vehicule.web;

import fr.ecole.location.commun.RegleMetierException;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.vehicule.dto.NouveauVehicule;
import fr.ecole.location.vehicule.service.VehiculeService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vehicules")
public class VehiculeController {
    private final VehiculeService vehicules;
    private final ContratService contrats;

    public VehiculeController(VehiculeService vehicules, ContratService contrats) {
        this.vehicules = vehicules;
        this.contrats = contrats;
    }

    @GetMapping
    String page(Model model) {
        model.addAttribute("formulaire", new NouveauVehicule(null, null, null, null, null, null));
        return afficher(model);
    }

    @PostMapping
    String ajouter(@Valid @ModelAttribute("formulaire") NouveauVehicule formulaire,
                   BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return afficher(model);
        }
        try {
            vehicules.creer(formulaire);
        } catch (DataIntegrityViolationException exception) {
            erreurs.rejectValue("immatriculation", "vehicule.doublon", "Cette immatriculation existe déjà.");
            return afficher(model);
        }
        redirection.addFlashAttribute("succes", "Véhicule ajouté.");
        return "redirect:/vehicules";
    }

    @PostMapping("/{id}/panne")
    String panne(@PathVariable Long id, RedirectAttributes redirection) {
        return modifierEtat(() -> contrats.declarerPanne(id),
                "Panne déclarée. Les contrats concernés ont été annulés.", redirection);
    }

    @PostMapping("/{id}/remise-en-service")
    String remiseEnService(@PathVariable Long id, RedirectAttributes redirection) {
        return modifierEtat(() -> contrats.remettreEnService(id),
                "Véhicule remis en service.", redirection);
    }

    private String afficher(Model model) {
        model.addAttribute("vehicules", vehicules.lister());
        return "vehicules";
    }

    private String modifierEtat(Runnable action, String succes, RedirectAttributes redirection) {
        try {
            action.run();
            redirection.addFlashAttribute("succes", succes);
        } catch (RegleMetierException exception) {
            redirection.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/vehicules";
    }
}
