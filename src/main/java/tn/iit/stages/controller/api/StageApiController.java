package tn.iit.stages.controller.api;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.StageDto;
import tn.iit.stages.service.StageService;

/** Consultation des stages et des statistiques, réservée à l'administrateur. */
@RestController
@RequestMapping("/api")
public class StageApiController {

    private final StageService stages;

    @Autowired
    public StageApiController(StageService stages) {
        this.stages = stages;
    }

    @GetMapping("/stages")
    public List<StageDto> lister() {
        return stages.lister().stream().map(StageDto::depuis).toList();
    }

    @GetMapping("/stages/{id}")
    public StageDto trouver(@PathVariable("id") Long id) {
        return StageDto.depuis(stages.trouver(id));
    }

    @GetMapping("/statistiques")
    public Map<String, Object> statistiques() {
        return stages.statistiques();
    }
}
