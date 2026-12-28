package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.Avancement;

public interface AvancementRepository extends JpaRepository<Avancement, Long> {
}
