package com.recovery.crm.repository;

import com.recovery.crm.entity.DailyExcelBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DailyExcelBatchRepository extends JpaRepository<DailyExcelBatch, Long> {
    List<DailyExcelBatch> findAllByOrderByUploadedAtDesc();
    Optional<DailyExcelBatch> findFirstByFileHashAndStatusNotOrderByUploadedAtDesc(String fileHash, String status);
    Optional<DailyExcelBatch> findFirstByFileHashAndStatusOrderByUploadedAtDesc(String fileHash, String status);
}
