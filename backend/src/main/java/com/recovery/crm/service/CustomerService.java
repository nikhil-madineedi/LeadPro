package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.CustomerDetailDto;
import com.recovery.crm.dto.CustomerPageResponse;
import com.recovery.crm.dto.CustomerSummaryDto;
import com.recovery.crm.dto.FilterOptionsDto;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerAssignment;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.ImportHistory;
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSpecifications;
import com.recovery.crm.repository.ImportHistoryRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    private static final Map<String, String> SORTABLE_FIELDS = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("customerId", "customerId"),
            Map.entry("firstName", "firstName"),
            Map.entry("bank", "bank"),
            Map.entry("state", "state"),
            Map.entry("city", "city"),
            Map.entry("pincode", "pincode"),
            Map.entry("primaryPhoneNo", "primaryPhoneNo"),
            Map.entry("monthTad", "monthTad"),
            Map.entry("monthMad", "monthMad"),
            Map.entry("osPrincipalMonthend", "osPrincipalMonthend"),
            Map.entry("dpdMonthend", "dpdMonthend"),
            Map.entry("cdBucket1", "cdBucket1"),
            Map.entry("occupation", "occupation"),
            Map.entry("agencyDecember", "agencyDecember"),
            Map.entry("thisMonth", "thisMonth")
    );

    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerAssignmentRepository assignmentRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;

    public CustomerService(CustomerRepository customerRepository,
                           CustomerRecoverySummaryRepository summaryRepository,
                           CustomerAssignmentRepository assignmentRepository,
                           ImportHistoryRepository importHistoryRepository,
                           CustomerMapper customerMapper,
                           AccessControlService accessControlService) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.assignmentRepository = assignmentRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
    }

    @Transactional(readOnly = true)
    public CustomerPageResponse getCustomers(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long regionId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            String assignmentFlag,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        return getCustomers(search, state, city, cdBucket, occupation, agency, bank, importId,
                regionId, employeeId, recoveryStatus, followUpDate, assignmentFlag, null, null, page, size, sortBy, sortDir);
    }

    @Transactional(readOnly = true)
    public CustomerPageResponse getCustomers(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long regionId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            String assignmentFlag,
            String paymentStatus,
            String callerName,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage, safeSize, buildSafeSort(sortBy, sortDir));

        Employee current = accessControlService.getCurrentEmployee();
        List<Long> scopedIds = current.getRole() == Employee.Role.EMPLOYEE
                ? accessControlService.getScopedEmployeeIds()
                : null;
        List<Long> authorizedRegions = current.getRole() == Employee.Role.REGIONAL_HEAD
                ? accessControlService.getAuthorizedRegionIds()
                : null;

        Specification<Customer> spec = CustomerSpecifications.withFiltersAndRegions(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                regionId, employeeId, recoveryStatus, followUpDate, scopedIds, authorizedRegions,
                null, assignmentFlag, paymentStatus, callerName
        );
        Page<Customer> result = customerRepository.findAll(spec, pageable);

        List<Long> customerIds = result.getContent().stream().map(Customer::getId).toList();
        Map<Long, CustomerRecoverySummary> summaryMap = customerIds.isEmpty()
                ? Map.of()
                : summaryRepository.findByCustomerIdIn(customerIds).stream()
                        .collect(Collectors.toMap(CustomerRecoverySummary::getCustomerId, s -> s));

        List<CustomerSummaryDto> content = result.getContent().stream()
                .map(c -> customerMapper.toSummaryDto(c, summaryMap.get(c.getId())))
                .toList();

        CustomerPageResponse response = new CustomerPageResponse();
        response.setContent(content);
        response.setPage(result.getNumber());
        response.setSize(result.getSize());
        response.setTotalElements(result.getTotalElements());
        response.setTotalPages(result.getTotalPages());
        response.setFirst(result.isFirst());
        response.setLast(result.isLast());
        return response;
    }

    @Transactional(readOnly = true)
    public CustomerDetailDto getCustomerById(Long id) {
        accessControlService.assertCanAccessCustomer(id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer record not found with ID: " + id));
        String fileName = importHistoryRepository.findById(customer.getImportId())
                .map(ImportHistory::getOriginalFileName)
                .orElse("Unknown");
        CustomerRecoverySummary summary = summaryRepository.findById(id).orElse(null);
        return customerMapper.toDetailDto(customer, fileName, summary);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAssignmentHistory(Long customerId) {
        accessControlService.assertCanAccessCustomer(customerId);
        List<CustomerAssignment> history = assignmentRepository.findByCustomerIdOrderByAssignedAtDesc(customerId);
        return history.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("customerId", a.getCustomer().getId());
            m.put("regionId", a.getRegion() != null ? a.getRegion().getId() : null);
            m.put("regionName", a.getRegion() != null ? a.getRegion().getName() : null);
            m.put("employeeId", a.getEmployee().getId());
            m.put("employeeName", a.getEmployee().getFullName());
            m.put("previousEmployeeId", a.getPreviousEmployee() != null ? a.getPreviousEmployee().getId() : null);
            m.put("previousEmployeeName", a.getPreviousEmployee() != null ? a.getPreviousEmployee().getFullName() : null);
            m.put("assignedByName", a.getAssignedByName());
            m.put("assignedAt", a.getAssignedAt());
            m.put("reassignmentDate", a.getReassignmentDate());
            m.put("assignmentStatus", a.getAssignmentStatus());
            m.put("remarks", a.getRemarks());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public FilterOptionsDto getFilterOptions() {
        FilterOptionsDto options = new FilterOptionsDto();
        options.setStates(customerRepository.findDistinctStates());
        options.setCities(customerRepository.findDistinctCities());
        options.setCdBuckets(List.of("N1", "N2", "N3"));
        options.setOccupations(customerRepository.findDistinctOccupations());
        options.setAgencies(customerRepository.findDistinctAgencies());
        options.setBanks(customerRepository.findDistinctBanks());
        options.setRecoveryStatuses(summaryRepository.findDistinctRecoveryStatuses());
        return options;
    }

    public static Sort buildSafeSort(String sortBy, String sortDir) {
        String field = SORTABLE_FIELDS.getOrDefault(sortBy != null ? sortBy : "id", "id");
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(direction, field).and(Sort.by(Sort.Direction.ASC, "id"));
    }
}
