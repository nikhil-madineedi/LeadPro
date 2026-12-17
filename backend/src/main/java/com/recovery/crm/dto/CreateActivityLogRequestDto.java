package com.recovery.crm.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CreateActivityLogRequestDto {
    private LocalDateTime contactDateTime;
    private String employeeName;

    @NotBlank(message = "Contact method is required")
    private String contactMethod;

    @NotBlank(message = "Contact outcome is required")
    private String contactOutcome;

    @NotBlank(message = "Recovery status is required")
    private String recoveryStatus;

    private String remarks;
    private String customerNotes;
    private LocalDate nextFollowUpDate;
    private String additionalNotes;

    public LocalDateTime getContactDateTime() {
        return contactDateTime;
    }

    public void setContactDateTime(LocalDateTime contactDateTime) {
        this.contactDateTime = contactDateTime;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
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

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
    }
}
