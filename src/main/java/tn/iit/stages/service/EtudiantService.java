package tn.iit.stages.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;

@Service
@Transactional
public class EtudiantService {

    private static final int TAILLE_PAGE = 5;

    private final EtudiantRepository etudiants;
    private final EnseignantRepository enseignants;
    private final StageRepository stages;
    private final CompteService comptes;

    @Autowired
    public EtudiantService(EtudiantRepository etudiants, EnseignantRepository enseignants,
                           StageRepository stages, CompteService comptes) {
        this.etudiants = etudiants;
        this.enseignants = enseignants;
        this.stages = stages;
        this.comptes = comptes;
    }

    public Page<Etudiant> chercher(String motCle, boolean sansEncadrant, int page) {
        return etudiants.chercher(motCle, sansEncadrant,
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("nom", "prenom")));
    }

    public Etudiant trouver(Long id) {
        return etudiants.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable"));
    }

    public Etudiant trouverParEmail(String email) {
        return etudiants.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable"));
    }

    public Etudiant creer(Etudiant saisie) {
        Etudiant etudiant = new Etudiant();
        copier(saisie, etudiant);
        return etudiants.save(etudiant);
    }

    public Etudiant modifier(Long id, Etudiant saisie) {
        Etudiant etudiant = trouver(id);
        copier(saisie, etudiant);
        return etudiants.save(etudiant);
    }

    public void supprimer(Long id) {
        Etudiant etudiant = trouver(id);
        if (stages.existsByEtudiantId(id)) {
            throw new RegleMetierException("Suppression impossible : cet étudiant a un stage enregistré");
        }
        etudiants.delete(etudiant);
    }

    /** Affecte un encadrant, ou retire l'encadrant actuel si l'identifiant est nul. */
    public void affecterEncadrant(Long etudiantId, Long enseignantId) {
        Etudiant etudiant = trouver(etudiantId);
        etudiant.setEncadrant(enseignantId == null ? null : enseignants.findById(enseignantId)
                .orElseThrow(() -> new RessourceIntrouvableException("Enseignant introuvable")));
        etudiants.save(etudiant);
    }

    private void copier(Etudiant saisie, Etudiant etudiant) {
        String matricule = saisie.getMatricule().trim();
        if (!matricule.equalsIgnoreCase(etudiant.getMatricule())
                && etudiants.existsByMatriculeIgnoreCase(matricule)) {
            throw new RegleMetierException("Ce matricule est déjà utilisé");
        }
        comptes.copierIdentite(saisie, etudiant);
        etudiant.setMatricule(matricule);
        etudiant.setFiliere(saisie.getFiliere());
        etudiant.setNiveau(saisie.getNiveau());
    }
}
