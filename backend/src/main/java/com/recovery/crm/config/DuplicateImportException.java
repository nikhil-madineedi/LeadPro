package com.recovery.crm.config;

import java.time.LocalDateTime;

public class DuplicateImportException extends RuntimeException {
    private final Long existingImportId;
    private final String existingFileName;
    private final LocalDateTime existingUploadDate;

    public DuplicateImportException(String message, Long existingImportId,
                                    String existingFileName, LocalDateTime existingUploadDate) {
        super(message);
        this.existingImportId = existingImportId;
        this.existingFileName = existingFileName;
        this.existingUploadDate = existingUploadDate;
    }

    public Long getExistingImportId() {
        return existingImportId;
    }

    public String getExistingFileName() {
        return existingFileName;
    }

    public LocalDateTime getExistingUploadDate() {
        return existingUploadDate;
    }
}
