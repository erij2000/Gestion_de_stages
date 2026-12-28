package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import tn.iit.stages.dao.IStatistiqueDao;
import tn.iit.stages.dao.StatistiqueDaoImpl;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;

@DataJpaTest
@ActiveProfiles("h2")
@Import(StatistiqueDaoImpl.class)
class StageRepositoryTest {

    @Autowired private TestEntityManager em;
    @Autowired private StageRepository stages;
    @Autowired private AvancementRepository avancements;
    @Autowired private IStatistiqueDao statistiqueDao;

    private Stage stage;

    @BeforeEach
    void enregistrerUnStage() {
        Enseignant encadrant = new Enseignant();
        encadrant.setNom("Karray");
        encadrant.setPrenom("Sonia");
        encadrant.setEmail("prof@iit.tn");
        encadrant.setMotDePasse("x");
        em.persist(encadrant);

        Etudiant etudiant = new Etudiant();
        etudiant.setMatricule("M1");
        etudiant.setNom("Ben Salah");
        etudiant.setPrenom("Amine");
        etudiant.setEmail("etu@iit.tn");
        etudiant.setMotDePasse("x");
        etudiant.setEncadrant(encadrant);
        em.persist(etudiant);

        Entreprise entreprise = new Entreprise();
        entreprise.setNom("Atlas");
        em.persist(entreprise);

        stage = new Stage();
        stage.setSujet("Sujet");
        stage.setDateDebut(LocalDate.now());
        stage.setDateFin(LocalDate.now().plusMonths(2));
        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        stage.ajouterEtape("Conception");
        em.persist(stage);

        Avancement avancement = new Avancement();
        avancement.setStage(stage);
        avancement.setDescription("Début");
        avancement.setPourcentage(10);
        avancement.setDateDeclaration(LocalDateTime.now());
        em.persist(avancement);
        em.flush();
        em.clear();
    }

    @Test
    void trouveLeStageParEmailSansTenirCompteDeLaCasse() {
        assertThat(stages.trouverParEmailEtudiant("ETU@iit.tn")).isPresent();
        assertThat(stages.trouverParEmailEncadrant("Prof@iit.tn")).hasSize(1);
        assertThat(stages.trouverParEmailEncadrant("autre@iit.tn")).isEmpty();
    }

    @Test
    void compteLesStagesParEntreprise() {
        assertThat(statistiqueDao.compterParEntreprise().get(0)).containsExactly("Atlas", 1L);
        assertThat(statistiqueDao.compterParStatut(StatutStage.PLANIFIE)).isEqualTo(1);
        assertThat(statistiqueDao.compterParStatut(StatutStage.TERMINE)).isZero();
    }

    @Test
    void supprimerUnStageSupprimeSonSuivi() {
        stages.delete(stages.findById(stage.getId()).orElseThrow());
        em.flush();

        assertThat(avancements.count()).isZero();
    }
}
