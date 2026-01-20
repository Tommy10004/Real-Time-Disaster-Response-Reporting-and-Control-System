package org.rrc.disaster_response_system.service;

import org.rrc.disaster_response_system.repository.DisasterReportRepository;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {
    private final DisasterReportRepository repo;
    public AnalyticsService(DisasterReportRepository repo){ this.repo = repo; }
    // Placeholder if future complex analytics (e.g. ML risk scoring) are needed.
}
