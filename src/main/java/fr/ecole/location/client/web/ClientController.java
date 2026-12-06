package fr.ecole.location.client.web;

import fr.ecole.location.client.dto.NouveauClient;
import fr.ecole.location.client.service.ClientService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/clients")
public class ClientController {
    private final ClientService clients;

    public ClientController(ClientService clients) {
        this.clients = clients;
    }

    @GetMapping
    String page(Model model) {
        model.addAttribute("formulaire", new NouveauClient(null, null, null, null, null));
        return afficher(model);
    }

    @PostMapping
    String ajouter(@Valid @ModelAttribute("formulaire") NouveauClient formulaire,
                   BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return afficher(model);
        }
        try {
            clients.creer(formulaire);
        } catch (DataIntegrityViolationException exception) {
            erreurs.reject("client.doublon", "Ce numéro de permis ou cette identité existe déjà.");
            return afficher(model);
        }
        redirection.addFlashAttribute("succes", "Client ajouté.");
        return "redirect:/clients";
    }

    private String afficher(Model model) {
        model.addAttribute("clients", clients.lister());
        return "clients";
    }
}
