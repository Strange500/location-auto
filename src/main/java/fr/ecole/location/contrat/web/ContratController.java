package fr.ecole.location.contrat.web;

import fr.ecole.location.client.service.ClientService;
import fr.ecole.location.commun.RegleMetierException;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.contrat.service.HorairesAgence;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.service.VehiculeService;
import jakarta.validation.Valid;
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
@RequestMapping("/contrats")
public class ContratController {
    private final ContratService contrats;
    private final ClientService clients;
    private final VehiculeService vehicules;
    private final HorairesAgence horaires;

    public ContratController(ContratService contrats, ClientService clients,
                             VehiculeService vehicules, HorairesAgence horaires) {
        this.contrats = contrats;
        this.clients = clients;
        this.vehicules = vehicules;
        this.horaires = horaires;
    }

    @GetMapping
    String page(Model model) {
        model.addAttribute("formulaire", new NouvelleReservation(null, null, null, null));
        return afficher(model);
    }

    @PostMapping
    String reserver(@Valid @ModelAttribute("formulaire") NouvelleReservation formulaire,
                    BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return afficher(model);
        }
        try {
            contrats.reserver(formulaire);
        } catch (RegleMetierException exception) {
            erreurs.reject("contrat.reservation", exception.getMessage());
            return afficher(model);
        }
        redirection.addFlashAttribute("succes", "Réservation créée.");
        return "redirect:/contrats";
    }

    @PostMapping("/{id}/depart")
    String depart(@PathVariable Long id, RedirectAttributes redirection) {
        return appliquer(() -> contrats.remettre(id), "Départ enregistré.", redirection);
    }

    @PostMapping("/{id}/retour")
    String retour(@PathVariable Long id, RedirectAttributes redirection) {
        return appliquer(() -> contrats.enregistrerRetour(id), "Retour enregistré.", redirection);
    }

    @PostMapping("/{id}/recuperation")
    String recuperation(@PathVariable Long id, RedirectAttributes redirection) {
        return appliquer(() -> contrats.enregistrerRecuperation(id), "Récupération enregistrée.", redirection);
    }

    private String afficher(Model model) {
        model.addAttribute("contrats", contrats.lister());
        model.addAttribute("clients", clients.lister());
        model.addAttribute("vehicules", vehicules.lister().stream()
                .filter(vehicule -> vehicule.getEtat() != EtatVehicule.EN_PANNE)
                .toList());
        model.addAttribute("horaires", horaires);
        model.addAttribute("maintenant", horaires.maintenant());
        return "contrats";
    }

    private String appliquer(Runnable action, String succes, RedirectAttributes redirection) {
        try {
            action.run();
            redirection.addFlashAttribute("succes", succes);
        } catch (RegleMetierException exception) {
            redirection.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/contrats";
    }
}
