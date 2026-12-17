package com.recovery.crm.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recovery.crm.dto.ActivityLogDto;
import com.recovery.crm.dto.BptpRecordDto;
import com.recovery.crm.dto.CustomerDetailDto;
import com.recovery.crm.dto.CustomerSummaryDto;
import com.recovery.crm.dto.EmployeeDto;
import com.recovery.crm.dto.ImportHistoryDto;
import com.recovery.crm.dto.PaymentRecordDto;
import com.recovery.crm.dto.PtpRecordDto;
import com.recovery.crm.dto.RowErrorDto;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.ImportHistory;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.entity.PtpRecord;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CustomerMapper {

    private final ObjectMapper objectMapper;

    public CustomerMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public CustomerSummaryDto toSummaryDto(Customer c, CustomerRecoverySummary summary) {
        CustomerSummaryDto dto = new CustomerSummaryDto();
        dto.setId(c.getId());
        dto.setImportId(c.getImportId());
        dto.setRealid(c.getRealid());
        dto.setCustomerId(c.getCustomerId());
        dto.setFirstName(c.getFirstName());
        dto.setLastName(c.getLastName());
        dto.setFullName(buildFullName(c.getFirstName(), c.getLastName()));
        dto.setBank(c.getBank());
        dto.setState(c.getState());
        dto.setCity(c.getCity());
        dto.setPincode(c.getPincode());
        dto.setPrimaryPhoneNo(c.getPrimaryPhoneNo());
        dto.setMonthTad(c.getMonthTad());
        dto.setMonthMad(c.getMonthMad());
        dto.setOsPrincipalMonthend(c.getOsPrincipalMonthend());
        dto.setDpdMonthend(c.getDpdMonthend());
        dto.setCdBucket1(c.getCdBucket1());
        dto.setCdBucket2(c.getCdBucket2());
        dto.setOccupation(c.getOccupation());
        dto.setAgencyDecember(c.getAgencyDecember());
        dto.setThisMonth(c.getThisMonth());
        dto.setTcName(c.getTcName());

        if (c.getRegion() != null) {
            dto.setRegionId(c.getRegion().getId());
            dto.setRegionName(c.getRegion().getName());
        }
        if (summary != null) {
            if (summary.getAssignedEmployee() != null) {
                dto.setAssignedEmployeeId(summary.getAssignedEmployee().getId());
            }
            dto.setAssignedEmployeeName(summary.getAssignedEmployeeName());
            if (summary.getAssignedRegionalHead() != null) {
                dto.setAssignedRegionalHeadId(summary.getAssignedRegionalHead().getId());
            }
            dto.setAssignedRegionalHeadName(summary.getAssignedRegionalHeadName());
            dto.setLastCallerName(summary.getLastCallerName());
            dto.setLastContactedAt(summary.getLastContactedAt());
            dto.setNextFollowUpDate(summary.getNextFollowUpDate());
            dto.setLatestRecoveryStatus(summary.getLatestRecoveryStatus());
            dto.setAssignmentFlag(summary.getAssignmentFlag());
            dto.setAssignmentFlagReason(summary.getAssignmentFlagReason());
            dto.setPaymentStatus(summary.getPaymentStatus());
            dto.setLatestCollectionAmount(summary.getLatestCollectionAmount());
            dto.setLatestCollectionDate(summary.getLatestCollectionDate());
            dto.setDispoStatus(summary.getDispoStatus());
        }
        return dto;
    }

    public CustomerDetailDto toDetailDto(Customer c, String importFileName, CustomerRecoverySummary summary) {
        CustomerDetailDto dto = new CustomerDetailDto();
        dto.setId(c.getId());
        dto.setImportId(c.getImportId());
        dto.setRowNumber(c.getRowNumber());
        dto.setImportFileName(importFileName);
        dto.setCreatedAt(c.getCreatedAt());

        if (c.getRegion() != null) {
            dto.setRegionId(c.getRegion().getId());
            dto.setRegionName(c.getRegion().getName());
        }
        if (summary != null) {
            if (summary.getAssignedEmployee() != null) {
                dto.setAssignedEmployeeId(summary.getAssignedEmployee().getId());
            }
            dto.setAssignedEmployeeName(summary.getAssignedEmployeeName());
            if (summary.getAssignedRegionalHead() != null) {
                dto.setAssignedRegionalHeadId(summary.getAssignedRegionalHead().getId());
            }
            dto.setAssignedRegionalHeadName(summary.getAssignedRegionalHeadName());
            dto.setLastCallerName(summary.getLastCallerName());
            dto.setLastContactedAt(summary.getLastContactedAt());
            dto.setNextFollowUpDate(summary.getNextFollowUpDate());
            dto.setLatestRecoveryStatus(summary.getLatestRecoveryStatus());
            dto.setAssignmentFlag(summary.getAssignmentFlag());
            dto.setAssignmentFlagReason(summary.getAssignmentFlagReason());
            dto.setPaymentStatus(summary.getPaymentStatus());
            dto.setLatestCollectionAmount(summary.getLatestCollectionAmount());
            dto.setLatestCollectionDate(summary.getLatestCollectionDate());
            dto.setDispoStatus(summary.getDispoStatus());
            dto.setTracingRequired(summary.getTracingRequired());
            dto.setTracingAttempted(summary.getTracingAttempted());
            dto.setTracedStatus(summary.getTracedStatus());
        }

        // A. Basic Information
        dto.setRealid(c.getRealid());
        dto.setBank(c.getBank());
        dto.setReportingMonth(c.getReportingMonth());
        dto.setCustomerId(c.getCustomerId());
        dto.setFirstName(c.getFirstName());
        dto.setLastName(c.getLastName());
        dto.setOccupation(c.getOccupation());

        // B. Location Information
        dto.setState(c.getState());
        dto.setCity(c.getCity());
        dto.setPincode(c.getPincode());
        dto.setAppLatestCity(c.getAppLatestCity());
        dto.setBlueDartAddress(c.getBlueDartAddress());
        dto.setAddress(c.getAddress());

        // C. Contact Information
        dto.setPrimaryPhoneNo(c.getPrimaryPhoneNo());
        dto.setEmail(c.getEmail());
        dto.setAlternatePhoneNo1(c.getAlternatePhoneNo1());
        dto.setAlternatePhoneNo2(c.getAlternatePhoneNo2());
        dto.setAlternatePhoneNo3(c.getAlternatePhoneNo3());
        dto.setAlternatePhoneNo4(c.getAlternatePhoneNo4());
        dto.setAlternatePhoneNo5(c.getAlternatePhoneNo5());

        // D. Loan and Financial Information
        dto.setMonthTad(c.getMonthTad());
        dto.setMonthStartEnr(c.getMonthStartEnr());
        dto.setMonthMad(c.getMonthMad());
        dto.setCredtLimit(c.getCredtLimit());
        dto.setOsPrincipalMonthend(c.getOsPrincipalMonthend());
        dto.setCurrentEmiLienBal(c.getCurrentEmiLienBal());
        dto.setLastPaidAmt(c.getLastPaidAmt());
        dto.setFinalStabAmt(c.getFinalStabAmt());
        dto.setFinalRb1Amt(c.getFinalRb1Amt());
        dto.setFinalRb2Amt(c.getFinalRb2Amt());
        dto.setFinalRb3Amt(c.getFinalRb3Amt());
        dto.setFinalRb4Amt(c.getFinalRb4Amt());
        dto.setFinalRb5Amt(c.getFinalRb5Amt());

        // E. Payment Information
        dto.setCurrentBillDate(c.getCurrentBillDate());
        dto.setLastPaymentDate(c.getLastPaymentDate());
        dto.setBillDate(c.getBillDate());
        dto.setDpdMonthend(c.getDpdMonthend());

        // F. Eligibility and Offers
        dto.setReacteligible(c.getReacteligible());
        dto.setReactkey(c.getReactkey());
        dto.setEmieligible(c.getEmieligible());
        dto.setEmibasis(c.getEmibasis());
        dto.setEmiofferexpirydate(c.getEmiofferexpirydate());
        dto.setReactexpirydate(c.getReactexpirydate());

        // G. Account and Block Information
        dto.setCdBucket1(c.getCdBucket1());
        dto.setBlockCodeMan(c.getBlockCodeMan());
        dto.setBlockCodeSys(c.getBlockCodeSys());
        dto.setBlockCodeCard(c.getBlockCodeCard());

        // H. Agency and Allocation Information
        dto.setAgencyDecember(c.getAgencyDecember());
        dto.setCdBucket2(c.getCdBucket2());
        dto.setRetain(c.getRetain());
        dto.setLastMonthAllocation(c.getLastMonthAllocation());
        dto.setLastMonthCallerName(c.getLastMonthCallerName());
        dto.setThisMonth(c.getThisMonth());
        dto.setTcName(c.getTcName());

        // I. App Information
        dto.setAppLoginLatest(c.getAppLoginLatest());

        dto.setExtraFields(parseExtraFields(c.getExtraFieldsJson()));
        return dto;
    }

    public ImportHistoryDto toImportHistoryDto(ImportHistory history) {
        ImportHistoryDto dto = new ImportHistoryDto();
        dto.setId(history.getId());
        dto.setOriginalFileName(history.getOriginalFileName());
        dto.setFileSizeBytes(history.getFileSizeBytes());
        dto.setUploadDate(history.getUploadDate());
        dto.setUploadedBy(history.getUploadedBy());
        dto.setTotalRecords(history.getTotalRecords());
        dto.setN1Count(history.getN1Count());
        dto.setN2Count(history.getN2Count());
        dto.setN3Count(history.getN3Count());
        dto.setSuccessfulRecords(history.getSuccessfulRecords());
        dto.setExcludedRecords(history.getExcludedRecords());
        dto.setFailedRecords(history.getFailedRecords());
        dto.setAutoAssignedRecords(history.getAutoAssignedRecords());
        dto.setFlaggedRecords(history.getFlaggedRecords());
        dto.setDuplicateSkippedRecords(history.getDuplicateSkippedRecords());
        dto.setTotalColumns(history.getTotalColumns());
        dto.setImportStatus(history.getImportStatus());
        dto.setOriginalHeaders(parseStringList(history.getOriginalHeadersJson()));
        dto.setErrors(parseErrorList(history.getErrorSummaryJson()));
        return dto;
    }

    public EmployeeDto toEmployeeDto(Employee emp) {
        EmployeeDto dto = new EmployeeDto();
        dto.setId(emp.getId());
        dto.setEmployeeCode(emp.getEmployeeCode());
        dto.setFullName(emp.getFullName());
        dto.setEmail(emp.getEmail());
        dto.setPhone(emp.getPhone());
        dto.setRole(emp.getRole().name());
        dto.setManagerId(emp.getManagerId());
        if (emp.getRegion() != null) {
            dto.setRegionId(emp.getRegion().getId());
            dto.setRegionName(emp.getRegion().getName());
        }
        dto.setDateJoined(emp.getDateJoined());
        dto.setActive(emp.isActive());
        return dto;
    }

    public ActivityLogDto toActivityLogDto(DailyActivityLog log) {
        ActivityLogDto dto = new ActivityLogDto();
        dto.setId(log.getId());
        dto.setCustomerDbId(log.getCustomer().getId());
        dto.setCustomerId(log.getCustomer().getCustomerId());
        dto.setRealid(log.getCustomer().getRealid());
        dto.setCustomerName(buildFullName(log.getCustomer().getFirstName(), log.getCustomer().getLastName()));
        dto.setCdBucket(log.getCustomer().getCdBucket1());
        if (log.getEmployee() != null) {
            dto.setEmployeeId(log.getEmployee().getId());
        }
        dto.setEmployeeName(log.getEmployeeName());
        dto.setContactDateTime(log.getContactDateTime());
        dto.setContactMethod(log.getContactMethod());
        dto.setContactOutcome(log.getContactOutcome());
        dto.setRecoveryStatus(log.getRecoveryStatus());
        dto.setRemarks(log.getRemarks());
        dto.setCustomerNotes(log.getCustomerNotes());
        if (log.getRegion() != null) {
            dto.setRegionId(log.getRegion().getId());
            dto.setRegionName(log.getRegion().getName());
        } else if (log.getCustomer().getRegion() != null) {
            dto.setRegionId(log.getCustomer().getRegion().getId());
            dto.setRegionName(log.getCustomer().getRegion().getName());
        }
        dto.setNextFollowUpDate(log.getNextFollowUpDate());
        dto.setAdditionalNotes(log.getAdditionalNotes());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }

    public PtpRecordDto toPtpDto(PtpRecord ptp) {
        PtpRecordDto dto = new PtpRecordDto();
        dto.setId(ptp.getId());
        dto.setCustomerDbId(ptp.getCustomer().getId());
        dto.setCustomerId(ptp.getCustomer().getCustomerId());
        dto.setRealid(ptp.getCustomer().getRealid());
        dto.setCustomerName(buildFullName(ptp.getCustomer().getFirstName(), ptp.getCustomer().getLastName()));
        dto.setPrimaryPhoneNo(ptp.getCustomer().getPrimaryPhoneNo());
        dto.setCdBucket(ptp.getCustomer().getCdBucket1());
        if (ptp.getEmployee() != null) {
            dto.setEmployeeId(ptp.getEmployee().getId());
        }
        dto.setEmployeeName(ptp.getEmployeeName());
        if (ptp.getRegion() != null) {
            dto.setRegionId(ptp.getRegion().getId());
            dto.setRegionName(ptp.getRegion().getName());
        } else if (ptp.getCustomer().getRegion() != null) {
            dto.setRegionId(ptp.getCustomer().getRegion().getId());
            dto.setRegionName(ptp.getCustomer().getRegion().getName());
        }
        if (ptp.getOriginalPtp() != null) {
            dto.setOriginalPtpId(ptp.getOriginalPtp().getId());
        }
        dto.setPromisedAmount(ptp.getPromisedAmount());
        dto.setPaidAmount(ptp.getPaidAmount());
        dto.setPromiseDate(ptp.getPromiseDate());
        dto.setPromiseRemarks(ptp.getPromiseRemarks());
        dto.setStatus(ptp.getStatus().name());
        dto.setPaymentType(ptp.getPaymentType());
        dto.setCallerName(ptp.getCallerName() != null ? ptp.getCallerName() : ptp.getEmployeeName());
        dto.setEnrAmount(ptp.getEnrAmount());
        dto.setNeedsVerification(
                ptp.getStatus() == PtpRecord.PtpStatus.ACTIVE
                        && ptp.getPromiseDate() != null
                        && ptp.getPromiseDate().isBefore(LocalDate.now())
        );
        dto.setCreatedDate(ptp.getCreatedDate());
        dto.setUpdatedAt(ptp.getUpdatedAt());
        return dto;
    }

    public BptpRecordDto toBptpDto(BptpRecord bptp) {
        BptpRecordDto dto = new BptpRecordDto();
        dto.setId(bptp.getId());
        dto.setCustomerDbId(bptp.getCustomer().getId());
        dto.setCustomerId(bptp.getCustomer().getCustomerId());
        dto.setRealid(bptp.getCustomer().getRealid());
        dto.setCustomerName(buildFullName(bptp.getCustomer().getFirstName(), bptp.getCustomer().getLastName()));
        dto.setCdBucket(bptp.getCustomer().getCdBucket1());
        dto.setPtpId(bptp.getPtpRecord().getId());
        dto.setPromisedAmount(bptp.getPromisedAmount());
        dto.setOriginalPromisedDate(bptp.getOriginalPromisedDate());
        dto.setBrokenDate(bptp.getBrokenDate());
        if (bptp.getEmployee() != null) {
            dto.setEmployeeId(bptp.getEmployee().getId());
        }
        dto.setEmployeeName(bptp.getEmployeeName());
        if (bptp.getRegion() != null) {
            dto.setRegionId(bptp.getRegion().getId());
            dto.setRegionName(bptp.getRegion().getName());
        } else if (bptp.getCustomer().getRegion() != null) {
            dto.setRegionId(bptp.getCustomer().getRegion().getId());
            dto.setRegionName(bptp.getCustomer().getRegion().getName());
        }
        dto.setReason(bptp.getReason());
        dto.setRemarks(bptp.getRemarks());
        dto.setPaymentType(bptp.getPaymentType());
        dto.setCallerName(bptp.getCallerName() != null ? bptp.getCallerName() : bptp.getEmployeeName());
        dto.setEnrAmount(bptp.getEnrAmount());
        dto.setNextFollowUpDate(bptp.getNextFollowUpDate());
        dto.setCreatedAt(bptp.getCreatedAt());
        return dto;
    }

    public PaymentRecordDto toPaymentDto(PaymentRecord pay) {
        PaymentRecordDto dto = new PaymentRecordDto();
        dto.setId(pay.getId());
        dto.setCustomerDbId(pay.getCustomer().getId());
        dto.setCustomerId(pay.getCustomer().getCustomerId());
        dto.setRealid(pay.getCustomer().getRealid());
        dto.setCustomerName(buildFullName(pay.getCustomer().getFirstName(), pay.getCustomer().getLastName()));
        dto.setCdBucket(pay.getCustomer().getCdBucket1());
        if (pay.getRegion() != null) {
            dto.setRegionName(pay.getRegion().getName());
        } else if (pay.getCustomer().getRegion() != null) {
            dto.setRegionName(pay.getCustomer().getRegion().getName());
        }
        if (pay.getPtpRecord() != null) {
            dto.setPtpId(pay.getPtpRecord().getId());
        }
        dto.setAmountPaid(pay.getAmountPaid());
        dto.setPaymentDate(pay.getPaymentDate());
        dto.setPaymentMode(pay.getPaymentMode());
        dto.setPaymentType(pay.getPaymentType());
        dto.setCallerName(pay.getCallerName() != null ? pay.getCallerName() : pay.getVerifiedByName());
        dto.setEnrAmount(pay.getEnrAmount());
        dto.setReferenceNumber(pay.getReferenceNumber());
        dto.setVerifiedByName(pay.getVerifiedByName());
        dto.setRemarks(pay.getRemarks());
        dto.setCreatedAt(pay.getCreatedAt());
        return dto;
    }

    public Map<String, String> parseExtraFields(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<RowErrorDto> parseErrorList(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<RowErrorDto>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public String buildFullName(String firstName, String lastName) {
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        if (!first.isEmpty() && !last.isEmpty()) {
            return first + " " + last;
        }
        if (!first.isEmpty()) {
            return first;
        }
        if (!last.isEmpty()) {
            return last;
        }
        return null;
    }
}
