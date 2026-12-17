package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_collection_tracker_entries", indexes = {
        @Index(name = "idx_dct_report_date", columnList = "reporting_date, tracker_date")
})
public class DailyCollectionTrackerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "daily_batch_id")
    private Long dailyBatchId;

    @Column(name = "reporting_date", nullable = false)
    private LocalDate reportingDate;

    @Column(name = "tracker_date")
    private LocalDate trackerDate;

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

    @Column(name = "row_type", nullable = false, length = 30)
    private String rowType = "DAILY"; // DAILY, TOTAL

    @Column(name = "target_count")
    private Integer targetCount;

    @Column(name = "target_value", precision = 18, scale = 2)
    private BigDecimal targetValue;

    @Column(name = "cumulative_target_count")
    private Integer cumulativeTargetCount;

    @Column(name = "cumulative_target_value", precision = 18, scale = 2)
    private BigDecimal cumulativeTargetValue;

    @Column(name = "calculated_cumulative_target_count")
    private Integer calculatedCumulativeTargetCount;

    @Column(name = "calculated_cumulative_target_value", precision = 18, scale = 2)
    private BigDecimal calculatedCumulativeTargetValue;

    @Column(name = "source_caller_counts_json", columnDefinition = "LONGTEXT")
    private String sourceCallerCountsJson;

    @Column(name = "source_caller_values_json", columnDefinition = "LONGTEXT")
    private String sourceCallerValuesJson;

    @Column(name = "calculated_caller_counts_json", columnDefinition = "LONGTEXT")
    private String calculatedCallerCountsJson;

    @Column(name = "calculated_caller_values_json", columnDefinition = "LONGTEXT")
    private String calculatedCallerValuesJson;

    @Column(name = "total_collection_count")
    private Integer totalCollectionCount;

    @Column(name = "total_collection_value", precision = 18, scale = 2)
    private BigDecimal totalCollectionValue;

    @Column(name = "calculated_total_count")
    private Integer calculatedTotalCount;

    @Column(name = "calculated_total_value", precision = 18, scale = 2)
    private BigDecimal calculatedTotalValue;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDailyBatchId() { return dailyBatchId; }
    public void setDailyBatchId(Long dailyBatchId) { this.dailyBatchId = dailyBatchId; }

    public LocalDate getReportingDate() { return reportingDate; }
    public void setReportingDate(LocalDate reportingDate) { this.reportingDate = reportingDate; }

    public LocalDate getTrackerDate() { return trackerDate; }
    public void setTrackerDate(LocalDate trackerDate) { this.trackerDate = trackerDate; }

    public String getRowType() { return rowType; }
    public void setRowType(String rowType) { this.rowType = rowType; }

    public Integer getTargetCount() { return targetCount; }
    public void setTargetCount(Integer targetCount) { this.targetCount = targetCount; }

    public BigDecimal getTargetValue() { return targetValue; }
    public void setTargetValue(BigDecimal targetValue) { this.targetValue = targetValue; }

    public Integer getCumulativeTargetCount() { return cumulativeTargetCount; }
    public void setCumulativeTargetCount(Integer cumulativeTargetCount) { this.cumulativeTargetCount = cumulativeTargetCount; }

    public BigDecimal getCumulativeTargetValue() { return cumulativeTargetValue; }
    public void setCumulativeTargetValue(BigDecimal cumulativeTargetValue) { this.cumulativeTargetValue = cumulativeTargetValue; }

    public String getSourceCallerCountsJson() { return sourceCallerCountsJson; }
    public void setSourceCallerCountsJson(String sourceCallerCountsJson) { this.sourceCallerCountsJson = sourceCallerCountsJson; }

    public String getSourceCallerValuesJson() { return sourceCallerValuesJson; }
    public void setSourceCallerValuesJson(String sourceCallerValuesJson) { this.sourceCallerValuesJson = sourceCallerValuesJson; }

    public String getCalculatedCallerCountsJson() { return calculatedCallerCountsJson; }
    public void setCalculatedCallerCountsJson(String calculatedCallerCountsJson) { this.calculatedCallerCountsJson = calculatedCallerCountsJson; }

    public String getCalculatedCallerValuesJson() { return calculatedCallerValuesJson; }
    public void setCalculatedCallerValuesJson(String calculatedCallerValuesJson) { this.calculatedCallerValuesJson = calculatedCallerValuesJson; }

    public Integer getTotalCollectionCount() { return totalCollectionCount; }
    public void setTotalCollectionCount(Integer totalCollectionCount) { this.totalCollectionCount = totalCollectionCount; }

    public BigDecimal getTotalCollectionValue() { return totalCollectionValue; }
    public void setTotalCollectionValue(BigDecimal totalCollectionValue) { this.totalCollectionValue = totalCollectionValue; }

    public Integer getCalculatedTotalCount() { return calculatedTotalCount; }
    public void setCalculatedTotalCount(Integer calculatedTotalCount) { this.calculatedTotalCount = calculatedTotalCount; }

    public BigDecimal getCalculatedTotalValue() { return calculatedTotalValue; }
    public void setCalculatedTotalValue(BigDecimal calculatedTotalValue) { this.calculatedTotalValue = calculatedTotalValue; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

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

    public Integer getCalculatedCumulativeTargetCount() { return calculatedCumulativeTargetCount; }
    public void setCalculatedCumulativeTargetCount(Integer calculatedCumulativeTargetCount) { this.calculatedCumulativeTargetCount = calculatedCumulativeTargetCount; }

    public BigDecimal getCalculatedCumulativeTargetValue() { return calculatedCumulativeTargetValue; }
    public void setCalculatedCumulativeTargetValue(BigDecimal calculatedCumulativeTargetValue) { this.calculatedCumulativeTargetValue = calculatedCumulativeTargetValue; }
}
