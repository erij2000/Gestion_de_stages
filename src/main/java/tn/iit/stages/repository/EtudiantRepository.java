package tn.iit.stages.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.Etudiant;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    @Query("""
            select e from Etudiant e
            where (lower(e.nom) like lower(concat('%', :motCle, '%'))
                or lower(e.prenom) like lower(concat('%', :motCle, '%'))
                or lower(e.matricule) like lower(concat('%', :motCle, '%')))
            and (:sansEncadrant = false or e.encadrant is null)
            """)
    Page<Etudiant> chercher(@Param("motCle") String motCle, @Param("sansEncadrant") boolean sansEncadrant,
                            Pageable page);

    Optional<Etudiant> findByEmailIgnoreCase(String email);

    boolean existsByMatriculeIgnoreCase(String matricule);

    boolean existsByEncadrantId(Long encadrantId);

    long countByEncadrantIsNull();
}
