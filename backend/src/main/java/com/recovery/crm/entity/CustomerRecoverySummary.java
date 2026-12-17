package com.recovery.crm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Stores mutable agency recovery state separately from the immutable bank-provided Customer entity.
 */
@Entity
@Table(name = "customer_recovery_summary", indexes = {
        @Index(name = "idx_crs_employee", columnList = "assigned_employee_id"),
        @Index(name = "idx_crs_status", columnList = "latest_recovery_status"),
        @Index(name = "idx_crs_followup", columnList = "next_follow_up_date")
})
public class CustomerRecoverySummary {

    @Id
    @Column(name = "customer_id")
    private Long customerId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_employee_id")
    private Employee assignedEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_regional_head_id")
    private Employee assignedRegionalHead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @Column(name = "assigned_employee_name", length = 150)
    private String assignedEmployeeName;

    @Column(name = "assigned_regional_head_name", length = 150)
    private String assignedRegionalHeadName;

    @Column(name = "last_caller_name", length = 150)
    private String lastCallerName;

    @Column(name = "payment_status", length = 50)
    private String paymentStatus;

    @Column(name = "latest_collection_amount", precision = 18, scale = 2)
    private java.math.BigDecimal latestCollectionAmount;

    @Column(name = "latest_collection_date")
    private LocalDate latestCollectionDate;

    @Column(name = "dispo_status", columnDefinition = "TEXT")
    private String dispoStatus;

    @Column(name = "tracing_required", columnDefinition = "TEXT")
    private String tracingRequired;

    @Column(name = "tracing_attempted", columnDefinition = "TEXT")
    private String tracingAttempted;

    @Column(name = "traced_status", columnDefinition = "TEXT")
    private String tracedStatus;

    @Column(name = "last_contacted_at")
    private LocalDateTime lastContactedAt;

    @Column(name = "next_follow_up_date")
    private LocalDate nextFollowUpDate;

    @Column(name = "latest_recovery_status", length = 100)
    private String latestRecoveryStatus;

    @Column(name = "assignment_flag", length = 50)
    private String assignmentFlag;

    @Column(name = "assignment_flag_reason", length = 500)
    private String assignmentFlagReason;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Employee getAssignedEmployee() {
        return assignedEmployee;
    }

    public void setAssignedEmployee(Employee assignedEmployee) {
        this.assignedEmployee = assignedEmployee;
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

    public Region getRegion() {
        return region;
    }

    public void setRegion(Region region) {
        this.region = region;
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

    public Employee getAssignedRegionalHead() {
        return assignedRegionalHead;
    }

    public void setAssignedRegionalHead(Employee assignedRegionalHead) {
        this.assignedRegionalHead = assignedRegionalHead;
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

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public java.math.BigDecimal getLatestCollectionAmount() {
        return latestCollectionAmount;
    }

    public void setLatestCollectionAmount(java.math.BigDecimal latestCollectionAmount) {
        this.latestCollectionAmount = latestCollectionAmount;
    }

    public LocalDate getLatestCollectionDate() {
        return latestCollectionDate;
    }

    public void setLatestCollectionDate(LocalDate latestCollectionDate) {
        this.latestCollectionDate = latestCollectionDate;
    }

    public String getDispoStatus() {
        return dispoStatus;
    }

    public void setDispoStatus(String dispoStatus) {
        this.dispoStatus = dispoStatus;
    }

    public String getTracingRequired() {
        return tracingRequired;
    }

    public void setTracingRequired(String tracingRequired) {
        this.tracingRequired = tracingRequired;
    }

    public String getTracingAttempted() {
        return tracingAttempted;
    }

    public void setTracingAttempted(String tracingAttempted) {
        this.tracingAttempted = tracingAttempted;
    }

    public String getTracedStatus() {
        return tracedStatus;
    }

    public void setTracedStatus(String tracedStatus) {
        this.tracedStatus = tracedStatus;
    }
}
