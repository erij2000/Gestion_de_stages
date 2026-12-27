package tn.iit.stages.controller.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccueilController {

    /** Oriente chaque utilisateur vers l'espace de son rôle. */
    @GetMapping("/")
    public String accueil(Authentication authentification) {
        for (GrantedAuthority role : authentification.getAuthorities()) {
            switch (role.getAuthority()) {
                case "ROLE_ADMIN":
                    return "redirect:/admin";
                case "ROLE_ENSEIGNANT":
                    return "redirect:/encadrant";
                case "ROLE_ETUDIANT":
                    return "redirect:/etudiant/index.html";
                default:
                    break;
            }
        }
        return "redirect:/connexion";
    }

    @GetMapping("/connexion")
    public String connexion() {
        return "connexion";
    }
}
