package com.recovery.crm.repository;

import com.recovery.crm.entity.OcbcPerformanceRow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OcbcPerformanceRowRepository extends JpaRepository<OcbcPerformanceRow, Long> {
    List<OcbcPerformanceRow> findByReportIdOrderByRowOrderAsc(Long reportId);
}
