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
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.StageRepository;

@Service
@Transactional
public class EntrepriseService {

    private static final int TAILLE_PAGE = 5;

    private final EntrepriseRepository entreprises;
    private final StageRepository stages;

    @Autowired
    public EntrepriseService(EntrepriseRepository entreprises, StageRepository stages) {
        this.entreprises = entreprises;
        this.stages = stages;
    }

    public Page<Entreprise> chercher(String motCle, int page) {
        return entreprises.chercher(motCle,
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("nom")));
    }

    public List<Entreprise> lister() {
        return entreprises.findAllByOrderByNomAsc();
    }

    public Entreprise trouver(Long id) {
        return entreprises.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable"));
    }

    public Entreprise creer(Entreprise saisie) {
        Entreprise entreprise = new Entreprise();
        copier(saisie, entreprise);
        return entreprises.save(entreprise);
    }

    public Entreprise modifier(Long id, Entreprise saisie) {
        Entreprise entreprise = trouver(id);
        copier(saisie, entreprise);
        return entreprises.save(entreprise);
    }

    public void supprimer(Long id) {
        Entreprise entreprise = trouver(id);
        if (stages.existsByEntrepriseId(id)) {
            throw new RegleMetierException("Suppression impossible : des stages sont liés à cette entreprise");
        }
        entreprises.delete(entreprise);
    }

    private void copier(Entreprise saisie, Entreprise entreprise) {
        String nom = saisie.getNom().trim();
        if (!nom.equalsIgnoreCase(entreprise.getNom()) && entreprises.existsByNomIgnoreCase(nom)) {
            throw new RegleMetierException("Une entreprise porte déjà ce nom");
        }
        entreprise.setNom(nom);
        entreprise.setSecteur(saisie.getSecteur());
        entreprise.setVille(saisie.getVille());
        entreprise.setAdresse(saisie.getAdresse());
        entreprise.setEmailContact(saisie.getEmailContact());
        entreprise.setTelephone(saisie.getTelephone());
    }
}
