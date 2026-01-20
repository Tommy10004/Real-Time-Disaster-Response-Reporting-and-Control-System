package org.rrc.disaster_response_system.config;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.rrc.disaster_response_system.entity.Region;
import org.rrc.disaster_response_system.repository.DisasterReportRepository;
import org.rrc.disaster_response_system.repository.RegionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final DisasterReportRepository reportRepository;
    private final RegionRepository regionRepository;

    public DataSeeder(DisasterReportRepository reportRepository, RegionRepository regionRepository) {
        this.reportRepository = reportRepository;
        this.regionRepository = regionRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        seedRegions();
        seedSampleReports();
    }

    private void seedRegions() {
        if (regionRepository.count() > 0) {
            System.out.println("✅ Regions already exist, skipping seed");
            return;
        }

        System.out.println("🌍 Seeding regions with Kigali coordinates...");

        // Kigali Districts with realistic coordinates
        List<Region> regions = List.of(
                createRegion("Gasabo", "Northern Kigali district", -1.9358, 30.1057),
                createRegion("Kicukiro", "Southern Kigali district", -1.9833, 30.1015),
                createRegion("Nyarugenge", "Central Kigali district", -1.9578, 30.0606),
                createRegion("Nyagatare", "Eastern Province", -1.2983, 30.3256),
                createRegion("Rubavu", "Western Province", -1.6764, 29.2669)
        );

        regionRepository.saveAll(regions);
        System.out.println("✅ Seeded " + regions.size() + " regions");
    }

    private Region createRegion(String name, String description, double lat, double lon) {
        Region region = new Region();
        region.setName(name);
        region.setDescription(description);
        region.setLatitude(lat);
        region.setLongitude(lon);
        return region;
    }

    private void seedSampleReports() {
        if (reportRepository.count() >= 5) {
            System.out.println("✅ Sample reports already exist, skipping seed");
            return;
        }

        System.out.println("📝 Seeding sample disaster reports...");

        Region gasabo = regionRepository.findAll().stream()
                .filter(r -> r.getName().equals("Gasabo"))
                .findFirst()
                .orElse(null);

        Region kicukiro = regionRepository.findAll().stream()
                .filter(r -> r.getName().equals("Kicukiro"))
                .findFirst()
                .orElse(null);

        Region nyarugenge = regionRepository.findAll().stream()
                .filter(r -> r.getName().equals("Nyarugenge"))
                .findFirst()
                .orElse(null);

        List<DisasterReport> reports = List.of(
                createReport("FIRE", "HIGH", "Building fire at KG 11 Ave",
                        "Large building fire reported, multiple floors affected",
                        -1.9441, 30.0924, gasabo, DisasterReport.Status.VERIFIED),

                createReport("FLOOD", "CRITICAL", "Road flooding near Nyabugogo",
                        "Heavy rainfall caused severe flooding blocking main road",
                        -1.9667, 30.0583, nyarugenge, DisasterReport.Status.RESPONDING),

                createReport("ACCIDENT", "MEDIUM", "Traffic accident at Kimironko",
                        "Multi-vehicle accident at major intersection",
                        -1.9456, 30.1263, gasabo, DisasterReport.Status.VERIFIED),

                createReport("LANDSLIDE", "HIGH", "Landslide risk in Gikondo",
                        "Heavy rains caused landslide warning in residential area",
                        -1.9925, 30.0845, kicukiro, DisasterReport.Status.RECEIVED),

                createReport("FIRE", "LOW", "Small vegetation fire near Rebero",
                        "Controlled vegetation fire being monitored",
                        -1.9683, 30.1157, gasabo, DisasterReport.Status.RESOLVED)
        );

        reportRepository.saveAll(reports);
        System.out.println("✅ Seeded " + reports.size() + " sample reports with GPS coordinates");
    }

    private DisasterReport createReport(String type, String severity, String location,
                                        String description, double lat, double lon,
                                        Region region, DisasterReport.Status status) {
        DisasterReport report = new DisasterReport();
        report.setDisasterType(type);
        report.setSeverity(DisasterReport.Severity.valueOf(severity));
        report.setLocation(location);
        report.setDescription(description);
        report.setLatitude(lat);
        report.setLongitude(lon);
        report.setRegion(region);
        report.setStatus(status);
        report.setReporter("system@rrc.gov.rw");
        report.setReportedAt(LocalDateTime.now().minusHours((long) (Math.random() * 24)));
        return report;
    }
}
