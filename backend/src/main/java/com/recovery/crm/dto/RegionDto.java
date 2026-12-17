package com.recovery.crm.dto;

public class RegionDto {
    private Long id;
    private String name;
    private String code;
    private String description;
    private String status;
    private Long regionalHeadId;
    private String regionalHeadName;
    private Long designatedTcEmployeeId;
    private String designatedTcName;
    private long employeeCount;
    private long customerCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getRegionalHeadId() {
        return regionalHeadId;
    }

    public void setRegionalHeadId(Long regionalHeadId) {
        this.regionalHeadId = regionalHeadId;
    }

    public String getRegionalHeadName() {
        return regionalHeadName;
    }

    public void setRegionalHeadName(String regionalHeadName) {
        this.regionalHeadName = regionalHeadName;
    }

    public long getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(long employeeCount) {
        this.employeeCount = employeeCount;
    }

    public long getCustomerCount() {
        return customerCount;
    }

    public void setCustomerCount(long customerCount) {
        this.customerCount = customerCount;
    }

    public Long getDesignatedTcEmployeeId() {
        return designatedTcEmployeeId;
    }

    public void setDesignatedTcEmployeeId(Long designatedTcEmployeeId) {
        this.designatedTcEmployeeId = designatedTcEmployeeId;
    }

    public String getDesignatedTcName() {
        return designatedTcName;
    }

    public void setDesignatedTcName(String designatedTcName) {
        this.designatedTcName = designatedTcName;
    }
}
