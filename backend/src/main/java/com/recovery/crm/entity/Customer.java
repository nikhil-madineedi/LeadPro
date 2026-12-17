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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customer_id", columnList = "customer_id"),
        @Index(name = "idx_primary_phone", columnList = "primary_phone_no"),
        @Index(name = "idx_state_city", columnList = "state, city"),
        @Index(name = "idx_cd_bucket_1", columnList = "cd_bucket_1"),
        @Index(name = "idx_occupation", columnList = "occupation"),
        @Index(name = "idx_agency_december", columnList = "agency_december"),
        @Index(name = "idx_bank", columnList = "bank"),
        @Index(name = "idx_import_id", columnList = "import_id"),
        @Index(name = "idx_customer_region", columnList = "region_id")
})
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "import_id", nullable = false)
    private Long importId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @Column(name = "row_number")
    private Integer rowNumber;

    // A. Basic Information
    @Column(name = "real_id", length = 100)
    private String realid;

    @Column(name = "bank", length = 150)
    private String bank;

    @Column(name = "reporting_month", length = 50)
    private String reportingMonth;

    @Column(name = "customer_id", length = 100)
    private String customerId;

    @Column(name = "first_name", length = 150)
    private String firstName;

    @Column(name = "last_name", length = 150)
    private String lastName;

    @Column(name = "occupation", length = 150)
    private String occupation;

    // B. Location Information
    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "pincode", length = 30)
    private String pincode;

    @Column(name = "app_latest_city", length = 150)
    private String appLatestCity;

    @Column(name = "blue_dart_address", columnDefinition = "TEXT")
    private String blueDartAddress;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    // C. Contact Information (stored as String to preserve leading zeros)
    @Column(name = "primary_phone_no", length = 40)
    private String primaryPhoneNo;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "alternate_phone_no_1", length = 40)
    private String alternatePhoneNo1;

    @Column(name = "alternate_phone_no_2", length = 40)
    private String alternatePhoneNo2;

    @Column(name = "alternate_phone_no_3", length = 40)
    private String alternatePhoneNo3;

    @Column(name = "alternate_phone_no_4", length = 40)
    private String alternatePhoneNo4;

    @Column(name = "alternate_phone_no_5", length = 40)
    private String alternatePhoneNo5;

    // D. Loan and Financial Information
    @Column(name = "month_tad", precision = 18, scale = 2)
    private BigDecimal monthTad;

    @Column(name = "month_start_enr", precision = 18, scale = 2)
    private BigDecimal monthStartEnr;

    @Column(name = "month_mad", precision = 18, scale = 2)
    private BigDecimal monthMad;

    @Column(name = "credt_limit", precision = 18, scale = 2)
    private BigDecimal credtLimit;

    @Column(name = "os_principal_monthend", precision = 18, scale = 2)
    private BigDecimal osPrincipalMonthend;

    @Column(name = "current_emi_lien_bal", precision = 18, scale = 2)
    private BigDecimal currentEmiLienBal;

    @Column(name = "last_paid_amt", precision = 18, scale = 2)
    private BigDecimal lastPaidAmt;

    @Column(name = "final_stab_amt", precision = 18, scale = 2)
    private BigDecimal finalStabAmt;

    @Column(name = "final_rb1_amt", precision = 18, scale = 2)
    private BigDecimal finalRb1Amt;

    @Column(name = "final_rb2_amt", precision = 18, scale = 2)
    private BigDecimal finalRb2Amt;

    @Column(name = "final_rb3_amt", precision = 18, scale = 2)
    private BigDecimal finalRb3Amt;

    @Column(name = "final_rb4_amt", precision = 18, scale = 2)
    private BigDecimal finalRb4Amt;

    @Column(name = "final_rb5_amt", precision = 18, scale = 2)
    private BigDecimal finalRb5Amt;

    // E. Payment Information
    @Column(name = "current_bill_date", length = 50)
    private String currentBillDate;

    @Column(name = "last_payment_date", length = 50)
    private String lastPaymentDate;

    @Column(name = "bill_date", length = 50)
    private String billDate;

    @Column(name = "dpd_monthend")
    private Integer dpdMonthend;

    // F. Eligibility and Offers
    @Column(name = "react_eligible", length = 100)
    private String reacteligible;

    @Column(name = "react_key", length = 100)
    private String reactkey;

    @Column(name = "emi_eligible", length = 100)
    private String emieligible;

    @Column(name = "emi_basis", length = 150)
    private String emibasis;

    @Column(name = "emi_offer_expiry_date", length = 50)
    private String emiofferexpirydate;

    @Column(name = "react_expiry_date", length = 50)
    private String reactexpirydate;

    // G. Account and Block Information
    @Column(name = "cd_bucket_1", length = 50)
    private String cdBucket1;

    @Column(name = "block_code_man", length = 50)
    private String blockCodeMan;

    @Column(name = "block_code_sys", length = 50)
    private String blockCodeSys;

    @Column(name = "block_code_card", length = 50)
    private String blockCodeCard;

    // H. Agency and Allocation Information
    @Column(name = "agency_december", length = 150)
    private String agencyDecember;

    @Column(name = "cd_bucket_2", length = 50)
    private String cdBucket2;

    @Column(name = "retain_flag", length = 100)
    private String retain;

    @Column(name = "last_month_allocation", length = 150)
    private String lastMonthAllocation;

    @Column(name = "last_month_caller_name", length = 150)
    private String lastMonthCallerName;

    @Column(name = "tc_name", length = 150)
    private String tcName;

    @jakarta.persistence.Transient
    private String importedRegionHint;

    @jakarta.persistence.Transient
    private Employee autoAssignEmployee;

    @jakarta.persistence.Transient
    private String autoAssignFlag;

    @jakarta.persistence.Transient
    private String autoAssignReason;

    @Column(name = "this_month", length = 150)
    private String thisMonth;

    // I. App Information
    @Column(name = "app_login_latest", length = 100)
    private String appLoginLatest;

    // Dynamic / Original Preservation
    @Column(name = "extra_fields_json", columnDefinition = "LONGTEXT")
    private String extraFieldsJson;

    @Column(name = "raw_row_json", columnDefinition = "LONGTEXT")
    private String rawRowJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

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

    public String getExtraFieldsJson() {
        return extraFieldsJson;
    }

    public void setExtraFieldsJson(String extraFieldsJson) {
        this.extraFieldsJson = extraFieldsJson;
    }

    public String getRawRowJson() {
        return rawRowJson;
    }

    public void setRawRowJson(String rawRowJson) {
        this.rawRowJson = rawRowJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Region getRegion() {
        return region;
    }

    public void setRegion(Region region) {
        this.region = region;
    }

    public String getTcName() {
        return tcName;
    }

    public void setTcName(String tcName) {
        this.tcName = tcName;
    }

    public String getImportedRegionHint() {
        return importedRegionHint;
    }

    public void setImportedRegionHint(String importedRegionHint) {
        this.importedRegionHint = importedRegionHint;
    }

    public Employee getAutoAssignEmployee() {
        return autoAssignEmployee;
    }

    public void setAutoAssignEmployee(Employee autoAssignEmployee) {
        this.autoAssignEmployee = autoAssignEmployee;
    }

    public String getAutoAssignFlag() {
        return autoAssignFlag;
    }

    public void setAutoAssignFlag(String autoAssignFlag) {
        this.autoAssignFlag = autoAssignFlag;
    }

    public String getAutoAssignReason() {
        return autoAssignReason;
    }

    public void setAutoAssignReason(String autoAssignReason) {
        this.autoAssignReason = autoAssignReason;
    }
}
