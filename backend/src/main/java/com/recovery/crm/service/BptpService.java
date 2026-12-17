package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.BptpRecordDto;
import com.recovery.crm.dto.CreateBptpRequestDto;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.PtpRecord;
import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
public class BptpService {

    private final BptpRecordRepository bptpRecordRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    public BptpService(BptpRecordRepository bptpRecordRepository,
                       PtpRecordRepository ptpRecordRepository,
                       CustomerRecoverySummaryRepository summaryRepository,
                       CustomerMapper customerMapper,
                       AccessControlService accessControlService,
                       AuditService auditService) {
        this.bptpRecordRepository = bptpRecordRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.summaryRepository = summaryRepository;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional
    public BptpRecordDto createBptp(CreateBptpRequestDto request) {
        PtpRecord ptp = ptpRecordRepository.findById(request.getPtpId())
                .orElseThrow(() -> new ResourceNotFoundException("Original PTP record not found with ID: " + request.getPtpId()));

        accessControlService.assertCanAccessCustomer(ptp.getCustomer().getId());

        if (ptp.getStatus() == PtpRecord.PtpStatus.FULFILLED) {
            throw new IllegalArgumentException("Cannot mark a fulfilled PTP as broken.");
        }
        if (bptpRecordRepository.findFirstByPtpRecordId(ptp.getId()).isPresent()) {
            throw new IllegalArgumentException("A BPTP record already exists for PTP #" + ptp.getId());
        }

        Employee current = accessControlService.getCurrentEmployee();

        ptp.setStatus(PtpRecord.PtpStatus.BROKEN);
        ptpRecordRepository.save(ptp);

        BptpRecord bptp = new BptpRecord();
        bptp.setCustomer(ptp.getCustomer());
        bptp.setPtpRecord(ptp);
        bptp.setRegion(ptp.getCustomer().getRegion());
        bptp.setPromisedAmount(ptp.getPromisedAmount());
        bptp.setOriginalPromisedDate(ptp.getPromiseDate());
        bptp.setBrokenDate(request.getBrokenDate() != null ? request.getBrokenDate() : LocalDate.now());
        bptp.setEmployee(current);
        bptp.setEmployeeName(current.getFullName());
        bptp.setReason(request.getReason().trim());
        bptp.setRemarks(request.getRemarks());
        bptp.setNextFollowUpDate(request.getNextFollowUpDate());
        bptp = bptpRecordRepository.save(bptp);

        CustomerRecoverySummary summary = summaryRepository.findById(ptp.getCustomer().getId()).orElseGet(() -> {
            CustomerRecoverySummary s = new CustomerRecoverySummary();
            s.setCustomer(ptp.getCustomer());
            return s;
        });
        summary.setLatestRecoveryStatus("Broken PTP");
        if (request.getNextFollowUpDate() != null) {
            summary.setNextFollowUpDate(request.getNextFollowUpDate());
        }
        summaryRepository.save(summary);

        auditService.record(current, "CREATE_BPTP", "BptpRecord", bptp.getId(),
                "Marked PTP #" + ptp.getId() + " broken. Reason: " + bptp.getReason());

        return customerMapper.toBptpDto(bptp);
    }

    @Transactional(readOnly = true)
    public List<BptpRecordDto> getBptps(String filter, Long employeeId, String cdBucket, Long customerDbId) {
        if (customerDbId != null) {
            accessControlService.assertCanAccessCustomer(customerDbId);
            return bptpRecordRepository.findByCustomerIdOrderByBrokenDateDesc(customerDbId).stream()
                    .map(customerMapper::toBptpDto)
                    .toList();
        }

        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
        return bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc().stream()
                .filter(b -> {
                    if (!accessControlService.canAccessCustomer(b.getCustomer())) {
                        return false;
                    }
                    if ("RECENT".equalsIgnoreCase(filter) && b.getBrokenDate().isBefore(sevenDaysAgo)) {
                        return false;
                    }
                    if (employeeId != null && (b.getEmployee() == null || !b.getEmployee().getId().equals(employeeId))) {
                        return false;
                    }
                    if (StringUtils.hasText(cdBucket)
                            && !cdBucket.trim().equalsIgnoreCase(b.getCustomer().getCdBucket1())) {
                        return false;
                    }
                    return true;
                })
                .map(customerMapper::toBptpDto)
                .toList();
    }
}
