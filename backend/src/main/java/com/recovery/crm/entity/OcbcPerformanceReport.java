package com.recovery.crm.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ocbc_performance_reports")
public class OcbcPerformanceReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bank_report_name", nullable = false, length = 150)
    private String bankReportName = "OCBC NPA";

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "report_month", length = 7)
    private String reportMonth;

    @Column(name = "is_current", nullable = false)
    private boolean isCurrent = true;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "superseded_at")
    private LocalDateTime supersededAt;

    @Column(name = "superseded_by_batch_id")
    private Long supersededByBatchId;

    @Column(name = "state", length = 150)
    private String state;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_path", length = 500)
    private String storedFilePath;

    @Column(name = "uploaded_by", nullable = false, length = 150)
    private String uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @Column(name = "raw_headers_json", columnDefinition = "LONGTEXT")
    private String rawHeadersJson;

    @Column(name = "detected_mapping_json", columnDefinition = "LONGTEXT")
    private String detectedMappingJson;

    @Column(name = "daily_batch_id")
    private Long dailyBatchId;

    @Column(name = "source_origin", length = 50)
    private String sourceOrigin = "SOURCE_REPORT";

    @Column(name = "has_discrepancies")
    private boolean hasDiscrepancies;

    @Column(name = "reconciliation_json", columnDefinition = "LONGTEXT")
    private String reconciliationJson;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rowOrder ASC")
    private List<OcbcPerformanceRow> rows = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.uploadedAt == null) {
            this.uploadedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBankReportName() { return bankReportName; }
    public void setBankReportName(String bankReportName) { this.bankReportName = bankReportName; }

    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getRawHeadersJson() { return rawHeadersJson; }
    public void setRawHeadersJson(String rawHeadersJson) { this.rawHeadersJson = rawHeadersJson; }

    public String getDetectedMappingJson() { return detectedMappingJson; }
    public void setDetectedMappingJson(String detectedMappingJson) { this.detectedMappingJson = detectedMappingJson; }

    public List<OcbcPerformanceRow> getRows() { return rows; }
    public void setRows(List<OcbcPerformanceRow> rows) { this.rows = rows; }

    public Long getDailyBatchId() { return dailyBatchId; }
    public void setDailyBatchId(Long dailyBatchId) { this.dailyBatchId = dailyBatchId; }

    public String getSourceOrigin() { return sourceOrigin; }
    public void setSourceOrigin(String sourceOrigin) { this.sourceOrigin = sourceOrigin; }

    public boolean isHasDiscrepancies() { return hasDiscrepancies; }
    public void setHasDiscrepancies(boolean hasDiscrepancies) { this.hasDiscrepancies = hasDiscrepancies; }

    public String getReconciliationJson() { return reconciliationJson; }
    public void setReconciliationJson(String reconciliationJson) { this.reconciliationJson = reconciliationJson; }

    public String getReportMonth() { return reportMonth; }
    public void setReportMonth(String reportMonth) { this.reportMonth = reportMonth; }

    public boolean isCurrent() { return isCurrent; }
    public void setCurrent(boolean current) { isCurrent = current; }

    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }

    public LocalDateTime getSupersededAt() { return supersededAt; }
    public void setSupersededAt(LocalDateTime supersededAt) { this.supersededAt = supersededAt; }

    public Long getSupersededByBatchId() { return supersededByBatchId; }
    public void setSupersededByBatchId(Long supersededByBatchId) { this.supersededByBatchId = supersededByBatchId; }
}
