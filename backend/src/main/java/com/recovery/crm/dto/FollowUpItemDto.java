package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class FollowUpItemDto {
    private Long customerDbId;
    private String customerId;
    private String realid;
    private String customerName;
    private String bank;
    private String primaryPhoneNo;
    private String cdBucket;
    private BigDecimal osPrincipalMonthend;
    private Long assignedEmployeeId;
    private String assignedEmployeeName;
    private Long regionId;
    private String regionName;
    private String previousRemarks;
    private LocalDate nextFollowUpDate;
    private LocalDateTime lastContactedAt;
    private String latestRecoveryStatus;
    private String bucketCategory; // TODAY, TOMORROW, OVERDUE, UPCOMING

    public Long getCustomerDbId() {
        return customerDbId;
    }

    public void setCustomerDbId(Long customerDbId) {
        this.customerDbId = customerDbId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getRealid() {
        return realid;
    }

    public void setRealid(String realid) {
        this.realid = realid;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getBank() {
        return bank;
    }

    public void setBank(String bank) {
        this.bank = bank;
    }

    public String getPrimaryPhoneNo() {
        return primaryPhoneNo;
    }

    public void setPrimaryPhoneNo(String primaryPhoneNo) {
        this.primaryPhoneNo = primaryPhoneNo;
    }

    public String getCdBucket() {
        return cdBucket;
    }

    public void setCdBucket(String cdBucket) {
        this.cdBucket = cdBucket;
    }

    public BigDecimal getOsPrincipalMonthend() {
        return osPrincipalMonthend;
    }

    public void setOsPrincipalMonthend(BigDecimal osPrincipalMonthend) {
        this.osPrincipalMonthend = osPrincipalMonthend;
    }

    public Long getAssignedEmployeeId() {
        return assignedEmployeeId;
    }

    public void setAssignedEmployeeId(Long assignedEmployeeId) {
        this.assignedEmployeeId = assignedEmployeeId;
    }

    public String getAssignedEmployeeName() {
        return assignedEmployeeName;
    }

    public void setAssignedEmployeeName(String assignedEmployeeName) {
        this.assignedEmployeeName = assignedEmployeeName;
    }

    public LocalDate getNextFollowUpDate() {
        return nextFollowUpDate;
    }

    public void setNextFollowUpDate(LocalDate nextFollowUpDate) {
        this.nextFollowUpDate = nextFollowUpDate;
    }

    public LocalDateTime getLastContactedAt() {
        return lastContactedAt;
    }

    public void setLastContactedAt(LocalDateTime lastContactedAt) {
        this.lastContactedAt = lastContactedAt;
    }

    public String getLatestRecoveryStatus() {
        return latestRecoveryStatus;
    }

    public void setLatestRecoveryStatus(String latestRecoveryStatus) {
        this.latestRecoveryStatus = latestRecoveryStatus;
    }

    public String getBucketCategory() {
        return bucketCategory;
    }

    public void setBucketCategory(String bucketCategory) {
        this.bucketCategory = bucketCategory;
    }

    public Long getRegionId() {
        return regionId;
    }

    public void setRegionId(Long regionId) {
        this.regionId = regionId;
    }

    public String getRegionName() {
        return regionName;
    }

    public void setRegionName(String regionName) {
        this.regionName = regionName;
    }

    public String getPreviousRemarks() {
        return previousRemarks;
    }

    public void setPreviousRemarks(String previousRemarks) {
        this.previousRemarks = previousRemarks;
    }
}
