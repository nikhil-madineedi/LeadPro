package com.recovery.crm.repository;

import com.recovery.crm.entity.DailyCollectionTrackerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DailyCollectionTrackerRepository extends JpaRepository<DailyCollectionTrackerEntry, Long> {
    List<DailyCollectionTrackerEntry> findByReportingDateOrderByIdAsc(LocalDate reportingDate);
    List<DailyCollectionTrackerEntry> findByDailyBatchIdOrderByIdAsc(Long dailyBatchId);
    List<DailyCollectionTrackerEntry> findAllByOrderByReportingDateDescIdAsc();
    List<DailyCollectionTrackerEntry> findByIsCurrentTrueOrderByTrackerDateAscIdAsc();
    List<DailyCollectionTrackerEntry> findByReportMonthAndIsCurrentTrueOrderByTrackerDateAscIdAsc(String reportMonth);
    List<DailyCollectionTrackerEntry> findByTrackerDateAndIsCurrentTrueOrderByVersionNumberDesc(LocalDate trackerDate);
    List<DailyCollectionTrackerEntry> findByTrackerDateOrderByVersionNumberDescCreatedAtDesc(LocalDate trackerDate);
    void deleteByReportingDate(LocalDate reportingDate);
}
