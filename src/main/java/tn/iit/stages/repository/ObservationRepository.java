package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.Observation;

public interface ObservationRepository extends JpaRepository<Observation, Long> {
}
