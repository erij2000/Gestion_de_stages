package tn.iit.stages.controller.api;

import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.ProfilDto;
import tn.iit.stages.service.EtudiantService;

/** Profil de l'étudiant connecté. */
@RestController
@RequestMapping("/api/mon-profil")
public class ProfilApiController {

    private final EtudiantService etudiants;

    @Autowired
    public ProfilApiController(EtudiantService etudiants) {
        this.etudiants = etudiants;
    }

    @GetMapping
    public ProfilDto consulter(Principal principal) {
        return ProfilDto.depuis(etudiants.trouverParEmail(principal.getName()));
    }
}
