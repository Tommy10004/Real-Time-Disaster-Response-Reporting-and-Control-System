package org.rrc.disaster_response_system.service;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.entity.Region;
import org.rrc.disaster_response_system.entity.User;
import org.rrc.disaster_response_system.repository.DisasterReportRepository;
import org.rrc.disaster_response_system.repository.RegionRepository;
import org.rrc.disaster_response_system.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DisasterReportService {

    private final DisasterReportRepository reportRepository;
    private final RegionRepository regionRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public DisasterReportService(DisasterReportRepository reportRepository,
            RegionRepository regionRepository,
            SimpMessagingTemplate messagingTemplate,
            NotificationService notificationService,
            UserRepository userRepository) {
        this.reportRepository = reportRepository;
        this.regionRepository = regionRepository;
        this.messagingTemplate = messagingTemplate;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    // ✅ Citizen submits new report (with duplicate detection)

    public DisasterReport createReport(DisasterReport report) {
        // Initial status defaults to RECEIVED (entity sets it)
        // Enforce server-side timestamp to prevent spoofing
        report.setReportedAt(java.time.LocalDateTime.now());

        // Active duplicate prevention: if a recent nearby report of same type exists,
        // reject
        if (report.getLatitude() != null && report.getLongitude() != null) {
            double delta = 0.01; // ~1km bounding box approximation
            LocalDateTime windowEnd = LocalDateTime.now();
            LocalDateTime windowStart = windowEnd.minusMinutes(30);
            var possibles = reportRepository.findPotentialDuplicates(report.getLatitude(), report.getLongitude(), delta,
                    windowStart, windowEnd);
            boolean duplicate = possibles.stream().anyMatch(r -> (r.getDisasterType() != null
                    && r.getDisasterType().equalsIgnoreCase(report.getDisasterType())));
            if (duplicate) {
                throw new IllegalStateException("Duplicate incident detected within time/location window");
            }
        }
        DisasterReport saved = reportRepository.save(report);
        // Broadcast new report to subscribers
        messagingTemplate.convertAndSend("/topic/reports", saved);

        // Notify Officers and Admins about new report
        notificationService.sendNotification(
                new org.rrc.disaster_response_system.entity.Notification(
                        "New Disaster Report: " + saved.getDisasterType() + " at " + saved.getLocation(),
                        User.Role.DISASTER_OFFICER.name(),
                        saved));
        notificationService.sendNotification(
                new org.rrc.disaster_response_system.entity.Notification(
                        "New Disaster Report: " + saved.getDisasterType() + " at " + saved.getLocation(),
                        User.Role.ADMIN.name(),
                        saved));

        return saved;
    }

    // ✅ Officer or Admin retrieves all reports
    public List<DisasterReport> getAllReports() {
        return reportRepository.findAll();
    }

    // ✅ Officer verifies and updates report status
    public DisasterReport updateStatus(Long id, DisasterReport.Status status) {
        Optional<DisasterReport> optionalReport = reportRepository.findById(id);
        if (optionalReport.isPresent()) {
            DisasterReport report = optionalReport.get();
            // Enforce valid lifecycle transitions
            if (!isValidTransition(report.getStatus(), status)) {
                throw new IllegalStateException(
                        "Invalid status transition from " + report.getStatus() + " to " + status);
            }
            // Role-based transition enforcement
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null)
                throw new AccessDeniedException("Unauthenticated");
            var authorities = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
            boolean isAdmin = authorities.contains("ROLE_ADMIN");
            boolean isOfficer = authorities.contains("ROLE_DISASTER_OFFICER");
            boolean isResponder = authorities.contains("ROLE_FIELD_RESPONDER");

            // Allow rules:
            // ADMIN: any valid transition (including backward)
            // OFFICER: Can move forward and backward (except CLOSED)
            // - Forward: RECEIVED->VERIFIED, VERIFIED->RESPONDING, RESPONDING->RESOLVED
            // - Backward: VERIFIED->RECEIVED, RESPONDING->VERIFIED, RESOLVED->RESPONDING
            // RESPONDER: RESPONDING->RESOLVED only (no backward)
            // CLOSED can only be set by ADMIN (from RESOLVED) and is final
            DisasterReport.Status from = report.getStatus();
            boolean allowed = false;
            if (isAdmin) {
                allowed = true;
            } else if (isOfficer) {
                // Officers can make transitions except to/from CLOSED
                allowed = status != DisasterReport.Status.CLOSED && from != DisasterReport.Status.CLOSED;
            } else if (isResponder) {
                allowed = (from == DisasterReport.Status.RESPONDING && status == DisasterReport.Status.RESOLVED);
            }
            if (status == DisasterReport.Status.CLOSED && !isAdmin) {
                allowed = false; // only admin closes
            }
            if (!allowed) {
                throw new AccessDeniedException("Role not permitted to perform this status transition");
            }
            report.setStatus(status);
            DisasterReport saved = reportRepository.save(report);
            messagingTemplate.convertAndSend("/topic/reports", saved);
            // Broadcast a notification to relevant roles
            String targetRole = switch (status) {
                case VERIFIED -> User.Role.DISASTER_OFFICER.name();
                case RESPONDING -> User.Role.FIELD_RESPONDER.name();
                default -> User.Role.ADMIN.name();
            };
            notificationService.sendNotification(
                    new org.rrc.disaster_response_system.entity.Notification(
                            "Report #" + saved.getId() + " status updated to " + saved.getStatus(),
                            targetRole,
                            saved));
            // Also notify officers when resolved -> admin closure or responder transitions
            if (status == DisasterReport.Status.RESOLVED) {
                notificationService.sendNotification(
                        new org.rrc.disaster_response_system.entity.Notification(
                                "Report #" + saved.getId() + " has been resolved.",
                                User.Role.DISASTER_OFFICER.name(),
                                saved));
            }

            // Notify the reporter (Citizen) about status update
            if (saved.getReporter() != null) {
                String msg = "Your report #" + saved.getId() + " is now " + saved.getStatus();
                notificationService.sendToUser(saved.getReporter(), msg, saved);
            }
            return saved;
        }
        return null;
    }

    // ✅ Officer assigns themselves or another officer
    public DisasterReport assignOfficer(Long reportId, User officer) {
        Optional<DisasterReport> reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isPresent()) {
            DisasterReport report = reportOpt.get();
            report.setAssignedOfficer(officer);
            DisasterReport saved = reportRepository.save(report);
            messagingTemplate.convertAndSend("/topic/reports", saved);

            notificationService.sendNotification(
                    new org.rrc.disaster_response_system.entity.Notification(
                            "Officer assigned to report #" + saved.getId(),
                            User.Role.DISASTER_OFFICER.name(),
                            saved));

            // Notify the specific officer assigned
            if (officer.getUsername() != null) {
                notificationService.sendToUser(officer.getUsername(),
                        "You have been assigned to Report #" + saved.getId(), saved);
            } else if (officer.getId() != null) {
                userRepository.findById(officer.getId()).ifPresent(u -> notificationService.sendToUser(u.getUsername(),
                        "You have been assigned to Report #" + saved.getId(), saved));
            }

            // Notify responder role to prompt readiness if assignment implies forthcoming
            // action
            notificationService.sendNotification(
                    new org.rrc.disaster_response_system.entity.Notification(
                            "Officer assigned for report #" + saved.getId() + ": responders standby.",
                            User.Role.FIELD_RESPONDER.name(),
                            saved));
            return saved;
        }
        return null;
    }

    // ✅ Officer assigns responder to handle field response with assignment details
    public DisasterReport assignResponder(Long reportId, User responder, String assignmentNotes,
            DisasterReport.Priority priority) {
        Optional<DisasterReport> reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isEmpty()) {
            throw new IllegalArgumentException("Report not found with ID: " + reportId);
        }

        DisasterReport report = reportOpt.get();

        // Fetch full User entity if only ID is provided
        if (responder.getUsername() == null) {
            Optional<User> userOpt = userRepository.findById(responder.getId());
            if (userOpt.isEmpty()) {
                throw new IllegalArgumentException("Responder not found with ID: " + responder.getId());
            }
            responder = userOpt.get();
        }

        // Validation: Responder must have FIELD_RESPONDER role
        boolean hasResponderRole = responder.getRoles().stream()
                .anyMatch(role -> role == User.Role.FIELD_RESPONDER);
        if (!hasResponderRole) {
            throw new IllegalArgumentException("User must have FIELD_RESPONDER role to be assigned");
        }

        // Validation: Report should be in VERIFIED or RESPONDING status for assignment
        if (report.getStatus() != DisasterReport.Status.VERIFIED &&
                report.getStatus() != DisasterReport.Status.RESPONDING) {
            throw new IllegalStateException(
                    "Report must be VERIFIED or RESPONDING to assign responder. Current status: " + report.getStatus());
        }

        // Set assignment details
        report.setResponder(responder);
        report.setAssignedAt(LocalDateTime.now());
        report.setAssignmentNotes(assignmentNotes);
        report.setPriority(priority != null ? priority : DisasterReport.Priority.NORMAL);

        // Auto-update status to RESPONDING if currently VERIFIED
        if (report.getStatus() == DisasterReport.Status.VERIFIED) {
            report.setStatus(DisasterReport.Status.RESPONDING);
        }

        DisasterReport saved = reportRepository.save(report);
        messagingTemplate.convertAndSend("/topic/reports", saved);

        // Send targeted notification to the assigned responder
        String priorityLabel = saved.getPriority() == DisasterReport.Priority.URGENT ? " [URGENT]"
                : saved.getPriority() == DisasterReport.Priority.HIGH ? " [HIGH PRIORITY]" : "";

        // Notify specific responder
        notificationService.sendToUser(responder.getUsername(),
                "Task Assigned" + priorityLabel + ": Report #" + saved.getId() + " (" + saved.getDisasterType() + " at "
                        + saved.getLocation() + ")" +
                        (assignmentNotes != null && !assignmentNotes.isBlank() ? ". Notes: " + assignmentNotes : ""),
                saved);
        return saved;
    }

    // ✅ Legacy method for backward compatibility
    public DisasterReport assignResponder(Long reportId, User responder) {
        return assignResponder(reportId, responder, null, DisasterReport.Priority.NORMAL);
    }

    // ✅ Responder accepts the assigned task
    public DisasterReport acceptTask(Long reportId, Long responderId) {
        Optional<DisasterReport> reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isEmpty()) {
            throw new IllegalArgumentException("Report not found with ID: " + reportId);
        }

        DisasterReport report = reportOpt.get();

        // Validation: Must be assigned to this responder
        if (report.getResponder() == null || !report.getResponder().getId().equals(responderId)) {
            throw new AccessDeniedException("This task is not assigned to you");
        }

        // Validation: Must be in RESPONDING status
        if (report.getStatus() != DisasterReport.Status.RESPONDING) {
            throw new IllegalStateException("Task cannot be accepted in current status: " + report.getStatus());
        }

        // Validation: Not already accepted
        if (report.getAcceptedAt() != null) {
            throw new IllegalStateException("Task already accepted");
        }

        report.setAcceptedAt(LocalDateTime.now());
        DisasterReport saved = reportRepository.save(report);
        messagingTemplate.convertAndSend("/topic/reports", saved);

        // Notify officer that responder accepted the task
        notificationService.sendNotification(
                new org.rrc.disaster_response_system.entity.Notification(
                        "Responder " + saved.getResponder().getFullName() + " accepted task for Report #"
                                + saved.getId(),
                        User.Role.DISASTER_OFFICER.name(),
                        saved));

        return saved;
    }

    // ✅ Responder updates task status (with completion tracking)
    public DisasterReport updateTaskStatus(Long reportId, DisasterReport.Status status, Long responderId) {
        Optional<DisasterReport> reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isEmpty()) {
            throw new IllegalArgumentException("Report not found with ID: " + reportId);
        }

        DisasterReport report = reportOpt.get();

        // Validation: Must be assigned to this responder
        if (report.getResponder() == null || !report.getResponder().getId().equals(responderId)) {
            throw new AccessDeniedException("This task is not assigned to you");
        }

        // Validation: Status transition must be valid
        if (!isValidTransition(report.getStatus(), status)) {
            throw new IllegalStateException("Invalid status transition from " + report.getStatus() + " to " + status);
        }

        // Responders can only move to RESOLVED from RESPONDING
        if (status != DisasterReport.Status.RESOLVED) {
            throw new AccessDeniedException("Responders can only update status to RESOLVED");
        }

        report.setStatus(status);
        report.setCompletedAt(LocalDateTime.now());

        DisasterReport saved = reportRepository.save(report);
        messagingTemplate.convertAndSend("/topic/reports", saved);

        // Notify officers and admins
        notificationService.sendNotification(
                new org.rrc.disaster_response_system.entity.Notification(
                        "Report #" + saved.getId() + " completed by " + saved.getResponder().getFullName(),
                        User.Role.DISASTER_OFFICER.name(),
                        saved));

        return saved;
    }

    // ✅ Delete report (admin privilege)
    public void deleteReport(Long id) {
        reportRepository.deleteById(id);
    }

    // ✅ Get all reports by region
    public List<DisasterReport> getReportsByRegion(Long regionId) {
        return reportRepository.findByRegion_Id(regionId);
    }

    // ✅ Get reports by citizen (reporter)
    public List<DisasterReport> getReportsByReporter(String reporter) {
        return reportRepository.findByReporter(reporter);
    }

    // ✅ Get reports by responder
    public List<DisasterReport> getReportsByResponder(Long responderId) {
        return reportRepository.findByResponder_Id(responderId);
    }

    // ✅ Analytics helpers
    public Map<String, Long> countsByStatus() {
        return reportRepository.countGroupedByStatus().stream()
                .collect(Collectors.toMap(
                        row -> ((DisasterReport.Status) row[0]).name(),
                        row -> (Long) row[1]));
    }

    public Map<String, Long> countsByType() {
        return reportRepository.countGroupedByType().stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]));
    }

    public Map<String, Long> countsByRegion() {
        return reportRepository.countGroupedByRegion().stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]));
    }

    // Suggest similar reports within 30 minutes and ~1km
    public List<DisasterReport> findSimilar(Double lat, Double lon, String type) {
        if (lat == null || lon == null)
            return List.of();
        LocalDateTime windowEnd = LocalDateTime.now();
        LocalDateTime windowStart = windowEnd.minusMinutes(30);
        double delta = 0.01;
        return reportRepository.findPotentialDuplicates(lat, lon, delta, windowStart, windowEnd)
                .stream()
                .filter(r -> type == null || type.equalsIgnoreCase(r.getDisasterType()))
                .collect(Collectors.toList());
    }

    // ✅ Helper method to get user by username
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    private boolean isValidTransition(DisasterReport.Status from, DisasterReport.Status to) {
        if (from == to)
            return true;

        // Allow backward transitions for corrections (except from CLOSED)
        // Forward transitions follow the lifecycle: RECEIVED -> VERIFIED -> RESPONDING
        // -> RESOLVED -> CLOSED
        return switch (from) {
            case RECEIVED -> to == DisasterReport.Status.VERIFIED;
            case VERIFIED -> to == DisasterReport.Status.RESPONDING || to == DisasterReport.Status.RECEIVED;
            case RESPONDING -> to == DisasterReport.Status.RESOLVED || to == DisasterReport.Status.VERIFIED;
            case RESOLVED -> to == DisasterReport.Status.CLOSED || to == DisasterReport.Status.RESPONDING;
            case CLOSED -> false; // CLOSED is final, no transitions allowed
        };
    }
}