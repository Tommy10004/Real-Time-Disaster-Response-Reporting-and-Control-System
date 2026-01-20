package org.rrc.disaster_response_system.controller;

import jakarta.annotation.PostConstruct;
import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.service.DisasterReportService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class ViewController {

    private final DisasterReportService reportService;

    public ViewController(DisasterReportService reportService) {
        this.reportService = reportService;
    }

    @PostConstruct
    public void init() {
        System.out.println("✅ ViewController loaded successfully!");
    }

    // ✅ Landing page route
    @GetMapping("/")
    public String home() {
        return "landing";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication auth) {
        System.out.println("✅ /dashboard endpoint called!");

        String username = auth != null ? auth.getName() : "Guest";
        model.addAttribute("username", username);

        List<DisasterReport> all = reportService.getAllReports();

        List<DisasterReport> approved = all.stream()
                .filter(r -> r.getStatus() != DisasterReport.Status.RECEIVED)
                .collect(Collectors.toList());

        long received = all.stream().filter(r -> r.getStatus() == DisasterReport.Status.RECEIVED).count();
        long verified = approved.stream().filter(r -> r.getStatus() == DisasterReport.Status.VERIFIED).count();
        long responding = approved.stream().filter(r -> r.getStatus() == DisasterReport.Status.RESPONDING).count();
        long resolved = approved.stream().filter(r -> r.getStatus() == DisasterReport.Status.RESOLVED).count();

        model.addAttribute("cards", List.of(
                Map.of("title", "Pending Review", "value", String.valueOf(received)),
                Map.of("title", "Verified", "value", String.valueOf(verified)),
                Map.of("title", "Responding", "value", String.valueOf(responding)),
                Map.of("title", "Resolved", "value", String.valueOf(resolved))));

        List<Map<String, Object>> recent = approved.stream()
                .sorted(Comparator.comparing(DisasterReport::getReportedAt).reversed())
                .limit(10)
                .map(r -> {
                    java.util.Map<String, Object> m = new java.util.HashMap<>();
                    m.put("id", r.getId());
                    m.put("location", r.getLocation());
                    m.put("type", r.getDisasterType());
                    m.put("status", r.getStatus().name());
                    m.put("latitude", r.getLatitude());
                    m.put("longitude", r.getLongitude());
                    return m;
                })
                .collect(Collectors.toList());

        model.addAttribute("recentReports", recent);
        return "dashboard";
    }

    @GetMapping("/reports")
    public String reports() {
        return "reports";
    }

    @GetMapping("/responders")
    public String responders() {
        return "responders";
    }

    @GetMapping("/regions")
    public String regions() {
        return "regions";
    }

    @GetMapping("/notifications")
    public String notifications() {
        return "notifications";
    }

    @GetMapping("/users")
    public String users() {
        return "users";
    }

    @GetMapping("/incident-map")
    public String incidentMap() {
        return "incident-map";
    }

    @GetMapping("/report-submit")
    public String reportSubmit() {
        return "report-submit";
    }

    @GetMapping("/my-reports")
    public String myReports() {
        return "my-reports";
    }

    @GetMapping("/review-reports")
    public String reviewReports() {
        return "review-reports";
    }

    @GetMapping("/responder-dashboard")
    public String responderDashboard() {
        return "responder-dashboard";
    }

    @GetMapping("/analytics")
    public String analytics() {
        return "analytics";
    }

    // /settings and /login are handled by SettingsController and AuthController
    // respectively
}
