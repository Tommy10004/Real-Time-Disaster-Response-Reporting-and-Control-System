package org.rrc.disaster_response_system.repository;

import org.rrc.disaster_response_system.entity.Responder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ResponderRepository extends JpaRepository<Responder, Long> {
    List<Responder> findByAvailable(boolean available);
    List<Responder> findByRegion(String region);
}


