package tn.iit.stages.controller.api;

import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.StageDto;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

/** API de l'espace étudiant (interface CSR). */
@RestController
@RequestMapping("/api/mon-stage")
public class MonStageApiController {

    private final StageService stages;
    private final SuiviService suivi;

    @Autowired
    public MonStageApiController(StageService stages, SuiviService suivi) {
        this.stages = stages;
        this.suivi = suivi;
    }

    @GetMapping
    public StageDto consulter(Principal principal) {
        return StageDto.depuis(suivi.stageDeLEtudiant(principal.getName()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StageDto creer(@Valid @RequestBody Stage stage,
                          @RequestParam(name = "entrepriseId", required = false) Long entrepriseId,
                          Principal principal) {
        return StageDto.depuis(stages.creer(principal.getName(), stage, entrepriseId));
    }

    @PutMapping
    public StageDto modifier(@Valid @RequestBody Stage stage,
                             @RequestParam(name = "entrepriseId", required = false) Long entrepriseId,
                             Principal principal) {
        return StageDto.depuis(stages.modifier(principal.getName(), stage, entrepriseId));
    }

    @PostMapping("/avancements")
    @ResponseStatus(HttpStatus.CREATED)
    public Avancement declarer(@Valid @RequestBody Avancement avancement, Principal principal) {
        return suivi.declarerAvancement(principal.getName(), avancement);
    }

    @PostMapping("/livrables")
    @ResponseStatus(HttpStatus.CREATED)
    public Livrable deposer(@Valid @RequestBody Livrable livrable, Principal principal) {
        return suivi.deposerLivrable(principal.getName(), livrable);
    }

    @DeleteMapping("/livrables/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id, Principal principal) {
        suivi.supprimerLivrable(principal.getName(), id);
    }
}
