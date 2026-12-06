package fr.ecole.location;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class AccueilController {
    @GetMapping("/")
    String accueil() {
        return "redirect:/contrats";
    }
}
