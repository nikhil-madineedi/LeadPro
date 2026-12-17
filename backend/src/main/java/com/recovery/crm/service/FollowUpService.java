package com.recovery.crm.service;

import com.recovery.crm.dto.FollowUpItemDto;
import com.recovery.crm.dto.FollowUpsResponseDto;
import com.recovery.crm.dto.PtpRecordDto;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class FollowUpService {

    private final CustomerRecoverySummaryRepository summaryRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final DailyActivityLogRepository activityLogRepository;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;

    public FollowUpService(CustomerRecoverySummaryRepository summaryRepository,
                           PtpRecordRepository ptpRecordRepository,
                           DailyActivityLogRepository activityLogRepository,
                           CustomerMapper customerMapper,
                           AccessControlService accessControlService) {
        this.summaryRepository = summaryRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.activityLogRepository = activityLogRepository;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
    }

    @Transactional(readOnly = true)
    public FollowUpsResponseDto getFollowUps() {
        List<Long> scopedIds = accessControlService.getScopedEmployeeIds();
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);

        List<FollowUpItemDto> overdue = new ArrayList<>();
        List<FollowUpItemDto> todayList = new ArrayList<>();
        List<FollowUpItemDto> tomorrowList = new ArrayList<>();
        List<FollowUpItemDto> upcoming = new ArrayList<>();
        List<FollowUpItemDto> completed = new ArrayList<>();

        for (CustomerRecoverySummary s : summaryRepository.findAll()) {
            if (!accessControlService.canAccessCustomer(s.getCustomer())) {
                continue;
            }

            if ("Payment Made".equalsIgnoreCase(s.getLatestRecoveryStatus())
                    || "PTP Fulfilled".equalsIgnoreCase(s.getLatestRecoveryStatus())) {
                FollowUpItemDto compItem = toFollowUpDto(s);
                compItem.setBucketCategory("COMPLETED");
                completed.add(compItem);
            }

            LocalDate date = s.getNextFollowUpDate();
            if (date == null) continue;

            FollowUpItemDto item = toFollowUpDto(s);
            if (date.isBefore(today)) {
                item.setBucketCategory("OVERDUE");
                overdue.add(item);
            } else if (date.isEqual(today)) {
                item.setBucketCategory("TODAY");
                todayList.add(item);
            } else if (date.isEqual(tomorrow)) {
                item.setBucketCategory("TOMORROW");
                tomorrowList.add(item);
            } else {
                item.setBucketCategory("UPCOMING");
                upcoming.add(item);
            }
        }

        // Flag overdue ACTIVE PTPs for employee verification (never auto-mark broken!)
        List<PtpRecordDto> overduePtps = ptpRecordRepository.findOverdueActivePtpsForVerification(today).stream()
                .filter(p -> accessControlService.canAccessCustomer(p.getCustomer()))
                .map(customerMapper::toPtpDto)
                .toList();

        FollowUpsResponseDto response = new FollowUpsResponseDto();
        response.setOverdue(overdue);
        response.setToday(todayList);
        response.setTomorrow(tomorrowList);
        response.setUpcoming(upcoming);
        response.setCompleted(completed);
        response.setOverduePtpsForVerification(overduePtps);
        return response;
    }

    public FollowUpItemDto toFollowUpDto(CustomerRecoverySummary s) {
        Customer c = s.getCustomer();
        FollowUpItemDto dto = new FollowUpItemDto();
        dto.setCustomerDbId(c.getId());
        dto.setCustomerId(c.getCustomerId());
        dto.setRealid(c.getRealid());
        dto.setCustomerName(customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
        dto.setBank(c.getBank());
        dto.setPrimaryPhoneNo(c.getPrimaryPhoneNo());
        dto.setCdBucket(c.getCdBucket1());
        dto.setOsPrincipalMonthend(c.getOsPrincipalMonthend());
        if (c.getRegion() != null) {
            dto.setRegionId(c.getRegion().getId());
            dto.setRegionName(c.getRegion().getName());
        }
        if (s.getAssignedRegionalHead() != null) {
            dto.setAssignedEmployeeId(s.getAssignedRegionalHead().getId());
            dto.setAssignedEmployeeName(s.getAssignedRegionalHeadName());
        } else {
            if (s.getAssignedEmployee() != null) {
                dto.setAssignedEmployeeId(s.getAssignedEmployee().getId());
            }
            dto.setAssignedEmployeeName(s.getAssignedEmployeeName());
        }
        dto.setNextFollowUpDate(s.getNextFollowUpDate());
        dto.setLastContactedAt(s.getLastContactedAt());
        dto.setLatestRecoveryStatus(s.getLatestRecoveryStatus());
        List<DailyActivityLog> logs = activityLogRepository.findByCustomerIdOrderByContactDateTimeDesc(c.getId());
        if (!logs.isEmpty()) {
            dto.setPreviousRemarks(logs.get(0).getRemarks());
        }
        return dto;
    }
}
