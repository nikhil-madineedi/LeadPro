package com.recovery.crm.dto;

public class EmployeeActivitySummaryDto {
    private String employeeName;
    private long activityCount;
    private long uniqueCustomersContacted;

    public EmployeeActivitySummaryDto() {
    }

    public EmployeeActivitySummaryDto(String employeeName, long activityCount, long uniqueCustomersContacted) {
        this.employeeName = employeeName;
        this.activityCount = activityCount;
        this.uniqueCustomersContacted = uniqueCustomersContacted;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public long getActivityCount() {
        return activityCount;
    }

    public void setActivityCount(long activityCount) {
        this.activityCount = activityCount;
    }

    public long getUniqueCustomersContacted() {
        return uniqueCustomersContacted;
    }

    public void setUniqueCustomersContacted(long uniqueCustomersContacted) {
        this.uniqueCustomersContacted = uniqueCustomersContacted;
    }
}
