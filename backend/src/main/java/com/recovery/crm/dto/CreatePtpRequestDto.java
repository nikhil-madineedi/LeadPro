package com.recovery.crm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class CreatePtpRequestDto {
    @NotNull(message = "Customer ID is required")
    private Long customerDbId;

    @NotNull(message = "Promised amount is required")
    @DecimalMin(value = "0.01", message = "Promised amount must be greater than zero")
    private BigDecimal promisedAmount;

    @NotNull(message = "Promise date is required")
    private LocalDate promiseDate;

    private String promiseRemarks;

    public Long getCustomerDbId() {
        return customerDbId;
    }

    public void setCustomerDbId(Long customerDbId) {
        this.customerDbId = customerDbId;
    }

    public BigDecimal getPromisedAmount() {
        return promisedAmount;
    }

    public void setPromisedAmount(BigDecimal promisedAmount) {
        this.promisedAmount = promisedAmount;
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
}
