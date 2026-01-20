package org.rrc.disaster_response_system.repository;

import org.rrc.disaster_response_system.entity.PostIncidentEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PostIncidentEvaluationRepository extends JpaRepository<PostIncidentEvaluation, Long> {
    List<PostIncidentEvaluation> findByReport_Id(Long reportId);
    List<PostIncidentEvaluation> findBySubmittedBy(String username);
}
