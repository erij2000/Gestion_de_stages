package tn.iit.stages.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;
import tn.iit.stages.model.StatutStage;

/**
 * DAO écrit avec EntityManager (approche 1 du cours).
 * Les autres accès aux données utilisent Spring Data JPA (approche 2), dans le paquetage repository.
 */
@Repository
public class StatistiqueDaoImpl implements IStatistiqueDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public long compterParStatut(StatutStage statut) {
        return em.createQuery("select count(s) from Stage s where s.statut = :statut", Long.class)
                .setParameter("statut", statut)
                .getSingleResult();
    }

    @Override
    public List<Object[]> compterParEntreprise() {
        return em.createQuery("select s.entreprise.nom, count(s) from Stage s "
                        + "group by s.entreprise.nom order by count(s) desc", Object[].class)
                .getResultList();
    }
}
