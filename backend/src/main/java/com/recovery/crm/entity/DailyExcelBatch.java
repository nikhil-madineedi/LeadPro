package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "daily_excel_batches")
public class DailyExcelBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_path", length = 500)
    private String storedFilePath;

    @Column(name = "file_hash", length = 128)
    private String fileHash;

    @Column(name = "uploaded_by", nullable = false, length = 150)
    private String uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @Column(name = "reporting_date")
    private java.time.LocalDate reportingDate;

    @Column(name = "has_discrepancies")
    private boolean hasDiscrepancies;

    @Column(name = "status", nullable = false, length = 40)
    private String status = "PENDING_APPROVAL"; // PENDING_APPROVAL, APPROVED, REJECTED

    @Column(name = "reviewed_by", length = 150)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "total_rows_processed")
    private int totalRowsProcessed;

    @Column(name = "updated_customers_count")
    private int updatedCustomersCount;

    @Column(name = "new_records_created_count")
    private int newRecordsCreatedCount;

    @Column(name = "payment_updates_count")
    private int paymentUpdatesCount;

    @Column(name = "new_ptps_count")
    private int newPtpsCount;

    @Column(name = "new_activities_count")
    private int newActivitiesCount;

    @Column(name = "new_bptps_count")
    private int newBptpsCount;

    @Column(name = "duplicate_records_skipped_count")
    private int duplicateRecordsSkippedCount;

    @Column(name = "unmatched_customers_count")
    private int unmatchedCustomersCount;

    @Column(name = "invalid_rows_count")
    private int invalidRowsCount;

    @Column(name = "manual_review_count")
    private int manualReviewCount;

    @Column(name = "unchanged_records_count")
    private int unchangedCount;

    @Column(name = "modified_records_count")
    private int modifiedCount;

    @Column(name = "identical_file")
    private boolean identicalFile;

    @Column(name = "change_summary_json", columnDefinition = "LONGTEXT")
    private String changeSummaryJson;

    @Column(name = "detected_headers_json", columnDefinition = "LONGTEXT")
    private String detectedHeadersJson;

    @Column(name = "staged_rows_json", columnDefinition = "LONGTEXT")
    private String stagedRowsJson;

    @Column(name = "sheets_detected_json", columnDefinition = "LONGTEXT")
    private String sheetsDetectedJson;

    @Column(name = "reconciliation_json", columnDefinition = "LONGTEXT")
    private String reconciliationJson;

    @Column(name = "daily_tracker_json", columnDefinition = "LONGTEXT")
    private String dailyTrackerJson;

    @Column(name = "ocbc_preview_json", columnDefinition = "LONGTEXT")
    private String ocbcPreviewJson;

    @PrePersist
    protected void onCreate() {
        if (this.uploadedAt == null) {
            this.uploadedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }

    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public int getTotalRowsProcessed() { return totalRowsProcessed; }
    public void setTotalRowsProcessed(int totalRowsProcessed) { this.totalRowsProcessed = totalRowsProcessed; }

    public int getUpdatedCustomersCount() { return updatedCustomersCount; }
    public void setUpdatedCustomersCount(int updatedCustomersCount) { this.updatedCustomersCount = updatedCustomersCount; }

    public int getNewRecordsCreatedCount() { return newRecordsCreatedCount; }
    public void setNewRecordsCreatedCount(int newRecordsCreatedCount) { this.newRecordsCreatedCount = newRecordsCreatedCount; }

    public int getPaymentUpdatesCount() { return paymentUpdatesCount; }
    public void setPaymentUpdatesCount(int paymentUpdatesCount) { this.paymentUpdatesCount = paymentUpdatesCount; }

    public int getNewPtpsCount() { return newPtpsCount; }
    public void setNewPtpsCount(int newPtpsCount) { this.newPtpsCount = newPtpsCount; }

    public int getNewActivitiesCount() { return newActivitiesCount; }
    public void setNewActivitiesCount(int newActivitiesCount) { this.newActivitiesCount = newActivitiesCount; }

    public int getNewBptpsCount() { return newBptpsCount; }
    public void setNewBptpsCount(int newBptpsCount) { this.newBptpsCount = newBptpsCount; }

    public int getDuplicateRecordsSkippedCount() { return duplicateRecordsSkippedCount; }
    public void setDuplicateRecordsSkippedCount(int duplicateRecordsSkippedCount) { this.duplicateRecordsSkippedCount = duplicateRecordsSkippedCount; }

    public int getUnmatchedCustomersCount() { return unmatchedCustomersCount; }
    public void setUnmatchedCustomersCount(int unmatchedCustomersCount) { this.unmatchedCustomersCount = unmatchedCustomersCount; }

    public int getInvalidRowsCount() { return invalidRowsCount; }
    public void setInvalidRowsCount(int invalidRowsCount) { this.invalidRowsCount = invalidRowsCount; }

    public int getManualReviewCount() { return manualReviewCount; }
    public void setManualReviewCount(int manualReviewCount) { this.manualReviewCount = manualReviewCount; }

    public String getDetectedHeadersJson() { return detectedHeadersJson; }
    public void setDetectedHeadersJson(String detectedHeadersJson) { this.detectedHeadersJson = detectedHeadersJson; }

    public String getStagedRowsJson() { return stagedRowsJson; }
    public void setStagedRowsJson(String stagedRowsJson) { this.stagedRowsJson = stagedRowsJson; }

    public java.time.LocalDate getReportingDate() { return reportingDate; }
    public void setReportingDate(java.time.LocalDate reportingDate) { this.reportingDate = reportingDate; }

    public boolean isHasDiscrepancies() { return hasDiscrepancies; }
    public void setHasDiscrepancies(boolean hasDiscrepancies) { this.hasDiscrepancies = hasDiscrepancies; }

    public String getSheetsDetectedJson() { return sheetsDetectedJson; }
    public void setSheetsDetectedJson(String sheetsDetectedJson) { this.sheetsDetectedJson = sheetsDetectedJson; }

    public String getReconciliationJson() { return reconciliationJson; }
    public void setReconciliationJson(String reconciliationJson) { this.reconciliationJson = reconciliationJson; }

    public String getDailyTrackerJson() { return dailyTrackerJson; }
    public void setDailyTrackerJson(String dailyTrackerJson) { this.dailyTrackerJson = dailyTrackerJson; }

    public String getOcbcPreviewJson() { return ocbcPreviewJson; }
    public void setOcbcPreviewJson(String ocbcPreviewJson) { this.ocbcPreviewJson = ocbcPreviewJson; }

    public int getUnchangedCount() { return unchangedCount; }
    public void setUnchangedCount(int unchangedCount) { this.unchangedCount = unchangedCount; }

    public int getModifiedCount() { return modifiedCount; }
    public void setModifiedCount(int modifiedCount) { this.modifiedCount = modifiedCount; }

    public boolean isIdenticalFile() { return identicalFile; }
    public void setIdenticalFile(boolean identicalFile) { this.identicalFile = identicalFile; }

    public String getChangeSummaryJson() { return changeSummaryJson; }
    public void setChangeSummaryJson(String changeSummaryJson) { this.changeSummaryJson = changeSummaryJson; }
}
