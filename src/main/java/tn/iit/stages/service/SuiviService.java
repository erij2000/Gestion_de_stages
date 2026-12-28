package tn.iit.stages.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutReunion;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.repository.AvancementRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;

/**
 * Suivi du stage par l'étudiant et son encadrant.
 * Chaque méthode reçoit l'e-mail de l'utilisateur connecté et vérifie que le stage le concerne.
 */
@Service
@Transactional
public class SuiviService {

    private final StageRepository stages;
    private final AvancementRepository avancements;
    private final LivrableRepository livrables;
    private final ReunionRepository reunions;
    private final ObservationRepository observations;

    @Autowired
    public SuiviService(StageRepository stages, AvancementRepository avancements,
                        LivrableRepository livrables, ReunionRepository reunions,
                        ObservationRepository observations) {
        this.stages = stages;
        this.avancements = avancements;
        this.livrables = livrables;
        this.reunions = reunions;
        this.observations = observations;
    }

    // ----- Étudiant -----

    /** Un stage annulé n'est plus proposé à l'étudiant : il peut en saisir un nouveau. */
    public Stage stageDeLEtudiant(String email) {
        Stage stage = stageEnregistre(email);
        if (stage.getStatut() == StatutStage.ANNULE) {
            throw new RessourceIntrouvableException("Votre stage a été annulé. Vous pouvez en saisir un nouveau");
        }
        return stage;
    }

    public Avancement declarerAvancement(String email, Avancement saisie) {
        Stage stage = stageEnregistre(email);
        exigerModifiable(stage);
        Avancement avancement = new Avancement();
        avancement.setStage(stage);
        avancement.setDescription(saisie.getDescription().trim());
        avancement.setPourcentage(saisie.getPourcentage());
        avancement.setDateDeclaration(LocalDateTime.now());
        stage.demarrerSiNecessaire();
        return avancements.save(avancement);
    }

    public Livrable deposerLivrable(String email, Livrable saisie) {
        Stage stage = stageEnregistre(email);
        exigerModifiable(stage);
        Livrable livrable = new Livrable();
        livrable.setStage(stage);
        livrable.setTitre(saisie.getTitre().trim());
        livrable.setUrl(saisie.getUrl().trim());
        livrable.setCommentaire(saisie.getCommentaire());
        livrable.setDateDepot(LocalDateTime.now());
        return livrables.save(livrable);
    }

    public void supprimerLivrable(String email, Long livrableId) {
        Stage stage = stageEnregistre(email);
        exigerModifiable(stage);
        Livrable livrable = livrables.findById(livrableId)
                .filter(l -> l.getStage().getId().equals(stage.getId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Livrable introuvable"));
        livrables.delete(livrable);
    }

    // ----- Enseignant encadrant -----

    public List<Stage> stagesEncadres(String email) {
        return stages.trouverParEmailEncadrant(email);
    }

    public Stage stageEncadre(Long stageId, String email) {
        Stage stage = stages.findById(stageId)
                .orElseThrow(() -> new RessourceIntrouvableException("Stage introuvable"));
        Enseignant encadrant = stage.getEtudiant().getEncadrant();
        if (encadrant == null || !encadrant.getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Ce stage n'est pas encadré par vous");
        }
        return stage;
    }

    public void planifierReunion(Long stageId, String email, Reunion saisie) {
        Stage stage = stageEncadre(stageId, email);
        exigerModifiable(stage);
        if (saisie.getDateHeure().isBefore(LocalDateTime.now())) {
            throw new RegleMetierException("La réunion doit être planifiée dans le futur");
        }
        Reunion reunion = new Reunion();
        reunion.setStage(stage);
        reunion.setDateHeure(saisie.getDateHeure());
        reunion.setLieu(saisie.getLieu().trim());
        reunion.setOrdreDuJour(saisie.getOrdreDuJour().trim());
        reunions.save(reunion);
    }

    /** Marque une réunion comme tenue (avec compte rendu) ou annulée. */
    public void cloturerReunion(Long stageId, Long reunionId, String email,
                                StatutReunion statut, String compteRendu) {
        Stage stage = stageEncadre(stageId, email);
        exigerModifiable(stage);
        Reunion reunion = reunions.findById(reunionId)
                .filter(r -> r.getStage().getId().equals(stage.getId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Réunion introuvable"));
        if (statut == StatutReunion.TENUE && (compteRendu == null || compteRendu.isBlank())) {
            throw new RegleMetierException("Le compte rendu est obligatoire pour une réunion tenue");
        }
        if (compteRendu != null && compteRendu.length() > 2000) {
            throw new RegleMetierException("Le compte rendu ne peut pas dépasser 2000 caractères");
        }
        reunion.setStatut(statut);
        reunion.setCompteRendu(compteRendu);
        reunions.save(reunion);
    }

    public void ajouterObservation(Long stageId, String email, Observation saisie) {
        Stage stage = stageEncadre(stageId, email);
        exigerModifiable(stage);
        Observation observation = new Observation();
        observation.setStage(stage);
        observation.setType(saisie.getType());
        observation.setContenu(saisie.getContenu().trim());
        observation.setDateCreation(LocalDateTime.now());
        observations.save(observation);
    }

    /** Les étapes se valident dans l'ordre. La dernière validation termine le stage. */
    public void validerEtape(Long stageId, Long etapeId, String email) {
        Stage stage = stageEncadre(stageId, email);
        exigerModifiable(stage);
        Etape etape = stage.getEtapes().stream()
                .filter(e -> e.getId().equals(etapeId))
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException("Étape introuvable"));
        if (etape.isValidee()) {
            throw new RegleMetierException("Cette étape est déjà validée");
        }
        boolean precedenteEnAttente = stage.getEtapes().stream()
                .anyMatch(e -> e.getOrdre() < etape.getOrdre() && !e.isValidee());
        if (precedenteEnAttente) {
            throw new RegleMetierException("Les étapes précédentes doivent être validées d'abord");
        }
        etape.setDateValidation(LocalDate.now());
        stage.demarrerSiNecessaire();
        if (stage.getEtapes().stream().allMatch(Etape::isValidee)) {
            stage.setStatut(StatutStage.TERMINE);
        }
        stages.save(stage);
    }

    private Stage stageEnregistre(String email) {
        return stages.trouverParEmailEtudiant(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Vous n'avez pas encore saisi de stage"));
    }

    private void exigerModifiable(Stage stage) {
        if (!stage.isModifiable()) {
            throw new RegleMetierException("Ce stage est " + stage.getStatut().getLibelle().toLowerCase()
                    + " : le suivi est clos");
        }
    }
}
