package org.rrc.disaster_response_system.service;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.entity.PostIncidentEvaluation;
import org.rrc.disaster_response_system.repository.DisasterReportRepository;
import org.rrc.disaster_response_system.repository.PostIncidentEvaluationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PostIncidentEvaluationService {

    private final PostIncidentEvaluationRepository evaluationRepository;
    private final DisasterReportRepository reportRepository;

    public PostIncidentEvaluationService(PostIncidentEvaluationRepository evaluationRepository,
                                         DisasterReportRepository reportRepository) {
        this.evaluationRepository = evaluationRepository;
        this.reportRepository = reportRepository;
    }

    public PostIncidentEvaluation submitEvaluation(Long reportId, int rating, String comments, Authentication auth){
        if(auth == null) throw new AccessDeniedException("Unauthenticated");
        var report = reportRepository.findById(reportId).orElseThrow(() -> new IllegalArgumentException("Report not found"));
        if(!(report.getStatus() == DisasterReport.Status.RESOLVED || report.getStatus() == DisasterReport.Status.CLOSED)){
            throw new IllegalStateException("Evaluation allowed only after incident is resolved or closed");
        }
        // Allow reporter to submit; also allow admin/officer to record evaluations if needed
        String username = auth.getName();
        boolean isOwner = report.getReporter() != null && report.getReporter().equalsIgnoreCase(username);
        boolean privileged = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_DISASTER_OFFICER"));
        if(!isOwner && !privileged){
            throw new AccessDeniedException("Only the original reporter or an officer can submit evaluation");
        }
        PostIncidentEvaluation eval = new PostIncidentEvaluation();
        eval.setReport(report);
        eval.setSubmittedBy(username);
        eval.setRating(Math.max(1, Math.min(5, rating)));
        eval.setComments(comments);
        return evaluationRepository.save(eval);
    }

    public List<PostIncidentEvaluation> getEvaluationsForReport(Long reportId){
        return evaluationRepository.findByReport_Id(reportId);
    }
}
