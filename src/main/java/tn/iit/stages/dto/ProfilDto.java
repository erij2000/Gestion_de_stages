package tn.iit.stages.dto;

import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;

/** Profil affiché sur le tableau de bord de l'étudiant, avec son encadrant s'il est affecté. */
public record ProfilDto(String nomComplet, String matricule, String filiere, String niveau,
                        String encadrant, String encadrantEmail, String encadrantDepartement) {

    public static ProfilDto depuis(Etudiant e) {
        Enseignant encadrant = e.getEncadrant();
        return new ProfilDto(e.getNomComplet(), e.getMatricule(), e.getFiliere(), e.getNiveau(),
                encadrant == null ? null : encadrant.getNomComplet(),
                encadrant == null ? null : encadrant.getEmail(),
                encadrant == null ? null : encadrant.getDepartement());
    }
}
