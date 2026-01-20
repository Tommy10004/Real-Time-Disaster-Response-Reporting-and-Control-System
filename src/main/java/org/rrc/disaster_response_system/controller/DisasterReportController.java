package org.rrc.disaster_response_system.controller;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.entity.User;
import org.rrc.disaster_response_system.service.DisasterReportService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "*")
public class DisasterReportController {

    private final DisasterReportService reportService;

    public DisasterReportController(DisasterReportService reportService) {
        this.reportService = reportService;
    }

    // ✅ Create new report (any authenticated role can submit, including CITIZEN)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @PostMapping
    public DisasterReport createReport(@RequestBody DisasterReport report, Authentication auth) {
        // Ensure reporter attribution if not provided
        if (report.getReporter() == null && auth != null) {
            report.setReporter(auth.getName());
        }
        return reportService.createReport(report);
    }

    // ✅ Get all reports (restricted to Officer & Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping
    public List<DisasterReport> getAllReports() {
        return reportService.getAllReports();
    }

    // ✅ Get all reports for incident map (all authenticated users can view)
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/public")
    public List<DisasterReport> getPublicReports() {
        return reportService.getAllReports();
    }

    // ✅ Update report status (Responder, Officer, Admin) – service enforces transition per role
    @PreAuthorize("hasAnyRole('FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @PutMapping("/{id}/status")
    public DisasterReport updateStatus(@PathVariable Long id, @RequestParam String status) {
        DisasterReport.Status s = DisasterReport.Status.valueOf(status.toUpperCase());
        return reportService.updateStatus(id, s);
    }

    // ✅ Assign officer (Officer or Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @PutMapping("/{id}/assign-officer")
    public DisasterReport assignOfficer(@PathVariable Long id, @RequestBody User officer) {
        return reportService.assignOfficer(id, officer);
    }

    // ✅ Assign responder with task details (Officer or Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @PostMapping("/{id}/assign-task")
    public ResponseEntity<?> assignTask(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            Long responderId = Long.valueOf(payload.get("responderId").toString());
            String notes = payload.getOrDefault("assignmentNotes", "").toString();
            String priorityStr = payload.getOrDefault("priority", "NORMAL").toString();
            
            DisasterReport.Priority priority;
            try {
                priority = DisasterReport.Priority.valueOf(priorityStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                priority = DisasterReport.Priority.NORMAL;
            }
            
            // Create minimal user object - the service will fetch the full user
            User responder = new User();
            responder.setId(responderId);
            // Optionally set a dummy username if the service needs it for validation
            // responder.setUsername("temp"); 
            
            DisasterReport assigned = reportService.assignResponder(id, responder, notes, priority);
            return ResponseEntity.ok(assigned);
        } catch (IllegalArgumentException | IllegalStateException | AccessDeniedException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (Exception e) {
            // Catch any other unexpected exceptions
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to assign responder: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }
    
    // ✅ Legacy assign responder endpoint (Officer or Admin) - for backward compatibility
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @PutMapping("/{id}/assign-responder")
    public DisasterReport assignResponder(@PathVariable Long id, @RequestBody User responder) {
        return reportService.assignResponder(id, responder);
    }
    
    // ✅ Responder accepts assigned task
    @PreAuthorize("hasRole('FIELD_RESPONDER')")
    @PostMapping("/{id}/accept-task")
    public ResponseEntity<?> acceptTask(@PathVariable Long id, Authentication auth) {
        try {
            // Get current user from auth - Spring Security uses username as principal
            String username = auth.getName();
            // We need to get User ID from username - using a helper method
            User currentUser = reportService.getUserByUsername(username);
            if (currentUser == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "User not found in system");
                return ResponseEntity.status(404).body(error);
            }
            
            // Additional check: ensure user is actually a responder
            boolean isResponder = currentUser.getRoles().stream()
                .anyMatch(role -> role == User.Role.FIELD_RESPONDER);
            if (!isResponder) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "User does not have responder role");
                return ResponseEntity.status(403).body(error);
            }
            
            DisasterReport accepted = reportService.acceptTask(id, currentUser.getId());
            return ResponseEntity.ok(accepted);
        } catch (IllegalArgumentException | IllegalStateException | AccessDeniedException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Unexpected error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }
    
    // ✅ Responder updates task status
    @PreAuthorize("hasRole('FIELD_RESPONDER')")
    @PutMapping("/{id}/task-status")
    public ResponseEntity<?> updateTaskStatus(@PathVariable Long id, 
                                              @RequestParam String status, 
                                              Authentication auth) {
        try {
            DisasterReport.Status newStatus = DisasterReport.Status.valueOf(status.toUpperCase());
            String username = auth.getName();
            User currentUser = reportService.getUserByUsername(username);
            if (currentUser == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "User not found in system");
                return ResponseEntity.status(404).body(error);
            }
            
            // Additional check: ensure user is actually a responder
            boolean isResponder = currentUser.getRoles().stream()
                .anyMatch(role -> role == User.Role.FIELD_RESPONDER);
            if (!isResponder) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "User does not have responder role");
                return ResponseEntity.status(403).body(error);
            }
            
