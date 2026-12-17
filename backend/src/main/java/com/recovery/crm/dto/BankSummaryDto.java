package com.recovery.crm.dto;

import java.math.BigDecimal;

public class BankSummaryDto {
    private String bankName;
    private long customerCount;
    private BigDecimal totalOutstandingPrincipal;
    private BigDecimal totalMonthTad;
    private BigDecimal totalMonthMad;
    private String latestReportingMonth;

    public BankSummaryDto() {
    }

    public BankSummaryDto(String bankName, long customerCount, BigDecimal totalOutstandingPrincipal,
                          BigDecimal totalMonthTad, BigDecimal totalMonthMad, String latestReportingMonth) {
        this.bankName = bankName;
        this.customerCount = customerCount;
        this.totalOutstandingPrincipal = totalOutstandingPrincipal;
        this.totalMonthTad = totalMonthTad;
        this.totalMonthMad = totalMonthMad;
        this.latestReportingMonth = latestReportingMonth;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public long getCustomerCount() {
        return customerCount;
    }

    public void setCustomerCount(long customerCount) {
        this.customerCount = customerCount;
    }

    public BigDecimal getTotalOutstandingPrincipal() {
        return totalOutstandingPrincipal;
    }

    public void setTotalOutstandingPrincipal(BigDecimal totalOutstandingPrincipal) {
        this.totalOutstandingPrincipal = totalOutstandingPrincipal;
    }

    public BigDecimal getTotalMonthTad() {
        return totalMonthTad;
    }

    public void setTotalMonthTad(BigDecimal totalMonthTad) {
        this.totalMonthTad = totalMonthTad;
    }

    public BigDecimal getTotalMonthMad() {
        return totalMonthMad;
    }

    public void setTotalMonthMad(BigDecimal totalMonthMad) {
        this.totalMonthMad = totalMonthMad;
    }

    public String getLatestReportingMonth() {
        return latestReportingMonth;
    }

    public void setLatestReportingMonth(String latestReportingMonth) {
        this.latestReportingMonth = latestReportingMonth;
    }
}
