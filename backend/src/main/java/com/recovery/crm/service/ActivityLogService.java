package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.ActivityLogDto;
import com.recovery.crm.dto.CreateActivityLogRequestDto;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ActivityLogService {

    private final DailyActivityLogRepository activityLogRepository;
    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;

    public ActivityLogService(DailyActivityLogRepository activityLogRepository,
                              CustomerRepository customerRepository,
                              CustomerRecoverySummaryRepository summaryRepository,
                              CustomerMapper customerMapper,
                              AccessControlService accessControlService) {
        this.activityLogRepository = activityLogRepository;
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
    }

    @Transactional
    public ActivityLogDto addActivity(Long customerDbId, CreateActivityLogRequestDto request) {
        accessControlService.assertCanAccessCustomer(customerDbId);
        Employee current = accessControlService.getCurrentEmployee();
        Customer customer = customerRepository.findById(customerDbId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerDbId));

        LocalDateTime contactTime = request.getContactDateTime() != null
                ? request.getContactDateTime()
                : LocalDateTime.now();

        String employeeName = StringUtils.hasText(request.getEmployeeName())
                ? request.getEmployeeName().trim()
                : current.getFullName();

        DailyActivityLog log = new DailyActivityLog();
        log.setCustomer(customer);
        log.setEmployee(current);
        log.setRegion(customer.getRegion());
        log.setEmployeeName(employeeName);
        log.setContactDateTime(contactTime);
        log.setContactMethod(request.getContactMethod().trim());
        log.setContactOutcome(request.getContactOutcome().trim());
        log.setRecoveryStatus(request.getRecoveryStatus().trim());
        log.setRemarks(request.getRemarks());
        log.setCustomerNotes(request.getCustomerNotes());
        log.setNextFollowUpDate(request.getNextFollowUpDate());
        log.setAdditionalNotes(request.getAdditionalNotes());
        log = activityLogRepository.save(log);

        // Update separate recovery summary without modifying original bank Customer fields
        CustomerRecoverySummary summary = summaryRepository.findById(customerDbId).orElseGet(() -> {
            CustomerRecoverySummary s = new CustomerRecoverySummary();
            s.setCustomer(customer);
            return s;
        });
        summary.setLastContactedAt(contactTime);
        summary.setLatestRecoveryStatus(request.getRecoveryStatus().trim());
        if (request.getNextFollowUpDate() != null) {
            summary.setNextFollowUpDate(request.getNextFollowUpDate());
        }
        summaryRepository.save(summary);

        return customerMapper.toActivityLogDto(log);
    }

    @Transactional(readOnly = true)
    public List<ActivityLogDto> getActivitiesForCustomer(Long customerDbId) {
        accessControlService.assertCanAccessCustomer(customerDbId);
        return activityLogRepository.findByCustomerIdOrderByContactDateTimeDesc(customerDbId).stream()
                .map(customerMapper::toActivityLogDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityLogDto> getAllRecentActivities(Long employeeId) {
        return activityLogRepository.findAllWithCustomerOrderByContactDateTimeDesc().stream()
                .filter(log -> {
                    if (employeeId != null) {
                        if (log.getEmployee() == null || !log.getEmployee().getId().equals(employeeId)) {
                            return false;
                        }
                    }
                    return accessControlService.canAccessCustomer(log.getCustomer());
                })
                .limit(200)
                .map(customerMapper::toActivityLogDto)
                .toList();
    }
}