            DisasterReport updated = reportService.updateTaskStatus(id, newStatus, currentUser.getId());
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException | IllegalStateException | AccessDeniedException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Unexpected error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    // ✅ Delete report (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void deleteReport(@PathVariable Long id) {
        reportService.deleteReport(id);
    }

    // ✅ Get reports by region (Officer & Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping("/region/{regionId}")
    public List<DisasterReport> getReportsByRegion(@PathVariable Long regionId) {
        return reportService.getReportsByRegion(regionId);
    }

    // ✅ Get reports by reporter (self or admin/officer override)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @GetMapping("/by-reporter")
    public List<DisasterReport> getReportsByReporter(@RequestParam String reporter, Authentication auth) {
        // Citizens & responders can only fetch their own reports
        if (auth != null && reporter != null && !auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_DISASTER_OFFICER"))) {
            if (!auth.getName().equalsIgnoreCase(reporter)) {
                return List.of();
            }
        }
        return reportService.getReportsByReporter(reporter);
    }

    // ✅ Convenience endpoint for authenticated user's own reports
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @GetMapping("/my")
    public List<DisasterReport> myReports(Authentication auth) {
        if (auth == null) return List.of();
        return reportService.getReportsByReporter(auth.getName());
    }

    // ✅ Responder: Get reports assigned to them (Responder, Officer, Admin)
    @PreAuthorize("hasAnyRole('FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @GetMapping("/by-responder")
    public List<DisasterReport> getReportsByResponder(@RequestParam Long responderId) {
        return reportService.getReportsByResponder(responderId);
    }

    // ✅ Analytics: counts grouped by status (Officer & Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping("/stats/status")
    public Map<String, Long> getCountsByStatus() {
        return reportService.countsByStatus();
    }

    // ✅ Analytics: counts grouped by type (Officer & Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping("/stats/type")
    public Map<String, Long> getCountsByType() {
        return reportService.countsByType();
    }

    // ✅ Analytics: counts grouped by region (Officer & Admin)
    @PreAuthorize("hasAnyRole('DISASTER_OFFICER','ADMIN')")
    @GetMapping("/stats/region")
    public Map<String, Long> getCountsByRegion() {
        return reportService.countsByRegion();
    }

    // ✅ Create report with media (any authenticated role, primarily CITIZEN)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @PostMapping(path = "/with-media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createReportWithMedia(@RequestParam String disasterType,
                                                   @RequestParam(required = false) String description,
                                                   @RequestParam(required = false) String location,
                                                   @RequestParam(required = false) Double latitude,
                                                   @RequestParam(required = false) Double longitude,
                                                   @RequestParam(required = false) String severity,
                                                   @RequestParam(required = false) String reporter,
                                                   @RequestPart(required = false) MultipartFile file,
                                                   Authentication auth) throws Exception {
        DisasterReport report = new DisasterReport();
        report.setDisasterType(disasterType);
        report.setDescription(description);
        report.setLocation(location);
        report.setLatitude(latitude);
        report.setLongitude(longitude);
        if(severity != null && !severity.isBlank()){
            try { report.setSeverity(DisasterReport.Severity.valueOf(severity.toUpperCase())); } catch(Exception e){}
        }
        // Auto-assign reporter from authentication if not explicitly provided
        report.setReporter(reporter != null && !reporter.isBlank() ? reporter : (auth != null ? auth.getName() : null));

        if (file != null && !file.isEmpty()) {
            // Basic validation: type and size (<= 10MB)
            long maxSize = 10L * 1024 * 1024;
            if (file.getSize() > maxSize) throw new IllegalArgumentException("File too large (max 10MB)");
            String contentType = file.getContentType() != null ? file.getContentType() : "";
            if (!(contentType.startsWith("image/") || contentType.equals("video/mp4"))) {
                throw new IllegalArgumentException("Unsupported file type");
            }
            Path uploadDir = Paths.get("uploads");
            if (!Files.exists(uploadDir)) Files.createDirectories(uploadDir);
            String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
            String sanitized = original.replaceAll("[^a-zA-Z0-9._-]", "_");
            String filename = System.currentTimeMillis() + "_" + sanitized;
            Path target = uploadDir.resolve(filename).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            report.setMediaPath("/uploads/" + filename);
        }

        try {
            DisasterReport created = reportService.createReport(report);
            return ResponseEntity.ok(created);
        } catch (IllegalStateException dup) {
            // Duplicate detected; return HTTP 409 with message
            Map<String, Object> body = new HashMap<>();
            body.put("error", dup.getMessage());
            body.put("duplicates", reportService.findSimilar(latitude, longitude, disasterType));
            return ResponseEntity.status(409).body(body);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to create report: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    // ✅ Suggest similar incidents (any authenticated role)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @GetMapping("/similar")
    public List<DisasterReport> findSimilar(@RequestParam Double lat,
                                            @RequestParam Double lon,
                                            @RequestParam(required = false) String type) {
        return reportService.findSimilar(lat, lon, type);
    }

    // ✅ Explicit duplicate pre-check endpoint (any authenticated role)
    @PreAuthorize("hasAnyRole('CITIZEN','FIELD_RESPONDER','DISASTER_OFFICER','ADMIN')")
    @GetMapping("/check-duplicate")
    public Map<String, Object> checkDuplicate(@RequestParam Double lat,
                                              @RequestParam Double lon,
                                              @RequestParam String type) {
        List<DisasterReport> similars = reportService.findSimilar(lat, lon, type);
        boolean exists = !similars.isEmpty();
        Map<String, Object> res = new HashMap<>();
        res.put("duplicate", exists);
        res.put("similarReports", similars);
        return res;
    }
}

