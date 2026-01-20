package org.rrc.disaster_response_system.repository;

import org.rrc.disaster_response_system.entity.DisasterReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface DisasterReportRepository extends JpaRepository<DisasterReport, Long> {

    List<DisasterReport> findByStatus(DisasterReport.Status status);

    List<DisasterReport> findByAssignedOfficer_Id(Long officerId);

    List<DisasterReport> findByResponder_Id(Long responderId);

    List<DisasterReport> findByRegion_Id(Long regionId);

    List<DisasterReport> findByReporter(String reporter);

    // Analytics: counts by status
    @Query("SELECT r.status, COUNT(r) FROM DisasterReport r GROUP BY r.status")
    List<Object[]> countGroupedByStatus();

    // Analytics: counts by disaster type
    @Query("SELECT r.disasterType, COUNT(r) FROM DisasterReport r GROUP BY r.disasterType")
    List<Object[]> countGroupedByType();

    // Analytics: counts by region name (null-safe using COALESCE)
    @Query("SELECT COALESCE(r.region.name, 'Unassigned'), COUNT(r) FROM DisasterReport r GROUP BY r.region.name")
    List<Object[]> countGroupedByRegion();

    // Analytics: counts by severity
    @Query("SELECT r.severity, COUNT(r) FROM DisasterReport r GROUP BY r.severity")
    List<Object[]> countGroupedBySeverity();

    // Fetch reports since a start time (for timeseries aggregation in service layer)
    List<DisasterReport> findByReportedAtGreaterThanEqual(LocalDateTime start);

    // Potential duplicates within time window (bounding-box search) - more efficient than scanning all
    @Query("SELECT r FROM DisasterReport r WHERE r.reportedAt BETWEEN :start AND :end AND ABS(r.latitude - :lat) < :delta AND ABS(r.longitude - :lon) < :delta")
    List<DisasterReport> findPotentialDuplicates(@Param("lat") Double lat,
                                                 @Param("lon") Double lon,
                                                 @Param("delta") Double delta,
                                                 @Param("start") LocalDateTime start,
                                                 @Param("end") LocalDateTime end);
}
