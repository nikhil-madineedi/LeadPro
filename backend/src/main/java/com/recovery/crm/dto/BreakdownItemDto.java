package com.recovery.crm.dto;

import java.math.BigDecimal;

public class BreakdownItemDto {
    private String label;
    private long count;
    private BigDecimal totalOutstandingPrincipal;

    public BreakdownItemDto() {
    }

    public BreakdownItemDto(String label, long count, BigDecimal totalOutstandingPrincipal) {
        this.label = label;
        this.count = count;
        this.totalOutstandingPrincipal = totalOutstandingPrincipal;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }

    public BigDecimal getTotalOutstandingPrincipal() {
        return totalOutstandingPrincipal;
    }

    public void setTotalOutstandingPrincipal(BigDecimal totalOutstandingPrincipal) {
        this.totalOutstandingPrincipal = totalOutstandingPrincipal;
    }
}
