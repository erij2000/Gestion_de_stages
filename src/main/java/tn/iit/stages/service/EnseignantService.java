package tn.iit.stages.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;

@Service
@Transactional
public class EnseignantService {

    private static final int TAILLE_PAGE = 5;

    private final EnseignantRepository enseignants;
    private final EtudiantRepository etudiants;
    private final CompteService comptes;

    @Autowired
    public EnseignantService(EnseignantRepository enseignants, EtudiantRepository etudiants,
                             CompteService comptes) {
        this.enseignants = enseignants;
        this.etudiants = etudiants;
        this.comptes = comptes;
    }

    public Page<Enseignant> chercher(String motCle, int page) {
        return enseignants.chercher(motCle,
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("nom", "prenom")));
    }

    public List<Enseignant> lister() {
        return enseignants.findAllByOrderByNomAsc();
    }

    public Enseignant trouver(Long id) {
        return enseignants.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Enseignant introuvable"));
    }

    public Enseignant creer(Enseignant saisie) {
        Enseignant enseignant = new Enseignant();
        copier(saisie, enseignant);
        return enseignants.save(enseignant);
    }

    public Enseignant modifier(Long id, Enseignant saisie) {
        Enseignant enseignant = trouver(id);
        copier(saisie, enseignant);
        return enseignants.save(enseignant);
    }

    public void supprimer(Long id) {
        Enseignant enseignant = trouver(id);
        if (etudiants.existsByEncadrantId(id)) {
            throw new RegleMetierException("Suppression impossible : cet enseignant encadre des étudiants");
        }
        enseignants.delete(enseignant);
    }

    private void copier(Enseignant saisie, Enseignant enseignant) {
        comptes.copierIdentite(saisie, enseignant);
        enseignant.setDepartement(saisie.getDepartement());
        enseignant.setGrade(saisie.getGrade());
    }
}
