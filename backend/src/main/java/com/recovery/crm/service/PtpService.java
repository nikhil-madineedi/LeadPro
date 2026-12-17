package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.CreatePtpRequestDto;
import com.recovery.crm.dto.PaymentRecordDto;
import com.recovery.crm.dto.PtpRecordDto;
import com.recovery.crm.dto.UpdatePtpStatusRequestDto;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.entity.PtpRecord;
import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class PtpService {

    private final PtpRecordRepository ptpRecordRepository;
    private final BptpRecordRepository bptpRecordRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    public PtpService(PtpRecordRepository ptpRecordRepository,
                      BptpRecordRepository bptpRecordRepository,
                      PaymentRecordRepository paymentRecordRepository,
                      CustomerRepository customerRepository,
                      CustomerRecoverySummaryRepository summaryRepository,
                      CustomerMapper customerMapper,
                      AccessControlService accessControlService,
                      AuditService auditService) {
        this.ptpRecordRepository = ptpRecordRepository;
        this.bptpRecordRepository = bptpRecordRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional
    public PtpRecordDto createPtp(CreatePtpRequestDto request) {
        accessControlService.assertCanAccessCustomer(request.getCustomerDbId());
        Employee current = accessControlService.getCurrentEmployee();
        Customer customer = customerRepository.findById(request.getCustomerDbId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + request.getCustomerDbId()));

        PtpRecord ptp = new PtpRecord();
        ptp.setCustomer(customer);
        ptp.setRegion(customer.getRegion());
        ptp.setEmployee(current);
        ptp.setEmployeeName(current.getFullName());
        ptp.setPromisedAmount(request.getPromisedAmount());
        ptp.setPaidAmount(BigDecimal.ZERO);
        ptp.setPromiseDate(request.getPromiseDate());
        ptp.setPromiseRemarks(request.getPromiseRemarks());
        ptp.setStatus(PtpRecord.PtpStatus.ACTIVE);
        ptp = ptpRecordRepository.save(ptp);

        updateRecoverySummary(customer, "Promised to Pay", request.getPromiseDate());
        auditService.record(current, "CREATE_PTP", "PtpRecord", ptp.getId(),
                "Created PTP of " + request.getPromisedAmount() + " for customer " + customer.getCustomerId());

        return customerMapper.toPtpDto(ptp);
    }

    @Transactional(readOnly = true)
    public List<PtpRecordDto> getPtps(String statusFilter, Long customerDbId) {
        if (customerDbId != null) {
            accessControlService.assertCanAccessCustomer(customerDbId);
            return ptpRecordRepository.findByCustomerIdOrderByCreatedDateDesc(customerDbId).stream()
                    .map(customerMapper::toPtpDto)
                    .toList();
        }

        return ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc().stream()
                .filter(p -> {
                    if (StringUtils.hasText(statusFilter)
                            && !p.getStatus().name().equalsIgnoreCase(statusFilter.trim())) {
                        return false;
                    }
                    return accessControlService.canAccessCustomer(p.getCustomer());
                })
                .map(customerMapper::toPtpDto)
                .toList();
    }

    @Transactional
    public PtpRecordDto updatePtpStatus(Long ptpId, UpdatePtpStatusRequestDto request) {
        PtpRecord ptp = ptpRecordRepository.findById(ptpId)
                .orElseThrow(() -> new ResourceNotFoundException("PTP record not found with ID: " + ptpId));

        accessControlService.assertCanAccessCustomer(ptp.getCustomer().getId());
        Employee current = accessControlService.getCurrentEmployee();

        PtpRecord.PtpStatus newStatus;
        try {
            newStatus = PtpRecord.PtpStatus.valueOf(request.getStatus().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid PTP status: " + request.getStatus());
        }

        ptp.setStatus(newStatus);
        if (StringUtils.hasText(request.getRemarks())) {
            String existing = ptp.getPromiseRemarks() != null ? ptp.getPromiseRemarks() + " | " : "";
            ptp.setPromiseRemarks(existing + request.getRemarks().trim());
        }

        // Record verified payment if Fulfilled or Partial Payment
        if ((newStatus == PtpRecord.PtpStatus.FULFILLED || newStatus == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                && request.getPaidAmount() != null && request.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal currentPaid = ptp.getPaidAmount() != null ? ptp.getPaidAmount() : BigDecimal.ZERO;
            ptp.setPaidAmount(currentPaid.add(request.getPaidAmount()));

            PaymentRecord pay = new PaymentRecord();
            pay.setCustomer(ptp.getCustomer());
            pay.setRegion(ptp.getCustomer().getRegion());
            pay.setPtpRecord(ptp);
            pay.setAmountPaid(request.getPaidAmount());
            pay.setPaymentDate(request.getPaymentDate() != null ? request.getPaymentDate() : LocalDate.now());
            pay.setPaymentMode(StringUtils.hasText(request.getPaymentMode()) ? request.getPaymentMode().trim() : "Verified");
            pay.setReferenceNumber(request.getReferenceNumber());
            pay.setVerifiedById(current.getId());
            pay.setVerifiedByName(current.getFullName());
            pay.setRemarks(request.getRemarks());
            paymentRecordRepository.save(pay);
        }

        ptp = ptpRecordRepository.save(ptp);

        // If marked BROKEN and no BPTP exists yet for this PTP, create linked BPTP record
        if (newStatus == PtpRecord.PtpStatus.BROKEN && bptpRecordRepository.findFirstByPtpRecordId(ptp.getId()).isEmpty()) {
            BptpRecord bptp = new BptpRecord();
            bptp.setCustomer(ptp.getCustomer());
            bptp.setPtpRecord(ptp);
            bptp.setPromisedAmount(ptp.getPromisedAmount());
            bptp.setOriginalPromisedDate(ptp.getPromiseDate());
            bptp.setBrokenDate(LocalDate.now());
            bptp.setEmployee(current);
            bptp.setEmployeeName(current.getFullName());
            bptp.setReason(StringUtils.hasText(request.getReason()) ? request.getReason().trim() : "Payment not received after verification");
            bptp.setRemarks(request.getRemarks());
            bptp.setNextFollowUpDate(request.getNextFollowUpDate());
            bptpRecordRepository.save(bptp);
            updateRecoverySummary(ptp.getCustomer(), "Broken PTP", request.getNextFollowUpDate());
        } else if (newStatus == PtpRecord.PtpStatus.FULFILLED) {
            updateRecoverySummary(ptp.getCustomer(), "PTP Fulfilled", null);
        } else if (newStatus == PtpRecord.PtpStatus.PARTIAL_PAYMENT) {
            updateRecoverySummary(ptp.getCustomer(), "Partial Payment", request.getNextFollowUpDate());
        } else if (newStatus == PtpRecord.PtpStatus.REVISED) {
            // Preserve old promise as REVISED and create a new ACTIVE promise if provided
            if (request.getRevisedPromisedAmount() != null && request.getRevisedPromiseDate() != null) {
                PtpRecord revised = new PtpRecord();
                revised.setCustomer(ptp.getCustomer());
                revised.setRegion(ptp.getCustomer().getRegion());
                revised.setOriginalPtp(ptp);
                revised.setEmployee(current);
                revised.setEmployeeName(current.getFullName());
                revised.setPromisedAmount(request.getRevisedPromisedAmount());
                revised.setPaidAmount(BigDecimal.ZERO);
                revised.setPromiseDate(request.getRevisedPromiseDate());
                revised.setPromiseRemarks(request.getRemarks());
                revised.setStatus(PtpRecord.PtpStatus.ACTIVE);
                ptpRecordRepository.save(revised);
                updateRecoverySummary(ptp.getCustomer(), "Revised PTP", request.getRevisedPromiseDate());
            } else {
                updateRecoverySummary(ptp.getCustomer(), "Revised PTP", request.getNextFollowUpDate());
            }
        }

        auditService.record(current, "UPDATE_PTP_STATUS", "PtpRecord", ptp.getId(),
                "Updated PTP #" + ptp.getId() + " to status " + newStatus);

        return customerMapper.toPtpDto(ptp);
    }

    @Transactional(readOnly = true)
    public List<PaymentRecordDto> getPaymentsForCustomer(Long customerDbId) {
        accessControlService.assertCanAccessCustomer(customerDbId);
        return paymentRecordRepository.findByCustomerIdOrderByPaymentDateDesc(customerDbId).stream()
                .map(customerMapper::toPaymentDto)
                .toList();
    }

    private void updateRecoverySummary(Customer customer, String status, LocalDate nextFollowUp) {
        CustomerRecoverySummary summary = summaryRepository.findById(customer.getId()).orElseGet(() -> {
            CustomerRecoverySummary s = new CustomerRecoverySummary();
            s.setCustomer(customer);
            return s;
        });
        summary.setLatestRecoveryStatus(status);
        if (nextFollowUp != null) {
            summary.setNextFollowUpDate(nextFollowUp);
        }
        summaryRepository.save(summary);
    }
}
