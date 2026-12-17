package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "ocbc_performance_rows", indexes = {
        @Index(name = "idx_ocbc_row_report", columnList = "report_id"),
        @Index(name = "idx_ocbc_row_caller", columnList = "caller_name")
})
public class OcbcPerformanceRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private OcbcPerformanceReport report;

    @Column(name = "row_order", nullable = false)
    private int rowOrder;

    @Column(name = "row_type", nullable = false, length = 30)
    private String rowType = "CALLER"; // CALLER, TOTAL, SUBTOTAL

    @Column(name = "caller_name", length = 150)
    private String callerName;

    @Column(name = "team_lead_name", length = 150)
    private String teamLeadName;

    @Column(name = "data_origin", length = 40)
    private String dataOrigin = "SOURCE_REPORT";

    @Column(name = "state_or_region", length = 150)
    private String stateOrRegion;

    @Column(name = "allocation_count")
    private Integer allocationCount;

    @Column(name = "allocation_value", precision = 18, scale = 2)
    private BigDecimal allocationValue;

    @Column(name = "month_target", precision = 18, scale = 2)
    private BigDecimal monthTarget;

    @Column(name = "mtd_collection_count")
    private Integer mtdCollectionCount;

    @Column(name = "mtd_collection_value", precision = 18, scale = 2)
    private BigDecimal mtdCollectionValue;

    @Column(name = "today_collection_count")
    private Integer todayCollectionCount;

    @Column(name = "today_collection_value", precision = 18, scale = 2)
    private BigDecimal todayCollectionValue;

    @Column(name = "tomorrow_plan_count")
    private Integer tomorrowPlanCount;

    @Column(name = "tomorrow_plan_value", precision = 18, scale = 2)
    private BigDecimal tomorrowPlanValue;

    @Column(name = "ptp_stock_count")
    private Integer ptpStockCount;

    @Column(name = "ptp_stock_value", precision = 18, scale = 2)
    private BigDecimal ptpStockValue;

    @Column(name = "ror_percent", precision = 10, scale = 4)
    private BigDecimal rorPercent;

    @Column(name = "fresh_ptp_count")
    private Integer freshPtpCount;

    @Column(name = "fresh_ptp_value", precision = 18, scale = 2)
    private BigDecimal freshPtpValue;

    @Column(name = "extra_metrics_json", columnDefinition = "LONGTEXT")
    private String extraMetricsJson;

    @Column(name = "calculated_mtd_count")
    private Integer calculatedMtdCount;

    @Column(name = "calculated_mtd_value", precision = 18, scale = 2)
    private BigDecimal calculatedMtdValue;

    @Column(name = "calculated_today_count")
    private Integer calculatedTodayCount;

    @Column(name = "calculated_today_value", precision = 18, scale = 2)
    private BigDecimal calculatedTodayValue;

    @Column(name = "calculated_ptp_stock_count")
    private Integer calculatedPtpStockCount;

    @Column(name = "calculated_ptp_stock_value", precision = 18, scale = 2)
    private BigDecimal calculatedPtpStockValue;

    @Column(name = "calculated_ror_percent", precision = 10, scale = 4)
    private BigDecimal calculatedRorPercent;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OcbcPerformanceReport getReport() { return report; }
    public void setReport(OcbcPerformanceReport report) { this.report = report; }

    public int getRowOrder() { return rowOrder; }
    public void setRowOrder(int rowOrder) { this.rowOrder = rowOrder; }

    public String getRowType() { return rowType; }
    public void setRowType(String rowType) { this.rowType = rowType; }

    public String getCallerName() { return callerName; }
    public void setCallerName(String callerName) { this.callerName = callerName; }

    public String getStateOrRegion() { return stateOrRegion; }
    public void setStateOrRegion(String stateOrRegion) { this.stateOrRegion = stateOrRegion; }

    public Integer getAllocationCount() { return allocationCount; }
    public void setAllocationCount(Integer allocationCount) { this.allocationCount = allocationCount; }

    public BigDecimal getAllocationValue() { return allocationValue; }
    public void setAllocationValue(BigDecimal allocationValue) { this.allocationValue = allocationValue; }

    public BigDecimal getMonthTarget() { return monthTarget; }
    public void setMonthTarget(BigDecimal monthTarget) { this.monthTarget = monthTarget; }

    public Integer getMtdCollectionCount() { return mtdCollectionCount; }
    public void setMtdCollectionCount(Integer mtdCollectionCount) { this.mtdCollectionCount = mtdCollectionCount; }

    public BigDecimal getMtdCollectionValue() { return mtdCollectionValue; }
    public void setMtdCollectionValue(BigDecimal mtdCollectionValue) { this.mtdCollectionValue = mtdCollectionValue; }

    public Integer getTodayCollectionCount() { return todayCollectionCount; }
    public void setTodayCollectionCount(Integer todayCollectionCount) { this.todayCollectionCount = todayCollectionCount; }

    public BigDecimal getTodayCollectionValue() { return todayCollectionValue; }
    public void setTodayCollectionValue(BigDecimal todayCollectionValue) { this.todayCollectionValue = todayCollectionValue; }

    public Integer getTomorrowPlanCount() { return tomorrowPlanCount; }
    public void setTomorrowPlanCount(Integer tomorrowPlanCount) { this.tomorrowPlanCount = tomorrowPlanCount; }

    public BigDecimal getTomorrowPlanValue() { return tomorrowPlanValue; }
    public void setTomorrowPlanValue(BigDecimal tomorrowPlanValue) { this.tomorrowPlanValue = tomorrowPlanValue; }

    public Integer getPtpStockCount() { return ptpStockCount; }
    public void setPtpStockCount(Integer ptpStockCount) { this.ptpStockCount = ptpStockCount; }

    public BigDecimal getPtpStockValue() { return ptpStockValue; }
    public void setPtpStockValue(BigDecimal ptpStockValue) { this.ptpStockValue = ptpStockValue; }

    public BigDecimal getRorPercent() { return rorPercent; }
    public void setRorPercent(BigDecimal rorPercent) { this.rorPercent = rorPercent; }

    public Integer getFreshPtpCount() { return freshPtpCount; }
    public void setFreshPtpCount(Integer freshPtpCount) { this.freshPtpCount = freshPtpCount; }

    public BigDecimal getFreshPtpValue() { return freshPtpValue; }
    public void setFreshPtpValue(BigDecimal freshPtpValue) { this.freshPtpValue = freshPtpValue; }

    public String getExtraMetricsJson() { return extraMetricsJson; }
    public void setExtraMetricsJson(String extraMetricsJson) { this.extraMetricsJson = extraMetricsJson; }

    public String getTeamLeadName() { return teamLeadName; }
    public void setTeamLeadName(String teamLeadName) { this.teamLeadName = teamLeadName; }

    public String getDataOrigin() { return dataOrigin; }
    public void setDataOrigin(String dataOrigin) { this.dataOrigin = dataOrigin; }

    public Integer getCalculatedMtdCount() { return calculatedMtdCount; }
    public void setCalculatedMtdCount(Integer calculatedMtdCount) { this.calculatedMtdCount = calculatedMtdCount; }

    public BigDecimal getCalculatedMtdValue() { return calculatedMtdValue; }
    public void setCalculatedMtdValue(BigDecimal calculatedMtdValue) { this.calculatedMtdValue = calculatedMtdValue; }

    public Integer getCalculatedTodayCount() { return calculatedTodayCount; }
    public void setCalculatedTodayCount(Integer calculatedTodayCount) { this.calculatedTodayCount = calculatedTodayCount; }

    public BigDecimal getCalculatedTodayValue() { return calculatedTodayValue; }
    public void setCalculatedTodayValue(BigDecimal calculatedTodayValue) { this.calculatedTodayValue = calculatedTodayValue; }

    public Integer getCalculatedPtpStockCount() { return calculatedPtpStockCount; }
    public void setCalculatedPtpStockCount(Integer calculatedPtpStockCount) { this.calculatedPtpStockCount = calculatedPtpStockCount; }

    public BigDecimal getCalculatedPtpStockValue() { return calculatedPtpStockValue; }
    public void setCalculatedPtpStockValue(BigDecimal calculatedPtpStockValue) { this.calculatedPtpStockValue = calculatedPtpStockValue; }

    public BigDecimal getCalculatedRorPercent() { return calculatedRorPercent; }
    public void setCalculatedRorPercent(BigDecimal calculatedRorPercent) { this.calculatedRorPercent = calculatedRorPercent; }
}
