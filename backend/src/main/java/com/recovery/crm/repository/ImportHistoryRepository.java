package com.recovery.crm.repository;

import com.recovery.crm.entity.ImportHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImportHistoryRepository extends JpaRepository<ImportHistory, Long> {
    List<ImportHistory> findAllByOrderByUploadDateDesc();
    List<ImportHistory> findTop5ByOrderByUploadDateDesc();
    Optional<ImportHistory> findFirstByFileHashAndImportStatusNotOrderByUploadDateDesc(String fileHash, String excludedStatus);
    Optional<ImportHistory> findFirstByOriginalFileNameIgnoreCaseAndImportStatusNotOrderByUploadDateDesc(String fileName, String excludedStatus);
}
