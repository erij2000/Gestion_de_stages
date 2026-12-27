package tn.iit.stages.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.UtilisateurRepository;

/** Règles communes aux comptes : e-mail unique et mot de passe chiffré. */
@Service
public class CompteService {

    private static final int LONGUEUR_MINIMALE = 8;

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;

    @Autowired
    public CompteService(UtilisateurRepository utilisateurs, PasswordEncoder encodeur) {
        this.utilisateurs = utilisateurs;
        this.encodeur = encodeur;
    }

    public Utilisateur trouver(String email) {
        return utilisateurs.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable"));
    }

    /**
     * Copie l'identité saisie dans le compte. Pour un nouveau compte, le mot de passe est obligatoire.
     * Pour un compte existant, un mot de passe vide conserve l'ancien.
     */
    public void copierIdentite(Utilisateur saisie, Utilisateur compte) {
        String email = saisie.getEmail().trim().toLowerCase();
        if (!email.equalsIgnoreCase(compte.getEmail()) && utilisateurs.existsByEmailIgnoreCase(email)) {
            throw new RegleMetierException("Cet e-mail est déjà utilisé");
        }
        String motDePasse = saisie.getMotDePasse();
        boolean vide = motDePasse == null || motDePasse.isBlank();
        if (vide && compte.getMotDePasse() == null) {
            throw new RegleMetierException("Le mot de passe est obligatoire à la création du compte");
        }
        if (!vide && motDePasse.length() < LONGUEUR_MINIMALE) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins 8 caractères");
        }
        compte.setNom(saisie.getNom().trim());
        compte.setPrenom(saisie.getPrenom().trim());
        compte.setEmail(email);
        if (!vide) {
            compte.setMotDePasse(encodeur.encode(motDePasse));
        }
    }
}
