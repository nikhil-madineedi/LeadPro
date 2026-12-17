package com.recovery.crm.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ImportHistoryDto {
    private Long id;
    private String originalFileName;
    private Long fileSizeBytes;
    private LocalDateTime uploadDate;
    private String uploadedBy;
    private Integer totalRecords;
    private Integer n1Count;
    private Integer n2Count;
    private Integer n3Count;
    private Integer successfulRecords;
    private Integer excludedRecords;
    private Integer failedRecords;
    private Integer autoAssignedRecords;
    private Integer flaggedRecords;
    private Integer duplicateSkippedRecords;
    private Integer totalColumns;
    private String importStatus;
    private List<String> originalHeaders;
    private List<RowErrorDto> errors;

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

    public List<String> getOriginalHeaders() {
        return originalHeaders;
    }

    public void setOriginalHeaders(List<String> originalHeaders) {
        this.originalHeaders = originalHeaders;
    }

    public List<RowErrorDto> getErrors() {
        return errors;
    }

    public void setErrors(List<RowErrorDto> errors) {
        this.errors = errors;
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
