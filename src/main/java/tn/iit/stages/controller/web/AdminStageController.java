package tn.iit.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.service.StageService;

/** Consultation des stages saisis par les étudiants. */
@Controller
@RequestMapping("/admin/stages")
public class AdminStageController {

    private static final String LISTE = "redirect:/admin/stages";

    private final StageService stages;

    @Autowired
    public AdminStageController(StageService stages) {
        this.stages = stages;
    }

    @GetMapping
    public String liste(@RequestParam(name = "motCle", defaultValue = "") String motCle,
                        @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("resultats", stages.chercher(motCle, page));
        model.addAttribute("motCle", motCle);
        return "admin/stages";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("stage", stages.trouver(id));
        return "admin/stage-detail";
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable("id") Long id, RedirectAttributes flash) {
        try {
            stages.annuler(id);
            flash.addFlashAttribute("succes", "Stage annulé");
        } catch (RegleMetierException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes flash) {
        stages.supprimer(id);
        flash.addFlashAttribute("succes", "Stage supprimé");
        return LISTE;
    }
}
