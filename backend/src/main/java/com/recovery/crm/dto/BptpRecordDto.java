package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class BptpRecordDto {
    private Long id;
    private Long customerDbId;
    private String customerId;
    private String realid;
    private String customerName;
    private String cdBucket;
    private Long ptpId;
    private BigDecimal promisedAmount;
    private LocalDate originalPromisedDate;
    private LocalDate brokenDate;
    private Long employeeId;
    private String employeeName;
    private Long regionId;
    private String regionName;
    private String reason;
    private String remarks;
    private String paymentType;
    private String callerName;
    private BigDecimal enrAmount;
    private LocalDate nextFollowUpDate;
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

    public String getRealid() {
        return realid;
    }

    public void setRealid(String realid) {
        this.realid = realid;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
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

    public Long getPtpId() {
        return ptpId;
    }

    public void setPtpId(Long ptpId) {
        this.ptpId = ptpId;
    }

    public BigDecimal getPromisedAmount() {
        return promisedAmount;
    }

    public void setPromisedAmount(BigDecimal promisedAmount) {
        this.promisedAmount = promisedAmount;
    }

    public LocalDate getOriginalPromisedDate() {
        return originalPromisedDate;
    }

    public void setOriginalPromisedDate(LocalDate originalPromisedDate) {
        this.originalPromisedDate = originalPromisedDate;
    }

    public LocalDate getBrokenDate() {
        return brokenDate;
    }

    public void setBrokenDate(LocalDate brokenDate) {
        this.brokenDate = brokenDate;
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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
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

    public String getPaymentType() { return paymentType; }
    public void setPaymentType(String paymentType) { this.paymentType = paymentType; }

    public String getCallerName() { return callerName; }
    public void setCallerName(String callerName) { this.callerName = callerName; }

    public BigDecimal getEnrAmount() { return enrAmount; }
    public void setEnrAmount(BigDecimal enrAmount) { this.enrAmount = enrAmount; }
}
