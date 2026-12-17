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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bptp_records", indexes = {
        @Index(name = "idx_bptp_customer", columnList = "customer_id"),
        @Index(name = "idx_bptp_ptp", columnList = "ptp_id"),
        @Index(name = "idx_bptp_broken_date", columnList = "broken_date"),
        @Index(name = "idx_bptp_employee", columnList = "employee_id")
})
public class BptpRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ptp_id", nullable = false)
    private PtpRecord ptpRecord;

    @Column(name = "promised_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal promisedAmount;

    @Column(name = "original_promised_date", nullable = false)
    private LocalDate originalPromisedDate;

    @Column(name = "broken_date", nullable = false)
    private LocalDate brokenDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @Column(name = "employee_name", nullable = false, length = 150)
    private String employeeName;

    @Column(name = "payment_type", length = 80)
    private String paymentType;

    @Column(name = "caller_name", length = 150)
    private String callerName;

    @Column(name = "enr_amount", precision = 18, scale = 2)
    private BigDecimal enrAmount;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "next_follow_up_date")
    private LocalDate nextFollowUpDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.brokenDate == null) {
            this.brokenDate = LocalDate.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public PtpRecord getPtpRecord() {
        return ptpRecord;
    }

    public void setPtpRecord(PtpRecord ptpRecord) {
        this.ptpRecord = ptpRecord;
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

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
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

    public String getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(String paymentType) {
        this.paymentType = paymentType;
    }

    public String getCallerName() {
        return callerName;
    }

    public void setCallerName(String callerName) {
        this.callerName = callerName;
    }

    public BigDecimal getEnrAmount() {
        return enrAmount;
    }

    public void setEnrAmount(BigDecimal enrAmount) {
        this.enrAmount = enrAmount;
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

    public Region getRegion() {
        return region;
    }

    public void setRegion(Region region) {
        this.region = region;
    }
}
