package com.recovery.crm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class CreateBptpRequestDto {
    @NotNull(message = "PTP record ID is required")
    private Long ptpId;

    private LocalDate brokenDate;

    @NotBlank(message = "Reason for broken promise is required")
    private String reason;

    private String remarks;
    private LocalDate nextFollowUpDate;

    public Long getPtpId() {
        return ptpId;
    }

    public void setPtpId(Long ptpId) {
        this.ptpId = ptpId;
    }

    public LocalDate getBrokenDate() {
        return brokenDate;
    }

    public void setBrokenDate(LocalDate brokenDate) {
        this.brokenDate = brokenDate;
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
}
