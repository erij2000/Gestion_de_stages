package tn.iit.stages.controller.web;

import jakarta.validation.Valid;
import java.security.Principal;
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
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.StatutReunion;
import tn.iit.stages.model.TypeObservation;
import tn.iit.stages.service.SuiviService;

@Controller
@RequestMapping("/encadrant")
public class EncadrantController {

    private final SuiviService suivi;

    @Autowired
    public EncadrantController(SuiviService suivi) {
        this.suivi = suivi;
    }

    @GetMapping
    public String stages(Principal principal, Model model) {
        model.addAttribute("stages", suivi.stagesEncadres(principal.getName()));
        return "encadrant/stages";
    }

    @GetMapping("/stages/{stageId}")
    public String detail(@PathVariable("stageId") Long stageId, Principal principal, Model model) {
        return pageDetail(stageId, principal, model);
    }

    @PostMapping("/stages/{stageId}/reunions")
    public String planifier(@PathVariable("stageId") Long stageId,
                            @Valid @ModelAttribute("reunion") Reunion reunion, BindingResult erreurs,
                            Principal principal, Model model, RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            return pageDetail(stageId, principal, model);
        }
        return executer(stageId, flash, "Réunion planifiée",
                () -> suivi.planifierReunion(stageId, principal.getName(), reunion));
    }

    @PostMapping("/stages/{stageId}/reunions/{reunionId}")
    public String cloturer(@PathVariable("stageId") Long stageId, @PathVariable("reunionId") Long reunionId,
                           @RequestParam(name = "statut") StatutReunion statut,
                           @RequestParam(name = "compteRendu", defaultValue = "") String compteRendu,
                           Principal principal, RedirectAttributes flash) {
        return executer(stageId, flash, "Réunion mise à jour",
                () -> suivi.cloturerReunion(stageId, reunionId, principal.getName(), statut, compteRendu));
    }

    @PostMapping("/stages/{stageId}/observations")
    public String observer(@PathVariable("stageId") Long stageId,
                           @Valid @ModelAttribute("observation") Observation observation, BindingResult erreurs,
                           Principal principal, Model model, RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            return pageDetail(stageId, principal, model);
        }
        return executer(stageId, flash, "Observation ajoutée",
                () -> suivi.ajouterObservation(stageId, principal.getName(), observation));
    }

    @PostMapping("/stages/{stageId}/etapes/{etapeId}/valider")
    public String valider(@PathVariable("stageId") Long stageId, @PathVariable("etapeId") Long etapeId,
                          Principal principal, RedirectAttributes flash) {
        return executer(stageId, flash, "Étape validée",
                () -> suivi.validerEtape(stageId, etapeId, principal.getName()));
    }

    /** Exécute l'action puis redirige (motif Post/Redirect/Get) avec un message de résultat. */
    private String executer(Long stageId, RedirectAttributes flash, String succes, Runnable action) {
        try {
            action.run();
            flash.addFlashAttribute("succes", succes);
        } catch (RegleMetierException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId;
    }

    private String pageDetail(Long stageId, Principal principal, Model model) {
        model.addAttribute("stage", suivi.stageEncadre(stageId, principal.getName()));
        model.addAttribute("types", TypeObservation.values());
        if (!model.containsAttribute("reunion")) {
            model.addAttribute("reunion", new Reunion());
        }
        if (!model.containsAttribute("observation")) {
            Observation observation = new Observation();
            observation.setType(TypeObservation.OBSERVATION);
            model.addAttribute("observation", observation);
        }
        return "encadrant/stage-detail";
    }
}
