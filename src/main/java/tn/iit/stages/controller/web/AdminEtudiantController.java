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
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EtudiantService;

@Controller
@RequestMapping("/admin/etudiants")
public class AdminEtudiantController {

    private static final String LISTE = "redirect:/admin/etudiants";
    private static final String FORMULAIRE = "admin/etudiant-form";

    private final EtudiantService etudiants;
    private final EnseignantService enseignants;

    @Autowired
    public AdminEtudiantController(EtudiantService etudiants, EnseignantService enseignants) {
        this.etudiants = etudiants;
        this.enseignants = enseignants;
    }

    @GetMapping
    public String liste(@RequestParam(name = "motCle", defaultValue = "") String motCle,
                        @RequestParam(name = "sansEncadrant", defaultValue = "false") boolean sansEncadrant,
                        @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("resultats", etudiants.chercher(motCle, sansEncadrant, page));
        model.addAttribute("enseignants", enseignants.lister());
        model.addAttribute("motCle", motCle);
        model.addAttribute("sansEncadrant", sansEncadrant);
        return "admin/etudiants";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("etudiant", new Etudiant());
        return FORMULAIRE;
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("etudiant") Etudiant etudiant, BindingResult erreurs,
                        RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            etudiants.creer(etudiant);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Étudiant ajouté");
        return LISTE;
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("etudiant", etudiants.trouver(id));
        model.addAttribute("idModifie", id);
        return FORMULAIRE;
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("etudiant") Etudiant etudiant,
                              BindingResult erreurs, Model model, RedirectAttributes flash) {
        model.addAttribute("idModifie", id);
        if (erreurs.hasErrors()) {
            return FORMULAIRE;
        }
        try {
            etudiants.modifier(id, etudiant);
        } catch (RegleMetierException e) {
            erreurs.reject("metier", e.getMessage());
            return FORMULAIRE;
        }
        flash.addFlashAttribute("succes", "Étudiant modifié");
        return LISTE;
    }

    @PostMapping("/{id}/encadrant")
    public String affecter(@PathVariable("id") Long id,
                           @RequestParam(name = "enseignantId", required = false) Long enseignantId,
                           RedirectAttributes flash) {
        etudiants.affecterEncadrant(id, enseignantId);
        flash.addFlashAttribute("succes", enseignantId == null ? "Encadrant retiré" : "Encadrant affecté");
        return LISTE;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes flash) {
        try {
            etudiants.supprimer(id);
            flash.addFlashAttribute("succes", "Étudiant supprimé");
        } catch (RegleMetierException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
        return LISTE;
    }
}
