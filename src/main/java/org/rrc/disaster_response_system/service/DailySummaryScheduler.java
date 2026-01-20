package org.rrc.disaster_response_system.service;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.entity.User;
import org.rrc.disaster_response_system.repository.DisasterReportRepository;
import org.rrc.disaster_response_system.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DailySummaryScheduler {

    private final DisasterReportRepository reportRepository;
    private final UserRepository userRepository;
    private final MailService mailService;

    public DailySummaryScheduler(DisasterReportRepository reportRepository,
                                 UserRepository userRepository,
                                 MailService mailService) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
    }

    // Every day at 08:00 server time
    @Scheduled(cron = "0 0 8 * * *")
    public void sendDailyAdminSummary() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime since = now.minusDays(1);
        List<DisasterReport> lastDay = reportRepository.findByReportedAtGreaterThanEqual(since);

        Map<String, Long> byStatus = lastDay.stream()
                .collect(Collectors.groupingBy(r -> r.getStatus() != null ? r.getStatus().name() : "UNKNOWN", Collectors.counting()));

        long received = byStatus.getOrDefault(DisasterReport.Status.RECEIVED.name(), 0L);
        long verified = byStatus.getOrDefault(DisasterReport.Status.VERIFIED.name(), 0L);
        long responding = byStatus.getOrDefault(DisasterReport.Status.RESPONDING.name(), 0L);
        long resolved = byStatus.getOrDefault(DisasterReport.Status.RESOLVED.name(), 0L);

        StringBuilder body = new StringBuilder();
        body.append("Daily Incident Summary (last 24h)\n");
        body.append("Window: ")
                .append(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(since))
                .append(" to ")
                .append(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(now))
                .append("\n\n");
        body.append("Totals by status:\n")
                .append("- RECEIVED: ").append(received).append("\n")
                .append("- VERIFIED: ").append(verified).append("\n")
                .append("- RESPONDING: ").append(responding).append("\n")
                .append("- RESOLVED: ").append(resolved).append("\n\n");

        // List up to 5 most recent incidents
        body.append("Recent incidents:\n");
        lastDay.stream()
                .sorted((a,b) -> b.getReportedAt().compareTo(a.getReportedAt()))
                .limit(5)
                .forEach(r -> body.append("#").append(r.getId())
                        .append(" ").append(r.getDisasterType())
                        .append(" [").append(r.getSeverity()).append("] ")
                        .append(r.getLocation() != null ? r.getLocation() : "")
                        .append(" @ ")
                        .append(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(r.getReportedAt()))
                        .append("\n"));

        String subject = "Daily Incident Summary";
        userRepository.findByRole(User.Role.ADMIN).stream()
                .map(User::getEmail)
                .filter(e -> e != null && !e.isBlank())
                .forEach(email -> mailService.send(email, subject, body.toString()));
    }
}