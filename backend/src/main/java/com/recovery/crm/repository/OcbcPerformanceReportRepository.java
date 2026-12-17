package com.recovery.crm.repository;

import com.recovery.crm.entity.OcbcPerformanceReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface OcbcPerformanceReportRepository extends JpaRepository<OcbcPerformanceReport, Long> {
    List<OcbcPerformanceReport> findAllByOrderByReportDateDescUploadedAtDesc();
    List<OcbcPerformanceReport> findByIsCurrentTrueOrderByReportDateAscUploadedAtDesc();
    List<OcbcPerformanceReport> findByIsCurrentTrueOrderByReportDateDescUploadedAtDesc();
    List<OcbcPerformanceReport> findByReportDateOrderByUploadedAtDesc(LocalDate reportDate);
    List<OcbcPerformanceReport> findByReportDateAndIsCurrentTrueOrderByUploadedAtDesc(LocalDate reportDate);
    List<OcbcPerformanceReport> findByReportDateOrderByVersionNumberDescUploadedAtDesc(LocalDate reportDate);
    List<OcbcPerformanceReport> findByStateIgnoreCaseOrderByReportDateDesc(String state);
}
