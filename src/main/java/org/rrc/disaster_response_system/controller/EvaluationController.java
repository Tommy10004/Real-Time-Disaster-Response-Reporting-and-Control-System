package org.rrc.disaster_response_system.controller;

import org.rrc.disaster_response_system.entity.PostIncidentEvaluation;
import org.rrc.disaster_response_system.service.PostIncidentEvaluationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
@CrossOrigin(origins = "*")
public class EvaluationController {

    private final PostIncidentEvaluationService evaluationService;

    public EvaluationController(PostIncidentEvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    // Citizens submit evaluation for a report they created (checked indirectly by auth-based policy in UI; backend checks status)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @PostMapping("/report/{reportId}")
    public PostIncidentEvaluation submit(@PathVariable Long reportId,
                                         @RequestParam int rating,
                                         @RequestParam(required = false) String comments,
                                         Authentication auth){
        return evaluationService.submitEvaluation(reportId, rating, comments, auth);
    }

    // Admin/Officer can view evaluations on a report
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping("/report/{reportId}")
    public List<PostIncidentEvaluation> list(@PathVariable Long reportId){
        return evaluationService.getEvaluationsForReport(reportId);
    }
}
