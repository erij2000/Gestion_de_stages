package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;

/** Identifiants envoyés à l'API pour obtenir un jeton. */
public record ConnexionDto(
        @NotBlank(message = "L'e-mail est obligatoire") String email,
        @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {
}
