package com.recovery.crm.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ExcelUploadResponseDto {
    private Long importId;
    private String fileName;
    private LocalDateTime uploadDate;
    private int totalRecords;
    private int n1Count;
    private int n2Count;
    private int n3Count;
    private int successfulRecords;
    private int excludedRecords;
    private int failedRecords;
    private int autoAssignedCount;
    private int flaggedCount;
    private int duplicateSkippedCount;
    private int totalColumns;
    private String importStatus;
    private List<String> detectedHeaders;
    private List<String> displayHeaders;
    private List<RowErrorDto> errors;
    private List<CustomerSummaryDto> previewRows;
    private List<Map<String, Object>> regionTcMappings;
    private List<Map<String, Object>> assignmentIssues;

    public Long getImportId() {
        return importId;
    }

    public void setImportId(Long importId) {
        this.importId = importId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public LocalDateTime getUploadDate() {
        return uploadDate;
    }

    public void setUploadDate(LocalDateTime uploadDate) {
        this.uploadDate = uploadDate;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(int totalRecords) {
        this.totalRecords = totalRecords;
    }

    public int getN1Count() {
        return n1Count;
    }

    public void setN1Count(int n1Count) {
        this.n1Count = n1Count;
    }

    public int getN2Count() {
        return n2Count;
    }

    public void setN2Count(int n2Count) {
        this.n2Count = n2Count;
    }

    public int getN3Count() {
        return n3Count;
    }

    public void setN3Count(int n3Count) {
        this.n3Count = n3Count;
    }

    public int getSuccessfulRecords() {
        return successfulRecords;
    }

    public void setSuccessfulRecords(int successfulRecords) {
        this.successfulRecords = successfulRecords;
    }

    public int getExcludedRecords() {
        return excludedRecords;
    }

    public void setExcludedRecords(int excludedRecords) {
        this.excludedRecords = excludedRecords;
    }

    public int getFailedRecords() {
        return failedRecords;
    }

    public void setFailedRecords(int failedRecords) {
        this.failedRecords = failedRecords;
    }

    public int getTotalColumns() {
        return totalColumns;
    }

    public void setTotalColumns(int totalColumns) {
        this.totalColumns = totalColumns;
    }

    public String getImportStatus() {
        return importStatus;
    }

    public void setImportStatus(String importStatus) {
        this.importStatus = importStatus;
    }

    public List<String> getDetectedHeaders() {
        return detectedHeaders;
    }

    public void setDetectedHeaders(List<String> detectedHeaders) {
        this.detectedHeaders = detectedHeaders;
    }

    public List<String> getDisplayHeaders() {
        return displayHeaders;
    }

    public void setDisplayHeaders(List<String> displayHeaders) {
        this.displayHeaders = displayHeaders;
    }

    public List<RowErrorDto> getErrors() {
        return errors;
    }

    public void setErrors(List<RowErrorDto> errors) {
        this.errors = errors;
    }

    public List<CustomerSummaryDto> getPreviewRows() {
        return previewRows;
    }

    public void setPreviewRows(List<CustomerSummaryDto> previewRows) {
        this.previewRows = previewRows;
    }

    public int getAutoAssignedCount() {
        return autoAssignedCount;
    }

    public void setAutoAssignedCount(int autoAssignedCount) {
        this.autoAssignedCount = autoAssignedCount;
    }

    public int getFlaggedCount() {
        return flaggedCount;
    }

    public void setFlaggedCount(int flaggedCount) {
        this.flaggedCount = flaggedCount;
    }

    public int getDuplicateSkippedCount() {
        return duplicateSkippedCount;
    }

    public void setDuplicateSkippedCount(int duplicateSkippedCount) {
        this.duplicateSkippedCount = duplicateSkippedCount;
    }

    public List<Map<String, Object>> getRegionTcMappings() {
        return regionTcMappings;
    }

    public void setRegionTcMappings(List<Map<String, Object>> regionTcMappings) {
        this.regionTcMappings = regionTcMappings;
    }

    public List<Map<String, Object>> getAssignmentIssues() {
        return assignmentIssues;
    }

    public void setAssignmentIssues(List<Map<String, Object>> assignmentIssues) {
        this.assignmentIssues = assignmentIssues;
    }
}
