package tn.iit.stages.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.Entreprise;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    @Query("select e from Entreprise e where lower(e.nom) like lower(concat('%', :motCle, '%'))")
    Page<Entreprise> chercher(@Param("motCle") String motCle, Pageable page);

    List<Entreprise> findAllByOrderByNomAsc();

    Optional<Entreprise> findByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCase(String nom);
}
