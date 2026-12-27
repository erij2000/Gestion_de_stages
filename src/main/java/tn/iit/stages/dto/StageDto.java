package tn.iit.stages.dto;

import java.time.LocalDate;
import java.util.List;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;

/** Stage tel que l'API REST l'envoie : sans les comptes liés, donc sans mot de passe. */
public record StageDto(Long id, String sujet, String description, String etudiant, Long entrepriseId, String entreprise,
                       String encadrant, LocalDate dateDebut, LocalDate dateFin,
                       String statut, String statutLibelle, boolean modifiable,
                       int progression, int avancementDeclare,
                       List<Etape> etapes, List<Avancement> avancements, List<Livrable> livrables,
                       List<Reunion> reunions, List<Observation> observations) {

    public static StageDto depuis(Stage s) {
        Enseignant encadrant = s.getEtudiant().getEncadrant();
        return new StageDto(s.getId(), s.getSujet(), s.getDescription(), s.getEtudiant().getNomComplet(),
                s.getEntreprise().getId(), s.getEntreprise().getNom(), encadrant == null ? null : encadrant.getNomComplet(),
                s.getDateDebut(), s.getDateFin(), s.getStatut().name(), s.getStatut().getLibelle(),
                s.isModifiable(), s.getProgression(), s.getAvancementDeclare(),
                s.getEtapes(), s.getAvancements(), s.getLivrables(), s.getReunions(), s.getObservations());
    }
}
