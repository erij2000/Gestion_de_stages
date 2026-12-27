package tn.iit.stages.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.Enseignant;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    @Query("""
            select e from Enseignant e
            where lower(e.nom) like lower(concat('%', :motCle, '%'))
               or lower(e.prenom) like lower(concat('%', :motCle, '%'))
            """)
    Page<Enseignant> chercher(@Param("motCle") String motCle, Pageable page);

    List<Enseignant> findAllByOrderByNomAsc();
}
