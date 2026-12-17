package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PtpRecordDto {
    private Long id;
    private Long customerDbId;
    private String customerId;
    private String realid;
    private String customerName;
    private String primaryPhoneNo;
    private String cdBucket;
    private Long employeeId;
    private String employeeName;
    private Long regionId;
    private String regionName;
    private Long originalPtpId;
    private BigDecimal promisedAmount;
    private BigDecimal paidAmount;
    private LocalDate promiseDate;
    private String promiseRemarks;
    private String status;
    private String paymentType;
    private String callerName;
    private BigDecimal enrAmount;
    private boolean needsVerification;
    private LocalDateTime createdDate;
    private LocalDateTime updatedAt;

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

    public BigDecimal getPromisedAmount() {
        return promisedAmount;
    }

    public void setPromisedAmount(BigDecimal promisedAmount) {
        this.promisedAmount = promisedAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public LocalDate getPromiseDate() {
        return promiseDate;
    }

    public void setPromiseDate(LocalDate promiseDate) {
        this.promiseDate = promiseDate;
    }

    public String getPromiseRemarks() {
        return promiseRemarks;
    }

    public void setPromiseRemarks(String promiseRemarks) {
        this.promiseRemarks = promiseRemarks;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isNeedsVerification() {
        return needsVerification;
    }

    public void setNeedsVerification(boolean needsVerification) {
        this.needsVerification = needsVerification;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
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

    public Long getOriginalPtpId() {
        return originalPtpId;
    }

    public void setOriginalPtpId(Long originalPtpId) {
        this.originalPtpId = originalPtpId;
    }

    public String getPaymentType() { return paymentType; }
    public void setPaymentType(String paymentType) { this.paymentType = paymentType; }

    public String getCallerName() { return callerName; }
    public void setCallerName(String callerName) { this.callerName = callerName; }

    public BigDecimal getEnrAmount() { return enrAmount; }
    public void setEnrAmount(BigDecimal enrAmount) { this.enrAmount = enrAmount; }
}
