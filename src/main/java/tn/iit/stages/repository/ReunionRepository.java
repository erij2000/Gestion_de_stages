package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.Reunion;

public interface ReunionRepository extends JpaRepository<Reunion, Long> {
}
