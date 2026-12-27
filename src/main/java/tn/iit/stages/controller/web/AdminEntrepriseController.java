package tn.iit.stages.controller.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.service.EntrepriseService;

@Controller
@RequestMapping("/admin/entreprises")
public class AdminEntrepriseController {

    private static final String LISTE = "redirect:/admin/entreprises";
    private static final String FORMULAIRE = "admin/entreprise-form";

    private final EntrepriseService entreprises;

    @Autowired
    public AdminEntrepriseController(EntrepriseService entreprises) {
        this.entreprises = entreprises;
    }

    @GetMapping
    public String liste(@RequestParam(name = "motCle", defaultValue = "") String motCle,
                        @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("resultats", entreprises.chercher(motCle, page));
        model.addAttribute("motCle", motCle);
        return "admin/entreprises";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("entreprise", new Entreprise());
        return FORMULAIRE;
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("entreprise") Entreprise entreprise, BindingResult erreurs,
                        RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            entreprises.creer(entreprise);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Entreprise ajoutée");
        return LISTE;
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entreprise", entreprises.trouver(id));
        model.addAttribute("idModifie", id);
        return FORMULAIRE;
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable("id") Long id,
                              @Valid @ModelAttribute("entreprise") Entreprise entreprise,
                              BindingResult erreurs, Model model, RedirectAttributes flash) {
        model.addAttribute("idModifie", id);
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            entreprises.modifier(id, entreprise);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Entreprise modifiée");
        return LISTE;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes flash) {
        try {
            entreprises.supprimer(id);
            flash.addFlashAttribute("succes", "Entreprise supprimée");
        } catch (RegleMetierException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
        return LISTE;
    }
}
