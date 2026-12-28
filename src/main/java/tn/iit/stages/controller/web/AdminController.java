package tn.iit.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import tn.iit.stages.service.StageService;

@Controller
public class AdminController {

    private final StageService stages;

    @Autowired
    public AdminController(StageService stages) {
        this.stages = stages;
    }

    @GetMapping("/admin")
    public String tableauDeBord(Model model) {
        model.addAllAttributes(stages.statistiques());
        return "admin/tableau-de-bord";
    }
}
