package com.recovery.crm.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ActivityLogDto {
    private Long id;
    private Long customerDbId;
    private String customerId;
    private String realid;
    private String customerName;
    private String cdBucket;
    private Long employeeId;
    private String employeeName;
    private LocalDateTime contactDateTime;
    private String contactMethod;
    private String contactOutcome;
    private String recoveryStatus;
    private String remarks;
    private String customerNotes;
    private Long regionId;
    private String regionName;
    private LocalDate nextFollowUpDate;
    private String additionalNotes;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getCdBucket() {
        return cdBucket;
    }

    public void setCdBucket(String cdBucket) {
        this.cdBucket = cdBucket;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public LocalDateTime getContactDateTime() {
        return contactDateTime;
    }

    public void setContactDateTime(LocalDateTime contactDateTime) {
        this.contactDateTime = contactDateTime;
    }

    public String getContactMethod() {
        return contactMethod;
    }

    public void setContactMethod(String contactMethod) {
        this.contactMethod = contactMethod;
    }

    public String getContactOutcome() {
        return contactOutcome;
    }

    public void setContactOutcome(String contactOutcome) {
        this.contactOutcome = contactOutcome;
    }

    public String getRecoveryStatus() {
        return recoveryStatus;
    }

    public void setRecoveryStatus(String recoveryStatus) {
        this.recoveryStatus = recoveryStatus;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDate getNextFollowUpDate() {
        return nextFollowUpDate;
    }

    public void setNextFollowUpDate(LocalDate nextFollowUpDate) {
        this.nextFollowUpDate = nextFollowUpDate;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public void setAdditionalNotes(String additionalNotes) {
        this.additionalNotes = additionalNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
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
}
