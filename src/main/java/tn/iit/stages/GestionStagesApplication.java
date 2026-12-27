package tn.iit.stages;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.iit.stages.model.Administrateur;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.TypeObservation;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

@SpringBootApplication
public class GestionStagesApplication {

    static final String MOT_DE_PASSE = "demo1234";

    static UtilisateurRepository utilisateurRepos;
    static EtudiantService etudiantService;
    static EnseignantService enseignantService;
    static EntrepriseService entrepriseService;
    static StageService stageService;
    static SuiviService suiviService;

    public static void main(String[] args) {
        // Démarrer Spring Boot : base de données, sécurité et serveur web Tomcat
        ApplicationContext contexte = SpringApplication.run(GestionStagesApplication.class, args);

        // Insérer les données de démonstration, puis les afficher dans la console
        if (contexte.getEnvironment().getProperty("app.demo-data", Boolean.class, false)) {
            insererDonnees(contexte);
            afficherTousLesStages();
        }
    }

    /** Insère des données fictives, une seule fois : rien n'est ajouté si la base contient déjà des comptes. */
    static void insererDonnees(ApplicationContext contexte) {
        // Récupérer les objets gérés par Spring
        utilisateurRepos = contexte.getBean(UtilisateurRepository.class);
        etudiantService = contexte.getBean(EtudiantService.class);
        enseignantService = contexte.getBean(EnseignantService.class);
        entrepriseService = contexte.getBean(EntrepriseService.class);
        stageService = contexte.getBean(StageService.class);
        suiviService = contexte.getBean(SuiviService.class);
        PasswordEncoder encodeur = contexte.getBean(PasswordEncoder.class);

        if (utilisateurRepos.count() > 0) {
            return;
        }

        // Créer l'administrateur
        Administrateur admin = new Administrateur();
        admin.setNom("Pédagogique");
        admin.setPrenom("Admin");
        admin.setEmail("admin@iit.tn");
        admin.setMotDePasse(encodeur.encode(MOT_DE_PASSE));
        utilisateurRepos.save(admin);

        // Créer deux enseignants
        Enseignant sonia = creerEnseignant("Karray", "Sonia", "enseignant@iit.tn", "Informatique", "Maître assistante");
        Enseignant hatem = creerEnseignant("Masmoudi", "Hatem", "h.masmoudi@iit.tn", "Génie logiciel", "Assistant");

        // Créer six étudiants
        Etudiant amine = creerEtudiant("IIT-001", "Ben Salah", "Amine", "etudiant@iit.tn", "Génie informatique", "3e année");
        Etudiant yosra = creerEtudiant("IIT-002", "Trabelsi", "Yosra", "y.trabelsi@iit.tn", "Génie informatique", "3e année");
        Etudiant nour = creerEtudiant("IIT-003", "Jlassi", "Nour", "n.jlassi@iit.tn", "Génie industriel", "2e année");
        creerEtudiant("IIT-004", "Hammami", "Rayen", "r.hammami@iit.tn", "Génie informatique", "2e année");
        creerEtudiant("IIT-005", "Gharbi", "Ines", "i.gharbi@iit.tn", "Génie industriel", "2e année");
        creerEtudiant("IIT-006", "Mejri", "Skander", "s.mejri@iit.tn", "Génie informatique", "3e année");

        // Affecter un encadrant à trois étudiants
        etudiantService.affecterEncadrant(amine.getId(), sonia.getId());
        etudiantService.affecterEncadrant(yosra.getId(), sonia.getId());
        etudiantService.affecterEncadrant(nour.getId(), hatem.getId());

        // Créer trois entreprises
        Entreprise atlas = creerEntreprise("Atlas Logiciels", "Édition de logiciels", "Sfax");
        Entreprise medina = creerEntreprise("Médina Data", "Analyse de données", "Tunis");
        creerEntreprise("Carthage Industrie", "Industrie", "Sousse");

        // Créer trois stages, avec leurs étapes de progression
        LocalDate debut = LocalDate.now().minusWeeks(6);
        Stage stage1 = creerStage(amine, atlas, "Application web de gestion des stocks", debut);
        creerStage(yosra, medina, "Tableau de bord de suivi des ventes", debut.plusWeeks(2));
        creerStage(nour, atlas, "Optimisation d'une chaîne de préparation", debut.plusWeeks(8));

        // Remplir le suivi du premier stage
        suiviService.validerEtape(stage1.getId(), stage1.getEtapes().get(0).getId(), sonia.getEmail());

        Avancement avancement = new Avancement();
        avancement.setDescription("Modèle de données terminé, maquettes des écrans en cours.");
        avancement.setPourcentage(35);
        suiviService.declarerAvancement(amine.getEmail(), avancement);

        Livrable livrable = new Livrable();
        livrable.setTitre("Cahier des charges");
        livrable.setUrl("https://example.com/cahier-des-charges.pdf");
        livrable.setCommentaire("Version 1");
        suiviService.deposerLivrable(amine.getEmail(), livrable);

        Observation observation = new Observation();
        observation.setType(TypeObservation.RECOMMANDATION);
        observation.setContenu("Ajouter un diagramme de séquence pour la réception des commandes.");
        suiviService.ajouterObservation(stage1.getId(), sonia.getEmail(), observation);

        Reunion reunion = new Reunion();
        reunion.setDateHeure(LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0));
        reunion.setLieu("Salle B12");
        reunion.setOrdreDuJour("Revue de la conception");
        suiviService.planifierReunion(stage1.getId(), sonia.getEmail(), reunion);
    }

    static void afficherTousLesStages() {
        System.out.println("***************************************");
        System.out.println("Afficher tous les stages...");
        System.out.println("***************************************");
        for (Stage s : stageService.lister()) {
            System.out.println(s.getEtudiant().getNomComplet() + " | " + s.getSujet() + " | "
                    + s.getEntreprise().getNom() + " | " + s.getStatut().getLibelle());
        }
        System.out.println("***************************************");
    }

    private static Enseignant creerEnseignant(String nom, String prenom, String email,
                                              String departement, String grade) {
        Enseignant e = new Enseignant();
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setEmail(email);
        e.setMotDePasse(MOT_DE_PASSE);
        e.setDepartement(departement);
        e.setGrade(grade);
        return enseignantService.creer(e);
    }

    private static Etudiant creerEtudiant(String matricule, String nom, String prenom, String email,
                                          String filiere, String niveau) {
        Etudiant e = new Etudiant();
        e.setMatricule(matricule);
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setEmail(email);
        e.setMotDePasse(MOT_DE_PASSE);
        e.setFiliere(filiere);
        e.setNiveau(niveau);
        return etudiantService.creer(e);
    }

    private static Entreprise creerEntreprise(String nom, String secteur, String ville) {
        Entreprise e = new Entreprise();
        e.setNom(nom);
        e.setSecteur(secteur);
        e.setVille(ville);
        return entrepriseService.creer(e);
    }

    private static Stage creerStage(Etudiant etudiant, Entreprise entreprise, String sujet, LocalDate debut) {
        Stage s = new Stage();
        s.setSujet(sujet);
        s.setDescription("Stage de démonstration.");
        s.setDateDebut(debut);
        s.setDateFin(debut.plusMonths(4));
        return stageService.creer(etudiant.getEmail(), s, entreprise.getId());
    }
}
