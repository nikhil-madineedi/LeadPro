package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DashboardStatsDto {
    // Customer Statistics
    private long totalCustomers;
    private long n1Customers;
    private long n2Customers;
    private long n3Customers;
    private BigDecimal totalOutstandingPrincipal;
    private BigDecimal totalMonthTad;
    private BigDecimal totalMonthMad;
    private long totalStates;
    private long totalCities;

    // Daily Recovery Statistics
    private long contactedToday;
    private long notContactedToday;
    private long followUpsDueToday;
    private long followUpsOverdue;

    // Organization & Assignment Statistics
    private long totalRegions;
    private long activeRegions;
    private long regionalHeadsCount;
    private long employeesCount;
    private long assignedCustomers;
    private long unassignedCustomers;

    // PTP Statistics
    private long activePtps;
    private long ptpsDueToday;
    private long fulfilledPtps;
    private long brokenPtps;
    private BigDecimal totalPromisedAmount;
    private BigDecimal totalCollectedAmount;

    // Extended Head Dashboard KPIs & Date/Region filters
    private LocalDate filterDate;
    private Long filterRegionId;
    private long flaggedCustomers;
    private BigDecimal totalCollections;
    private BigDecimal todayCollections;
    private BigDecimal mtdCollections;
    private long ptpStockCount;
    private BigDecimal ptpStockValue;
    private long freshPtpsToday;
    private BigDecimal freshPtpAmountToday;
    private long bptpCount;
    private List<java.util.Map<String, Object>> regionalHeadAllocation;
    private java.util.Map<String, Object> ocbcReportSummary;
    private List<java.util.Map<String, Object>> ocbcPerformanceRows;
    private java.util.Map<String, Object> latestImportStatus;

    // Distributions & Lists
    private List<BreakdownItemDto> customersByState;
    private List<BreakdownItemDto> customersByCdBucket;
    private List<BreakdownItemDto> customersByOccupation;
    private List<BankSummaryDto> bankSummaries;
    private List<ImportHistoryDto> recentImports;
    private List<ActivityLogDto> recentActivities;
    private List<FollowUpItemDto> upcomingFollowUps;
    private List<BptpRecordDto> recentBptpCases;
    private List<EmployeeActivitySummaryDto> employeeActivitySummary;
    private List<java.util.Map<String, Object>> regionPerformance;
    private List<java.util.Map<String, Object>> employeePerformance;

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(long totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public long getN1Customers() {
        return n1Customers;
    }

    public void setN1Customers(long n1Customers) {
        this.n1Customers = n1Customers;
    }

    public long getN2Customers() {
        return n2Customers;
    }

    public void setN2Customers(long n2Customers) {
        this.n2Customers = n2Customers;
    }

    public long getN3Customers() {
        return n3Customers;
    }

    public void setN3Customers(long n3Customers) {
        this.n3Customers = n3Customers;
    }

    public BigDecimal getTotalOutstandingPrincipal() {
        return totalOutstandingPrincipal;
    }

    public void setTotalOutstandingPrincipal(BigDecimal totalOutstandingPrincipal) {
        this.totalOutstandingPrincipal = totalOutstandingPrincipal;
    }

    public BigDecimal getTotalMonthTad() {
        return totalMonthTad;
    }

    public void setTotalMonthTad(BigDecimal totalMonthTad) {
        this.totalMonthTad = totalMonthTad;
    }

    public BigDecimal getTotalMonthMad() {
        return totalMonthMad;
    }

    public void setTotalMonthMad(BigDecimal totalMonthMad) {
        this.totalMonthMad = totalMonthMad;
    }

    public long getTotalStates() {
        return totalStates;
    }

    public void setTotalStates(long totalStates) {
        this.totalStates = totalStates;
    }

    public long getTotalCities() {
        return totalCities;
    }

    public void setTotalCities(long totalCities) {
        this.totalCities = totalCities;
    }

    public long getContactedToday() {
        return contactedToday;
    }

    public void setContactedToday(long contactedToday) {
        this.contactedToday = contactedToday;
    }

    public long getNotContactedToday() {
        return notContactedToday;
    }

    public void setNotContactedToday(long notContactedToday) {
        this.notContactedToday = notContactedToday;
    }

    public long getFollowUpsDueToday() {
        return followUpsDueToday;
    }

    public void setFollowUpsDueToday(long followUpsDueToday) {
        this.followUpsDueToday = followUpsDueToday;
    }

    public long getFollowUpsOverdue() {
        return followUpsOverdue;
    }

    public void setFollowUpsOverdue(long followUpsOverdue) {
        this.followUpsOverdue = followUpsOverdue;
    }

    public long getActivePtps() {
        return activePtps;
    }

    public void setActivePtps(long activePtps) {
        this.activePtps = activePtps;
    }

    public long getPtpsDueToday() {
        return ptpsDueToday;
    }

    public void setPtpsDueToday(long ptpsDueToday) {
        this.ptpsDueToday = ptpsDueToday;
    }

    public long getFulfilledPtps() {
        return fulfilledPtps;
    }

    public void setFulfilledPtps(long fulfilledPtps) {
        this.fulfilledPtps = fulfilledPtps;
    }

    public long getBrokenPtps() {
        return brokenPtps;
    }

    public void setBrokenPtps(long brokenPtps) {
        this.brokenPtps = brokenPtps;
    }

    public BigDecimal getTotalPromisedAmount() {
        return totalPromisedAmount;
    }

    public void setTotalPromisedAmount(BigDecimal totalPromisedAmount) {
        this.totalPromisedAmount = totalPromisedAmount;
    }

    public List<BreakdownItemDto> getCustomersByState() {
        return customersByState;
    }

    public void setCustomersByState(List<BreakdownItemDto> customersByState) {
        this.customersByState = customersByState;
    }

    public List<BreakdownItemDto> getCustomersByCdBucket() {
        return customersByCdBucket;
    }

    public void setCustomersByCdBucket(List<BreakdownItemDto> customersByCdBucket) {
        this.customersByCdBucket = customersByCdBucket;
    }

    public List<BreakdownItemDto> getCustomersByOccupation() {
        return customersByOccupation;
    }

    public void setCustomersByOccupation(List<BreakdownItemDto> customersByOccupation) {
        this.customersByOccupation = customersByOccupation;
    }

    public List<BankSummaryDto> getBankSummaries() {
        return bankSummaries;
    }

    public void setBankSummaries(List<BankSummaryDto> bankSummaries) {
        this.bankSummaries = bankSummaries;
    }

    public List<ImportHistoryDto> getRecentImports() {
        return recentImports;
    }

    public void setRecentImports(List<ImportHistoryDto> recentImports) {
        this.recentImports = recentImports;
    }

    public List<ActivityLogDto> getRecentActivities() {
        return recentActivities;
    }

    public void setRecentActivities(List<ActivityLogDto> recentActivities) {
        this.recentActivities = recentActivities;
    }

    public List<FollowUpItemDto> getUpcomingFollowUps() {
        return upcomingFollowUps;
    }

    public void setUpcomingFollowUps(List<FollowUpItemDto> upcomingFollowUps) {
        this.upcomingFollowUps = upcomingFollowUps;
    }

    public List<BptpRecordDto> getRecentBptpCases() {
        return recentBptpCases;
    }

    public void setRecentBptpCases(List<BptpRecordDto> recentBptpCases) {
        this.recentBptpCases = recentBptpCases;
    }

    public List<EmployeeActivitySummaryDto> getEmployeeActivitySummary() {
        return employeeActivitySummary;
    }

    public void setEmployeeActivitySummary(List<EmployeeActivitySummaryDto> employeeActivitySummary) {
        this.employeeActivitySummary = employeeActivitySummary;
    }

    public long getTotalRegions() {
        return totalRegions;
    }

    public void setTotalRegions(long totalRegions) {
        this.totalRegions = totalRegions;
    }

    public long getActiveRegions() {
        return activeRegions;
    }

    public void setActiveRegions(long activeRegions) {
        this.activeRegions = activeRegions;
    }

    public long getRegionalHeadsCount() {
        return regionalHeadsCount;
    }

    public void setRegionalHeadsCount(long regionalHeadsCount) {
        this.regionalHeadsCount = regionalHeadsCount;
    }

    public long getEmployeesCount() {
        return employeesCount;
    }

    public void setEmployeesCount(long employeesCount) {
        this.employeesCount = employeesCount;
    }

    public long getAssignedCustomers() {
        return assignedCustomers;
    }

    public void setAssignedCustomers(long assignedCustomers) {
        this.assignedCustomers = assignedCustomers;
    }

    public long getUnassignedCustomers() {
        return unassignedCustomers;
    }

    public void setUnassignedCustomers(long unassignedCustomers) {
        this.unassignedCustomers = unassignedCustomers;
    }

    public BigDecimal getTotalCollectedAmount() {
        return totalCollectedAmount;
    }

    public void setTotalCollectedAmount(BigDecimal totalCollectedAmount) {
        this.totalCollectedAmount = totalCollectedAmount;
    }

    public List<java.util.Map<String, Object>> getRegionPerformance() {
        return regionPerformance;
    }

    public void setRegionPerformance(List<java.util.Map<String, Object>> regionPerformance) {
        this.regionPerformance = regionPerformance;
    }

    public List<java.util.Map<String, Object>> getEmployeePerformance() {
        return employeePerformance;
    }

    public void setEmployeePerformance(List<java.util.Map<String, Object>> employeePerformance) {
        this.employeePerformance = employeePerformance;
    }

    public LocalDate getFilterDate() {
        return filterDate;
    }

    public void setFilterDate(LocalDate filterDate) {
        this.filterDate = filterDate;
    }

    public Long getFilterRegionId() {
        return filterRegionId;
    }

    public void setFilterRegionId(Long filterRegionId) {
        this.filterRegionId = filterRegionId;
    }

    public long getFlaggedCustomers() {
        return flaggedCustomers;
    }

    public void setFlaggedCustomers(long flaggedCustomers) {
        this.flaggedCustomers = flaggedCustomers;
    }

    public BigDecimal getTotalCollections() {
        return totalCollections;
    }

    public void setTotalCollections(BigDecimal totalCollections) {
        this.totalCollections = totalCollections;
    }

    public BigDecimal getTodayCollections() {
        return todayCollections;
    }

    public void setTodayCollections(BigDecimal todayCollections) {
        this.todayCollections = todayCollections;
    }

    public BigDecimal getMtdCollections() {
        return mtdCollections;
    }

    public void setMtdCollections(BigDecimal mtdCollections) {
        this.mtdCollections = mtdCollections;
    }

    public long getPtpStockCount() {
        return ptpStockCount;
    }

    public void setPtpStockCount(long ptpStockCount) {
        this.ptpStockCount = ptpStockCount;
    }

    public BigDecimal getPtpStockValue() {
        return ptpStockValue;
    }

    public void setPtpStockValue(BigDecimal ptpStockValue) {
        this.ptpStockValue = ptpStockValue;
    }

    public long getFreshPtpsToday() {
        return freshPtpsToday;
    }

    public void setFreshPtpsToday(long freshPtpsToday) {
        this.freshPtpsToday = freshPtpsToday;
    }

    public BigDecimal getFreshPtpAmountToday() {
        return freshPtpAmountToday;
    }

    public void setFreshPtpAmountToday(BigDecimal freshPtpAmountToday) {
        this.freshPtpAmountToday = freshPtpAmountToday;
    }

    public long getBptpCount() {
        return bptpCount;
    }

    public void setBptpCount(long bptpCount) {
        this.bptpCount = bptpCount;
    }

    public List<java.util.Map<String, Object>> getRegionalHeadAllocation() {
        return regionalHeadAllocation;
    }

    public void setRegionalHeadAllocation(List<java.util.Map<String, Object>> regionalHeadAllocation) {
        this.regionalHeadAllocation = regionalHeadAllocation;
    }

    public java.util.Map<String, Object> getOcbcReportSummary() {
        return ocbcReportSummary;
    }

    public void setOcbcReportSummary(java.util.Map<String, Object> ocbcReportSummary) {
        this.ocbcReportSummary = ocbcReportSummary;
    }

    public List<java.util.Map<String, Object>> getOcbcPerformanceRows() {
        return ocbcPerformanceRows;
    }

    public void setOcbcPerformanceRows(List<java.util.Map<String, Object>> ocbcPerformanceRows) {
        this.ocbcPerformanceRows = ocbcPerformanceRows;
    }

    public java.util.Map<String, Object> getLatestImportStatus() {
        return latestImportStatus;
    }

    public void setLatestImportStatus(java.util.Map<String, Object> latestImportStatus) {
        this.latestImportStatus = latestImportStatus;
    }
}
