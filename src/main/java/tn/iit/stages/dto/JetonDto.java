package tn.iit.stages.dto;

/** Jeton JWT renvoyé après une connexion réussie. */
public record JetonDto(String jeton, String nomComplet, String role) {
}
