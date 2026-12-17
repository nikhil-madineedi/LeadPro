package com.recovery.crm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class CustomerDetailDto {
    private Long id;
    private Long importId;
    private Integer rowNumber;
    private String importFileName;
    private LocalDateTime createdAt;

    // Separate Agency Recovery Summary (does not alter original bank fields)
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
    private String tracingRequired;
    private String tracingAttempted;
    private String tracedStatus;

    // A. Basic Information
    private String realid;
    private String bank;
    private String reportingMonth;
    private String customerId;
    private String firstName;
    private String lastName;
    private String occupation;

    // B. Location Information
    private String state;
    private String city;
    private String pincode;
    private String appLatestCity;
    private String blueDartAddress;
    private String address;

    // C. Contact Information
    private String primaryPhoneNo;
    private String email;
    private String alternatePhoneNo1;
    private String alternatePhoneNo2;
    private String alternatePhoneNo3;
    private String alternatePhoneNo4;
    private String alternatePhoneNo5;

    // D. Loan and Financial Information
    private BigDecimal monthTad;
    private BigDecimal monthStartEnr;
    private BigDecimal monthMad;
    private BigDecimal credtLimit;
    private BigDecimal osPrincipalMonthend;
    private BigDecimal currentEmiLienBal;
    private BigDecimal lastPaidAmt;
    private BigDecimal finalStabAmt;
    private BigDecimal finalRb1Amt;
    private BigDecimal finalRb2Amt;
    private BigDecimal finalRb3Amt;
    private BigDecimal finalRb4Amt;
    private BigDecimal finalRb5Amt;

    // E. Payment Information
    private String currentBillDate;
    private String lastPaymentDate;
    private String billDate;
    private Integer dpdMonthend;

    // F. Eligibility and Offers
    private String reacteligible;
    private String reactkey;
    private String emieligible;
    private String emibasis;
    private String emiofferexpirydate;
    private String reactexpirydate;

    // G. Account and Block Information
    private String cdBucket1; // Bank CD Bucket (first cd_bucket)
    private String blockCodeMan;
    private String blockCodeSys;
    private String blockCodeCard;

    // H. Agency and Allocation Information
    private String agencyDecember;
    private String cdBucket2; // Agency CD Bucket (second cd_bucket)
    private String retain;
    private String lastMonthAllocation;
    private String lastMonthCallerName;
    private String thisMonth;
    private String tcName;

    // I. App Information
    private String appLoginLatest;

    // Any extra columns from non-standard bank templates
    private Map<String, String> extraFields = new LinkedHashMap<>();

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

    public Integer getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(Integer rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getImportFileName() {
        return importFileName;
    }

    public void setImportFileName(String importFileName) {
        this.importFileName = importFileName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getRealid() {
        return realid;
    }

    public void setRealid(String realid) {
        this.realid = realid;
    }

    public String getBank() {
        return bank;
    }

    public void setBank(String bank) {
        this.bank = bank;
    }

    public String getReportingMonth() {
        return reportingMonth;
    }

    public void setReportingMonth(String reportingMonth) {
        this.reportingMonth = reportingMonth;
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

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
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

    public String getAppLatestCity() {
        return appLatestCity;
    }

    public void setAppLatestCity(String appLatestCity) {
        this.appLatestCity = appLatestCity;
    }

    public String getBlueDartAddress() {
        return blueDartAddress;
    }

    public void setBlueDartAddress(String blueDartAddress) {
        this.blueDartAddress = blueDartAddress;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPrimaryPhoneNo() {
        return primaryPhoneNo;
    }

    public void setPrimaryPhoneNo(String primaryPhoneNo) {
        this.primaryPhoneNo = primaryPhoneNo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAlternatePhoneNo1() {
        return alternatePhoneNo1;
    }

    public void setAlternatePhoneNo1(String alternatePhoneNo1) {
        this.alternatePhoneNo1 = alternatePhoneNo1;
    }

    public String getAlternatePhoneNo2() {
        return alternatePhoneNo2;
    }

    public void setAlternatePhoneNo2(String alternatePhoneNo2) {
        this.alternatePhoneNo2 = alternatePhoneNo2;
    }

    public String getAlternatePhoneNo3() {
        return alternatePhoneNo3;
    }

    public void setAlternatePhoneNo3(String alternatePhoneNo3) {
        this.alternatePhoneNo3 = alternatePhoneNo3;
    }

    public String getAlternatePhoneNo4() {
        return alternatePhoneNo4;
    }

    public void setAlternatePhoneNo4(String alternatePhoneNo4) {
        this.alternatePhoneNo4 = alternatePhoneNo4;
    }

    public String getAlternatePhoneNo5() {
        return alternatePhoneNo5;
    }

    public void setAlternatePhoneNo5(String alternatePhoneNo5) {
        this.alternatePhoneNo5 = alternatePhoneNo5;
    }

    public BigDecimal getMonthTad() {
        return monthTad;
    }

    public void setMonthTad(BigDecimal monthTad) {
        this.monthTad = monthTad;
    }

    public BigDecimal getMonthStartEnr() {
        return monthStartEnr;
    }

    public void setMonthStartEnr(BigDecimal monthStartEnr) {
        this.monthStartEnr = monthStartEnr;
    }

    public BigDecimal getMonthMad() {
        return monthMad;
    }

    public void setMonthMad(BigDecimal monthMad) {
        this.monthMad = monthMad;
    }

    public BigDecimal getCredtLimit() {
        return credtLimit;
    }

    public void setCredtLimit(BigDecimal credtLimit) {
        this.credtLimit = credtLimit;
    }

    public BigDecimal getOsPrincipalMonthend() {
        return osPrincipalMonthend;
    }

    public void setOsPrincipalMonthend(BigDecimal osPrincipalMonthend) {
        this.osPrincipalMonthend = osPrincipalMonthend;
    }

    public BigDecimal getCurrentEmiLienBal() {
        return currentEmiLienBal;
    }

    public void setCurrentEmiLienBal(BigDecimal currentEmiLienBal) {
        this.currentEmiLienBal = currentEmiLienBal;
    }

    public BigDecimal getLastPaidAmt() {
        return lastPaidAmt;
    }

    public void setLastPaidAmt(BigDecimal lastPaidAmt) {
        this.lastPaidAmt = lastPaidAmt;
    }

    public BigDecimal getFinalStabAmt() {
        return finalStabAmt;
    }

    public void setFinalStabAmt(BigDecimal finalStabAmt) {
        this.finalStabAmt = finalStabAmt;
    }

    public BigDecimal getFinalRb1Amt() {
        return finalRb1Amt;
    }

    public void setFinalRb1Amt(BigDecimal finalRb1Amt) {
        this.finalRb1Amt = finalRb1Amt;
    }

    public BigDecimal getFinalRb2Amt() {
        return finalRb2Amt;
    }

    public void setFinalRb2Amt(BigDecimal finalRb2Amt) {
        this.finalRb2Amt = finalRb2Amt;
    }

    public BigDecimal getFinalRb3Amt() {
        return finalRb3Amt;
    }

    public void setFinalRb3Amt(BigDecimal finalRb3Amt) {
        this.finalRb3Amt = finalRb3Amt;
    }

    public BigDecimal getFinalRb4Amt() {
        return finalRb4Amt;
    }

    public void setFinalRb4Amt(BigDecimal finalRb4Amt) {
        this.finalRb4Amt = finalRb4Amt;
    }

    public BigDecimal getFinalRb5Amt() {
        return finalRb5Amt;
    }

    public void setFinalRb5Amt(BigDecimal finalRb5Amt) {
        this.finalRb5Amt = finalRb5Amt;
    }

    public String getCurrentBillDate() {
        return currentBillDate;
    }

    public void setCurrentBillDate(String currentBillDate) {
        this.currentBillDate = currentBillDate;
    }

    public String getLastPaymentDate() {
        return lastPaymentDate;
    }

    public void setLastPaymentDate(String lastPaymentDate) {
        this.lastPaymentDate = lastPaymentDate;
    }

    public String getBillDate() {
        return billDate;
    }

    public void setBillDate(String billDate) {
        this.billDate = billDate;
    }

    public Integer getDpdMonthend() {
        return dpdMonthend;
    }

    public void setDpdMonthend(Integer dpdMonthend) {
        this.dpdMonthend = dpdMonthend;
    }

    public String getReacteligible() {
        return reacteligible;
    }

    public void setReacteligible(String reacteligible) {
        this.reacteligible = reacteligible;
    }

    public String getReactkey() {
        return reactkey;
    }

    public void setReactkey(String reactkey) {
        this.reactkey = reactkey;
    }

    public String getEmieligible() {
        return emieligible;
    }

    public void setEmieligible(String emieligible) {
        this.emieligible = emieligible;
    }

    public String getEmibasis() {
        return emibasis;
    }

    public void setEmibasis(String emibasis) {
        this.emibasis = emibasis;
    }

    public String getEmiofferexpirydate() {
        return emiofferexpirydate;
    }

    public void setEmiofferexpirydate(String emiofferexpirydate) {
        this.emiofferexpirydate = emiofferexpirydate;
    }

    public String getReactexpirydate() {
        return reactexpirydate;
    }

    public void setReactexpirydate(String reactexpirydate) {
        this.reactexpirydate = reactexpirydate;
    }

    public String getCdBucket1() {
        return cdBucket1;
    }

    public void setCdBucket1(String cdBucket1) {
        this.cdBucket1 = cdBucket1;
    }

    public String getBlockCodeMan() {
        return blockCodeMan;
    }

    public void setBlockCodeMan(String blockCodeMan) {
        this.blockCodeMan = blockCodeMan;
    }

    public String getBlockCodeSys() {
        return blockCodeSys;
    }

    public void setBlockCodeSys(String blockCodeSys) {
        this.blockCodeSys = blockCodeSys;
    }

    public String getBlockCodeCard() {
        return blockCodeCard;
    }

    public void setBlockCodeCard(String blockCodeCard) {
        this.blockCodeCard = blockCodeCard;
    }

    public String getAgencyDecember() {
        return agencyDecember;
    }

    public void setAgencyDecember(String agencyDecember) {
        this.agencyDecember = agencyDecember;
    }

    public String getCdBucket2() {
        return cdBucket2;
    }

    public void setCdBucket2(String cdBucket2) {
        this.cdBucket2 = cdBucket2;
    }

    public String getRetain() {
        return retain;
    }

    public void setRetain(String retain) {
        this.retain = retain;
    }

    public String getLastMonthAllocation() {
        return lastMonthAllocation;
    }

    public void setLastMonthAllocation(String lastMonthAllocation) {
        this.lastMonthAllocation = lastMonthAllocation;
    }

    public String getLastMonthCallerName() {
        return lastMonthCallerName;
    }

    public void setLastMonthCallerName(String lastMonthCallerName) {
        this.lastMonthCallerName = lastMonthCallerName;
    }

    public String getThisMonth() {
        return thisMonth;
    }

    public void setThisMonth(String thisMonth) {
        this.thisMonth = thisMonth;
    }

    public String getAppLoginLatest() {
        return appLoginLatest;
    }

    public void setAppLoginLatest(String appLoginLatest) {
        this.appLoginLatest = appLoginLatest;
    }

    public Map<String, String> getExtraFields() {
        return extraFields;
    }

    public void setExtraFields(Map<String, String> extraFields) {
        this.extraFields = extraFields;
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

    public String getTracingRequired() { return tracingRequired; }
    public void setTracingRequired(String tracingRequired) { this.tracingRequired = tracingRequired; }

    public String getTracingAttempted() { return tracingAttempted; }
    public void setTracingAttempted(String tracingAttempted) { this.tracingAttempted = tracingAttempted; }

    public String getTracedStatus() { return tracedStatus; }
    public void setTracedStatus(String tracedStatus) { this.tracedStatus = tracedStatus; }
}
