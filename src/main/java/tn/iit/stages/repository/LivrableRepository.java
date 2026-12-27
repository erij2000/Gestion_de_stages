package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.model.Livrable;

public interface LivrableRepository extends JpaRepository<Livrable, Long> {
}
