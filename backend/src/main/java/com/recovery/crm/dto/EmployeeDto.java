package com.recovery.crm.dto;

import java.time.LocalDate;
import java.util.List;

public class EmployeeDto {
    private Long id;
    private String employeeCode;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private Long managerId;
    private Long regionId;
    private String regionName;
    private List<Long> assignedRegionIds;
    private LocalDate dateJoined;
    private boolean active;
    private long assignedCustomerCount;
    private long fulfilledPtpCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }

    public Long getRegionId() {
        return regionId;
    }

    public void setRegionId(Long regionId) {
        this.regionId = regionId;
    }

    public String getRegionName() {
        return regionName;
    }

    public void setRegionName(String regionName) {
        this.regionName = regionName;
    }

    public List<Long> getAssignedRegionIds() {
        return assignedRegionIds;
    }

    public void setAssignedRegionIds(List<Long> assignedRegionIds) {
        this.assignedRegionIds = assignedRegionIds;
    }

    public LocalDate getDateJoined() {
        return dateJoined;
    }

    public void setDateJoined(LocalDate dateJoined) {
        this.dateJoined = dateJoined;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getAssignedCustomerCount() {
        return assignedCustomerCount;
    }

    public void setAssignedCustomerCount(long assignedCustomerCount) {
        this.assignedCustomerCount = assignedCustomerCount;
    }

    public long getFulfilledPtpCount() {
        return fulfilledPtpCount;
    }

    public void setFulfilledPtpCount(long fulfilledPtpCount) {
        this.fulfilledPtpCount = fulfilledPtpCount;
    }
}
