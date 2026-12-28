package tn.iit.stages.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.Stage;

public interface StageRepository extends JpaRepository<Stage, Long> {

    @Query("""
            select s from Stage s
            where lower(s.sujet) like lower(concat('%', :motCle, '%'))
               or lower(s.etudiant.nom) like lower(concat('%', :motCle, '%'))
               or lower(s.entreprise.nom) like lower(concat('%', :motCle, '%'))
            """)
    Page<Stage> chercher(@Param("motCle") String motCle, Pageable page);

    @Query("select s from Stage s where lower(s.etudiant.email) = lower(:email)")
    Optional<Stage> trouverParEmailEtudiant(@Param("email") String email);

    @Query("""
            select s from Stage s
            where lower(s.etudiant.encadrant.email) = lower(:email)
            order by s.dateDebut desc
            """)
    List<Stage> trouverParEmailEncadrant(@Param("email") String email);

    boolean existsByEtudiantId(Long etudiantId);

    boolean existsByEntrepriseId(Long entrepriseId);
}
