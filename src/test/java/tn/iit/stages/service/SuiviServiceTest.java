package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.repository.AvancementRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;

@ExtendWith(MockitoExtension.class)
class SuiviServiceTest {

    private static final String ENCADRANT = "prof@iit.tn";
    private static final String ETUDIANT = "etu@iit.tn";

    @Mock private StageRepository stages;
    @Mock private AvancementRepository avancements;
    @Mock private LivrableRepository livrables;
    @Mock private ReunionRepository reunions;
    @Mock private ObservationRepository observations;
    @InjectMocks private SuiviService suivi;

    private Stage stage;

    @BeforeEach
    void preparerStage() {
        Enseignant encadrant = new Enseignant();
        encadrant.setEmail(ENCADRANT);
        Etudiant etudiant = new Etudiant();
        etudiant.setEmail(ETUDIANT);
        etudiant.setEncadrant(encadrant);
        stage = new Stage();
        stage.setEtudiant(etudiant);
        stage.ajouterEtape("Conception");
        stage.ajouterEtape("Réalisation");
        ReflectionTestUtils.setField(stage.getEtapes().get(0), "id", 1L);
        ReflectionTestUtils.setField(stage.getEtapes().get(1), "id", 2L);
    }

    @Test
    void validerLaPremiereEtapeDemarreLeStage() {
        when(stages.findById(10L)).thenReturn(Optional.of(stage));

        suivi.validerEtape(10L, 1L, ENCADRANT);

        assertThat(stage.getStatut()).isEqualTo(StatutStage.EN_COURS);
        assertThat(stage.getProgression()).isEqualTo(50);
    }

    @Test
    void validerToutesLesEtapesTermineLeStage() {
        when(stages.findById(10L)).thenReturn(Optional.of(stage));

        suivi.validerEtape(10L, 1L, ENCADRANT);
        suivi.validerEtape(10L, 2L, ENCADRANT);

        assertThat(stage.getStatut()).isEqualTo(StatutStage.TERMINE);
    }

    @Test
    void uneEtapeNePeutPasEtreValideeAvantLaPrecedente() {
        when(stages.findById(10L)).thenReturn(Optional.of(stage));

        assertThatThrownBy(() -> suivi.validerEtape(10L, 2L, ENCADRANT))
                .isInstanceOf(RegleMetierException.class);
        assertThat(stage.getProgression()).isZero();
    }

    @Test
    void unAutreEnseignantEstRefuse() {
        when(stages.findById(10L)).thenReturn(Optional.of(stage));

        assertThatThrownBy(() -> suivi.validerEtape(10L, 1L, "autre@iit.tn"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unStageAnnuleRefuseLesAvancements() {
        stage.setStatut(StatutStage.ANNULE);
        when(stages.trouverParEmailEtudiant(ETUDIANT)).thenReturn(Optional.of(stage));
        Avancement saisie = new Avancement();
        saisie.setDescription("Travail");
        saisie.setPourcentage(10);

        assertThatThrownBy(() -> suivi.declarerAvancement(ETUDIANT, saisie))
                .isInstanceOf(RegleMetierException.class);
        verify(avancements, never()).save(any(Avancement.class));
    }
}
