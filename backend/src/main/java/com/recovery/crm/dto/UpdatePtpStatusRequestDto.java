package com.recovery.crm.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDate;

public class UpdatePtpStatusRequestDto {
    @NotBlank(message = "PTP status is required")
    private String status;

    private BigDecimal paidAmount;
    private LocalDate paymentDate;
    private String paymentMode;
    private String referenceNumber;
    private String remarks;

    // For BROKEN status or REVISED PTP follow-ups
    private String reason;
    private LocalDate nextFollowUpDate;

    // For REVISED status: optional new promise details
    private BigDecimal revisedPromisedAmount;
    private LocalDate revisedPromiseDate;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDate getNextFollowUpDate() {
        return nextFollowUpDate;
    }

    public void setNextFollowUpDate(LocalDate nextFollowUpDate) {
        this.nextFollowUpDate = nextFollowUpDate;
    }

    public BigDecimal getRevisedPromisedAmount() {
        return revisedPromisedAmount;
    }

    public void setRevisedPromisedAmount(BigDecimal revisedPromisedAmount) {
        this.revisedPromisedAmount = revisedPromisedAmount;
    }

    public LocalDate getRevisedPromiseDate() {
        return revisedPromiseDate;
    }

    public void setRevisedPromiseDate(LocalDate revisedPromiseDate) {
        this.revisedPromiseDate = revisedPromiseDate;
    }
}
