package tn.iit.stages.controller.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.service.EntrepriseService;

@RestController
@RequestMapping("/api/entreprises")
public class EntrepriseApiController {

    private final EntrepriseService entreprises;

    @Autowired
    public EntrepriseApiController(EntrepriseService entreprises) {
        this.entreprises = entreprises;
    }

    @GetMapping
    public List<Entreprise> lister() {
        return entreprises.lister();
    }

    @GetMapping("/{id}")
    public Entreprise trouver(@PathVariable("id") Long id) {
        return entreprises.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Entreprise creer(@Valid @RequestBody Entreprise entreprise) {
        return entreprises.creer(entreprise);
    }

    @PutMapping("/{id}")
    public Entreprise modifier(@PathVariable("id") Long id, @Valid @RequestBody Entreprise entreprise) {
        return entreprises.modifier(id, entreprise);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id) {
        entreprises.supprimer(id);
    }
}
