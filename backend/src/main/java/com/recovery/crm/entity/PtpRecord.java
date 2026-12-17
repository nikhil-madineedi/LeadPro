package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ptp_records", indexes = {
        @Index(name = "idx_ptp_customer", columnList = "customer_id"),
        @Index(name = "idx_ptp_status_date", columnList = "status, promise_date"),
        @Index(name = "idx_ptp_employee", columnList = "employee_id")
})
public class PtpRecord {

    public enum PtpStatus {
        ACTIVE,
        FULFILLED,
        PARTIAL_PAYMENT,
        BROKEN,
        REVISED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_ptp_id")
    private PtpRecord originalPtp;

    @Column(name = "employee_name", nullable = false, length = 150)
    private String employeeName;

    @Column(name = "promised_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal promisedAmount;

    @Column(name = "paid_amount", precision = 18, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "promise_date", nullable = false)
    private LocalDate promiseDate;

    @Column(name = "promise_remarks", columnDefinition = "TEXT")
    private String promiseRemarks;

    @Column(name = "payment_type", length = 80)
    private String paymentType;

    @Column(name = "caller_name", length = 150)
    private String callerName;

    @Column(name = "enr_amount", precision = 18, scale = 2)
    private BigDecimal enrAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PtpStatus status = PtpStatus.ACTIVE;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdDate == null) {
            this.createdDate = now;
        }
        this.updatedAt = now;
        if (this.paidAmount == null) {
            this.paidAmount = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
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

    public PtpStatus getStatus() {
        return status;
    }

    public void setStatus(PtpStatus status) {
        this.status = status;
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

    public Region getRegion() {
        return region;
    }

    public void setRegion(Region region) {
        this.region = region;
    }

    public PtpRecord getOriginalPtp() {
        return originalPtp;
    }

    public void setOriginalPtp(PtpRecord originalPtp) {
        this.originalPtp = originalPtp;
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
}
