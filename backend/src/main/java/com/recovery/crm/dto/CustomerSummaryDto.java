package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CustomerSummaryDto {
    private Long id;
    private Long importId;
    private String realid;
    private String customerId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String bank;
    private String state;
    private String city;
    private String pincode;
    private String primaryPhoneNo;
    private BigDecimal monthTad;
    private BigDecimal monthMad;
    private BigDecimal osPrincipalMonthend;
    private Integer dpdMonthend;
    private String cdBucket1;
    private String cdBucket2;
    private String occupation;
    private String agencyDecember;
    private String thisMonth;
    private String tcName;

    // Agency Recovery Tracking Summary
    private Long regionId;
    private String regionName;
    private Long assignedEmployeeId;
    private String assignedEmployeeName;
    private Long assignedRegionalHeadId;
    private String assignedRegionalHeadName;
    private String lastCallerName;
    private LocalDateTime lastContactedAt;
    private LocalDate nextFollowUpDate;
    private String latestRecoveryStatus;
    private String assignmentFlag;
    private String assignmentFlagReason;
    private String paymentStatus;
    private BigDecimal latestCollectionAmount;
    private LocalDate latestCollectionDate;
    private String dispoStatus;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getImportId() {
        return importId;
    }

    public void setImportId(Long importId) {
        this.importId = importId;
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

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getBank() {
        return bank;
    }

    public void setBank(String bank) {
        this.bank = bank;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getPrimaryPhoneNo() {
        return primaryPhoneNo;
    }

    public void setPrimaryPhoneNo(String primaryPhoneNo) {
        this.primaryPhoneNo = primaryPhoneNo;
    }

    public BigDecimal getMonthTad() {
        return monthTad;
    }

    public void setMonthTad(BigDecimal monthTad) {
        this.monthTad = monthTad;
    }

    public BigDecimal getMonthMad() {
        return monthMad;
    }

    public void setMonthMad(BigDecimal monthMad) {
        this.monthMad = monthMad;
    }

    public BigDecimal getOsPrincipalMonthend() {
        return osPrincipalMonthend;
    }

    public void setOsPrincipalMonthend(BigDecimal osPrincipalMonthend) {
        this.osPrincipalMonthend = osPrincipalMonthend;
    }

    public Integer getDpdMonthend() {
        return dpdMonthend;
    }

    public void setDpdMonthend(Integer dpdMonthend) {
        this.dpdMonthend = dpdMonthend;
    }

    public String getCdBucket1() {
        return cdBucket1;
    }

    public void setCdBucket1(String cdBucket1) {
        this.cdBucket1 = cdBucket1;
    }

    public String getCdBucket2() {
        return cdBucket2;
    }

    public void setCdBucket2(String cdBucket2) {
        this.cdBucket2 = cdBucket2;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public String getAgencyDecember() {
        return agencyDecember;
    }

    public void setAgencyDecember(String agencyDecember) {
        this.agencyDecember = agencyDecember;
    }

    public String getThisMonth() {
        return thisMonth;
    }

    public void setThisMonth(String thisMonth) {
        this.thisMonth = thisMonth;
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

    public LocalDateTime getLastContactedAt() {
        return lastContactedAt;
    }

    public void setLastContactedAt(LocalDateTime lastContactedAt) {
        this.lastContactedAt = lastContactedAt;
    }

    public LocalDate getNextFollowUpDate() {
        return nextFollowUpDate;
    }

    public void setNextFollowUpDate(LocalDate nextFollowUpDate) {
        this.nextFollowUpDate = nextFollowUpDate;
    }

    public String getLatestRecoveryStatus() {
        return latestRecoveryStatus;
    }

    public void setLatestRecoveryStatus(String latestRecoveryStatus) {
        this.latestRecoveryStatus = latestRecoveryStatus;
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

    public String getTcName() {
        return tcName;
    }

    public void setTcName(String tcName) {
        this.tcName = tcName;
    }

    public String getAssignmentFlag() {
        return assignmentFlag;
    }

    public void setAssignmentFlag(String assignmentFlag) {
        this.assignmentFlag = assignmentFlag;
    }

    public String getAssignmentFlagReason() {
        return assignmentFlagReason;
    }

    public void setAssignmentFlagReason(String assignmentFlagReason) {
        this.assignmentFlagReason = assignmentFlagReason;
    }

    public Long getAssignedRegionalHeadId() {
        return assignedRegionalHeadId;
    }

    public void setAssignedRegionalHeadId(Long assignedRegionalHeadId) {
        this.assignedRegionalHeadId = assignedRegionalHeadId;
    }

    public String getAssignedRegionalHeadName() {
        return assignedRegionalHeadName;
    }

    public void setAssignedRegionalHeadName(String assignedRegionalHeadName) {
        this.assignedRegionalHeadName = assignedRegionalHeadName;
    }

    public String getLastCallerName() {
        return lastCallerName;
    }

    public void setLastCallerName(String lastCallerName) {
        this.lastCallerName = lastCallerName;
    }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public BigDecimal getLatestCollectionAmount() { return latestCollectionAmount; }
    public void setLatestCollectionAmount(BigDecimal latestCollectionAmount) { this.latestCollectionAmount = latestCollectionAmount; }

    public LocalDate getLatestCollectionDate() { return latestCollectionDate; }
    public void setLatestCollectionDate(LocalDate latestCollectionDate) { this.latestCollectionDate = latestCollectionDate; }

    public String getDispoStatus() { return dispoStatus; }
    public void setDispoStatus(String dispoStatus) { this.dispoStatus = dispoStatus; }
}
