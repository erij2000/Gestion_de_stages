package tn.iit.stages.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class StageTest {

    @Test
    void progressionVautZeroSansEtape() {
        assertThat(new Stage().getProgression()).isZero();
    }

    @Test
    void progressionSuitLesEtapesValidees() {
        Stage stage = new Stage();
        stage.ajouterEtape("Une");
        stage.ajouterEtape("Deux");
        stage.ajouterEtape("Trois");
        stage.getEtapes().get(0).setDateValidation(LocalDate.now());

        assertThat(stage.getProgression()).isEqualTo(33);
        assertThat(stage.getEtapes()).extracting(Etape::getOrdre).containsExactly(1, 2, 3);
    }

    @Test
    void unStageTermineNeRedemarrePas() {
        Stage stage = new Stage();
        stage.setStatut(StatutStage.TERMINE);
        stage.demarrerSiNecessaire();

        assertThat(stage.getStatut()).isEqualTo(StatutStage.TERMINE);
        assertThat(stage.isModifiable()).isFalse();
    }
}
