package com.recovery.crm.dto;

public class RowErrorDto {
    private int rowNumber;
    private String columnName;
    private String message;

    public RowErrorDto() {
    }

    public RowErrorDto(int rowNumber, String columnName, String message) {
        this.rowNumber = rowNumber;
        this.columnName = columnName;
        this.message = message;
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
