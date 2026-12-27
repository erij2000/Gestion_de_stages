package tn.iit.stages.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dao.IStatistiqueDao;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;

/** Saisie du stage par l'étudiant, consultation et statistiques pour l'administrateur. */
@Service
@Transactional
public class StageService {

    private static final int TAILLE_PAGE = 5;

    /** Étapes créées d'office pour chaque nouveau stage. */
    private static final List<String> ETAPES_PAR_DEFAUT = List.of(
            "Cadrage et cahier des charges",
            "Analyse et conception",
            "Réalisation",
            "Tests et intégration",
            "Rapport et soutenance");

    private final StageRepository stages;
    private final EtudiantRepository etudiants;
    private final EnseignantRepository enseignants;
    private final EntrepriseRepository entreprises;
    private final IStatistiqueDao statistiqueDao;

    @Autowired
    public StageService(StageRepository stages, EtudiantRepository etudiants,
                        EnseignantRepository enseignants, EntrepriseRepository entreprises,
                        IStatistiqueDao statistiqueDao) {
        this.stages = stages;
        this.etudiants = etudiants;
        this.enseignants = enseignants;
        this.entreprises = entreprises;
        this.statistiqueDao = statistiqueDao;
    }

    public Page<Stage> chercher(String motCle, int page) {
        return stages.chercher(motCle,
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("dateDebut").descending()));
    }

    public List<Stage> lister() {
        return stages.findAll();
    }

    public Stage trouver(Long id) {
        return stages.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Stage introuvable"));
    }

    /**
     * L'étudiant connecté saisit son propre stage : il est retrouvé par son e-mail.
     * Il n'a qu'un stage à la fois. Un stage annulé est remplacé par le nouveau.
     */
    public Stage creer(String emailEtudiant, Stage saisie, Long entrepriseId) {
        Etudiant etudiant = etudiants.findByEmailIgnoreCase(emailEtudiant)
                .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable"));
        stages.trouverParEmailEtudiant(emailEtudiant).ifPresent(this::retirerSiAnnule);
        Stage stage = new Stage();
        stage.setEtudiant(etudiant);
        copier(saisie, entrepriseId, stage);
        ETAPES_PAR_DEFAUT.forEach(stage::ajouterEtape);
        return stages.save(stage);
    }

    public Stage modifier(String emailEtudiant, Stage saisie, Long entrepriseId) {
        Stage stage = stages.trouverParEmailEtudiant(emailEtudiant)
                .orElseThrow(() -> new RessourceIntrouvableException("Vous n'avez pas encore saisi de stage"));
        exigerModifiable(stage);
        copier(saisie, entrepriseId, stage);
        return stages.save(stage);
    }

    public void annuler(Long id) {
        Stage stage = trouver(id);
        exigerModifiable(stage);
        stage.setStatut(StatutStage.ANNULE);
        stages.save(stage);
    }

    public void supprimer(Long id) {
        stages.delete(trouver(id));
    }

    /** Statistiques affichées par le tableau de bord et renvoyées par l'API. */
    public Map<String, Object> statistiques() {
        List<Stage> tous = stages.findAll();
        double moyenne = tous.stream()
                .filter(s -> s.getStatut() != StatutStage.ANNULE)
                .mapToInt(Stage::getProgression)
                .average()
                .orElse(0);

        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut.getLibelle(), statistiqueDao.compterParStatut(statut));
        }
        Map<String, Long> parEntreprise = new LinkedHashMap<>();
        for (Object[] ligne : statistiqueDao.compterParEntreprise()) {
            parEntreprise.put((String) ligne[0], (Long) ligne[1]);
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("nbStages", tous.size());
        stats.put("nbEtudiants", etudiants.count());
        stats.put("nbEnseignants", enseignants.count());
        stats.put("nbEntreprises", entreprises.count());
        stats.put("etudiantsSansStage", etudiants.count() - tous.size());
        stats.put("etudiantsSansEncadrant", etudiants.countByEncadrantIsNull());
        stats.put("progressionMoyenne", Math.round(moyenne));
        stats.put("parStatut", parStatut);
        stats.put("parEntreprise", parEntreprise);
        return stats;
    }

    private void retirerSiAnnule(Stage ancien) {
        if (ancien.getStatut() != StatutStage.ANNULE) {
            throw new RegleMetierException("Vous avez déjà un stage");
        }
        stages.delete(ancien);
        // La suppression doit partir avant l'ajout : etudiant_id est unique dans la table stages
        stages.flush();
    }

    private void copier(Stage saisie, Long entrepriseId, Stage stage) {
        if (!saisie.getDateFin().isAfter(saisie.getDateDebut())) {
            throw new RegleMetierException("La date de fin doit être postérieure à la date de début");
        }
        stage.setEntreprise(choisirEntreprise(entrepriseId, saisie.getEntreprise()));
        stage.setSujet(saisie.getSujet().trim());
        stage.setDescription(saisie.getDescription());
        stage.setDateDebut(saisie.getDateDebut());
        stage.setDateFin(saisie.getDateFin());
    }

    /**
     * Renvoie l'entreprise choisie dans la liste. Si elle n'y figure pas, l'étudiant la décrit et elle est créée.
     * Une entreprise du même nom est réutilisée pour éviter les doublons.
     */
    private Entreprise choisirEntreprise(Long entrepriseId, Entreprise nouvelle) {
        if (entrepriseId != null) {
            return entreprises.findById(entrepriseId)
                    .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable"));
        }
        if (nouvelle == null) {
            throw new RegleMetierException("L'entreprise est obligatoire");
        }
        String nom = nouvelle.getNom().trim();
        return entreprises.findByNomIgnoreCase(nom).orElseGet(() -> {
            Entreprise entreprise = new Entreprise();
            entreprise.setNom(nom);
            entreprise.setVille(nouvelle.getVille());
            entreprise.setSecteur(nouvelle.getSecteur());
            return entreprises.save(entreprise);
        });
    }

    private void exigerModifiable(Stage stage) {
        if (!stage.isModifiable()) {
            throw new RegleMetierException("Ce stage est " + stage.getStatut().getLibelle().toLowerCase()
                    + " et ne peut plus être modifié");
        }
    }
}
