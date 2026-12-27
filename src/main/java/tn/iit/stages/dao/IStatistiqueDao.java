package tn.iit.stages.dao;

import java.util.List;
import tn.iit.stages.model.StatutStage;

/** Requêtes de comptage du tableau de bord. */
public interface IStatistiqueDao {

    long compterParStatut(StatutStage statut);

    /** Chaque ligne contient le nom de l'entreprise puis son nombre de stages. */
    List<Object[]> compterParEntreprise();
}
