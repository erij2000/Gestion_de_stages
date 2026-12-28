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
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.service.EnseignantService;

@Controller
@RequestMapping("/admin/enseignants")
public class AdminEnseignantController {

    private static final String LISTE = "redirect:/admin/enseignants";
    private static final String FORMULAIRE = "admin/enseignant-form";

    private final EnseignantService enseignants;

    @Autowired
    public AdminEnseignantController(EnseignantService enseignants) {
        this.enseignants = enseignants;
    }

    @GetMapping
    public String liste(@RequestParam(name = "motCle", defaultValue = "") String motCle,
                        @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("resultats", enseignants.chercher(motCle, page));
        model.addAttribute("motCle", motCle);
        return "admin/enseignants";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("enseignant", new Enseignant());
        return FORMULAIRE;
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("enseignant") Enseignant enseignant, BindingResult erreurs,
                        RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            enseignants.creer(enseignant);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Enseignant ajouté");
        return LISTE;
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("enseignant", enseignants.trouver(id));
        model.addAttribute("idModifie", id);
        return FORMULAIRE;
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable("id") Long id,
                              @Valid @ModelAttribute("enseignant") Enseignant enseignant,
                              BindingResult erreurs, Model model, RedirectAttributes flash) {
        model.addAttribute("idModifie", id);
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            enseignants.modifier(id, enseignant);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Enseignant modifié");
        return LISTE;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes flash) {
        try {
            enseignants.supprimer(id);
            flash.addFlashAttribute("succes", "Enseignant supprimé");
        } catch (RegleMetierException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
        return LISTE;
    }
}
