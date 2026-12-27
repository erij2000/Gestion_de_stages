package tn.iit.stages.controller.api;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.ConnexionDto;
import tn.iit.stages.dto.JetonDto;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.security.JwtService;
import tn.iit.stages.service.CompteService;

/** Échange un e-mail et un mot de passe contre un jeton JWT. */
@RestController
@RequestMapping("/api/connexion")
public class ConnexionApiController {

    private final AuthenticationManager authentification;
    private final CompteService comptes;
    private final JwtService jwt;

    @Autowired
    public ConnexionApiController(AuthenticationManager authentification, CompteService comptes, JwtService jwt) {
        this.authentification = authentification;
        this.comptes = comptes;
        this.jwt = jwt;
    }

    @PostMapping
    public JetonDto connecter(@Valid @RequestBody ConnexionDto identifiants) {
        authentification.authenticate(new UsernamePasswordAuthenticationToken(
                identifiants.email(), identifiants.motDePasse()));
        Utilisateur utilisateur = comptes.trouver(identifiants.email());
        return new JetonDto(jwt.creer(utilisateur.getEmail()), utilisateur.getNomComplet(),
                utilisateur.getRole().name());
    }
}
