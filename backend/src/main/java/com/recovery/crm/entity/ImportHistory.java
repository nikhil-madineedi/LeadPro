package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "import_history")
public class ImportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_path", length = 500)
    private String storedFilePath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id")
    private Employee uploadedByUser;

    @Column(name = "file_hash", length = 64)
    private String fileHash;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "upload_date", nullable = false)
    private LocalDateTime uploadDate;

    @Column(name = "uploaded_by", length = 150)
    private String uploadedBy;

    @Column(name = "total_records", nullable = false)
    private Integer totalRecords;

    @Column(name = "n1_count", nullable = false)
    private Integer n1Count = 0;

    @Column(name = "n2_count", nullable = false)
    private Integer n2Count = 0;

    @Column(name = "n3_count", nullable = false)
    private Integer n3Count = 0;

    @Column(name = "successful_records", nullable = false)
    private Integer successfulRecords;

    @Column(name = "excluded_records", nullable = false)
    private Integer excludedRecords = 0;

    @Column(name = "failed_records", nullable = false)
    private Integer failedRecords;

    @Column(name = "auto_assigned_records", nullable = false)
    private Integer autoAssignedRecords = 0;

    @Column(name = "flagged_records", nullable = false)
    private Integer flaggedRecords = 0;

    @Column(name = "duplicate_skipped_records", nullable = false)
    private Integer duplicateSkippedRecords = 0;

    @Column(name = "total_columns", nullable = false)
    private Integer totalColumns;

    @Column(name = "import_status", nullable = false, length = 40)
    private String importStatus;

    @Column(name = "original_headers_json", columnDefinition = "LONGTEXT")
    private String originalHeadersJson;

    @Column(name = "error_summary_json", columnDefinition = "LONGTEXT")
    private String errorSummaryJson;

    @PrePersist
    protected void onCreate() {
        if (this.uploadDate == null) {
            this.uploadDate = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getFileHash() {
        return fileHash;
    }

    public void setFileHash(String fileHash) {
        this.fileHash = fileHash;
    }

    public Long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(Long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public LocalDateTime getUploadDate() {
        return uploadDate;
    }

    public void setUploadDate(LocalDateTime uploadDate) {
        this.uploadDate = uploadDate;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(String uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public Integer getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(Integer totalRecords) {
        this.totalRecords = totalRecords;
    }

    public Integer getN1Count() {
        return n1Count;
    }

    public void setN1Count(Integer n1Count) {
        this.n1Count = n1Count;
    }

    public Integer getN2Count() {
        return n2Count;
    }

    public void setN2Count(Integer n2Count) {
        this.n2Count = n2Count;
    }

    public Integer getN3Count() {
        return n3Count;
    }

    public void setN3Count(Integer n3Count) {
        this.n3Count = n3Count;
    }

    public Integer getSuccessfulRecords() {
        return successfulRecords;
    }

    public void setSuccessfulRecords(Integer successfulRecords) {
        this.successfulRecords = successfulRecords;
    }

    public Integer getExcludedRecords() {
        return excludedRecords;
    }

    public void setExcludedRecords(Integer excludedRecords) {
        this.excludedRecords = excludedRecords;
    }

    public Integer getFailedRecords() {
        return failedRecords;
    }

    public void setFailedRecords(Integer failedRecords) {
        this.failedRecords = failedRecords;
    }

    public Integer getTotalColumns() {
        return totalColumns;
    }

    public void setTotalColumns(Integer totalColumns) {
        this.totalColumns = totalColumns;
    }

    public String getImportStatus() {
        return importStatus;
    }

    public void setImportStatus(String importStatus) {
        this.importStatus = importStatus;
    }

    public String getOriginalHeadersJson() {
        return originalHeadersJson;
    }

    public void setOriginalHeadersJson(String originalHeadersJson) {
        this.originalHeadersJson = originalHeadersJson;
    }

    public String getErrorSummaryJson() {
        return errorSummaryJson;
    }

    public void setErrorSummaryJson(String errorSummaryJson) {
        this.errorSummaryJson = errorSummaryJson;
    }

    public String getStoredFilePath() {
        return storedFilePath;
    }

    public void setStoredFilePath(String storedFilePath) {
        this.storedFilePath = storedFilePath;
    }

    public Employee getUploadedByUser() {
        return uploadedByUser;
    }

    public void setUploadedByUser(Employee uploadedByUser) {
        this.uploadedByUser = uploadedByUser;
    }

    public Integer getAutoAssignedRecords() {
        return autoAssignedRecords;
    }

    public void setAutoAssignedRecords(Integer autoAssignedRecords) {
        this.autoAssignedRecords = autoAssignedRecords;
    }

    public Integer getFlaggedRecords() {
        return flaggedRecords;
    }

    public void setFlaggedRecords(Integer flaggedRecords) {
        this.flaggedRecords = flaggedRecords;
    }

    public Integer getDuplicateSkippedRecords() {
        return duplicateSkippedRecords;
    }

    public void setDuplicateSkippedRecords(Integer duplicateSkippedRecords) {
        this.duplicateSkippedRecords = duplicateSkippedRecords;
    }
}
