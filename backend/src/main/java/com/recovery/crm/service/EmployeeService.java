package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.AssignCustomersRequestDto;
import com.recovery.crm.dto.CreateEmployeeRequestDto;
import com.recovery.crm.dto.EmployeeDto;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerAssignment;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.RoleEntity;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.EmployeeRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.RoleRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAssignmentRepository assignmentRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final CustomerMapper customerMapper;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    public EmployeeService(EmployeeRepository employeeRepository,
                           RoleRepository roleRepository,
                           RegionRepository regionRepository,
                           UserRegionAssignmentRepository userRegionAssignmentRepository,
                           CustomerRepository customerRepository,
                           CustomerAssignmentRepository assignmentRepository,
                           CustomerRecoverySummaryRepository summaryRepository,
                           PtpRecordRepository ptpRecordRepository,
                           PasswordEncoder passwordEncoder,
                           CustomerMapper customerMapper,
                           AccessControlService accessControlService,
                           AuditService auditService) {
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.customerRepository = customerRepository;
        this.assignmentRepository = assignmentRepository;
        this.summaryRepository = summaryRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.customerMapper = customerMapper;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getAllDevUsers() {
        return employeeRepository.findAllByOrderByFullNameAsc().stream()
                .map(this::enrichDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getAllEmployees() {
        Employee current = accessControlService.getCurrentEmployee();
        List<Long> authorizedRegions = accessControlService.getAuthorizedRegionIds();
        List<Employee> list;

        if (current.getRole() == Employee.Role.HEAD) {
            list = employeeRepository.findAllByOrderByFullNameAsc();
        } else if (current.getRole() == Employee.Role.REGIONAL_HEAD) {
            list = employeeRepository.findAllByOrderByFullNameAsc().stream()
                    .filter(e -> e.getId().equals(current.getId())
                            || (e.getRole() == Employee.Role.EMPLOYEE
                                && e.getRegion() != null
                                && authorizedRegions != null
                                && authorizedRegions.contains(e.getRegion().getId())))
                    .toList();
        } else {
            list = List.of(current);
        }
        return list.stream().map(this::enrichDto).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeDto getEmployeeById(Long id) {
        Employee current = accessControlService.getCurrentEmployee();
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));
        if (current.getRole() == Employee.Role.EMPLOYEE && !current.getId().equals(id)) {
            throw new AccessDeniedException("Employees can only view their own profile.");
        }
        if (current.getRole() == Employee.Role.REGIONAL_HEAD && !accessControlService.canAccessEmployeeRecords(id)) {
            throw new AccessDeniedException("Cannot view employee outside your assigned regions.");
        }
        return enrichDto(emp);
    }

    @Transactional
    public EmployeeDto createEmployee(CreateEmployeeRequestDto req) {
        accessControlService.assertHeadOrRegionalHead();
        Employee actor = accessControlService.getCurrentEmployee();

        if (employeeRepository.findByEmailIgnoreCase(req.getEmail().trim()).isPresent()) {
            throw new IllegalArgumentException("An employee with this email already exists.");
        }

        String code = StringUtils.hasText(req.getEmployeeCode())
                ? req.getEmployeeCode().trim()
                : "EMP-" + String.format("%03d", employeeRepository.count() + 1);
        if (employeeRepository.findByEmployeeCodeIgnoreCase(code).isPresent()) {
            throw new IllegalArgumentException("An employee with this employee code already exists.");
        }

        Employee.Role role;
        try {
            role = Employee.Role.valueOf(req.getRole().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid role. Must be HEAD, REGIONAL_HEAD, or EMPLOYEE.");
        }

        if (actor.getRole() == Employee.Role.REGIONAL_HEAD && role != Employee.Role.EMPLOYEE) {
            throw new AccessDeniedException("Regional Heads can only create EMPLOYEE accounts.");
        }

        Region region = null;
        if (req.getRegionId() != null) {
            region = regionRepository.findById(req.getRegionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Region not found with ID: " + req.getRegionId()));
            List<Long> allowedRegions = accessControlService.getAuthorizedRegionIds();
            if (allowedRegions != null && !allowedRegions.contains(region.getId())) {
                throw new AccessDeniedException("Cannot assign an employee to a region outside your authorization.");
            }
        }

        RoleEntity roleEntity = roleRepository.findByNameIgnoreCase(role.name()).orElse(null);

        Employee emp = new Employee();
        emp.setEmployeeCode(code);
        emp.setFullName(req.getFullName().trim());
        emp.setEmail(req.getEmail().trim().toLowerCase(Locale.ROOT));
        emp.setPhone(req.getPhone() != null ? req.getPhone().trim() : null);
        String rawPwd = StringUtils.hasText(req.getPassword()) ? req.getPassword() : "DevPass@123";
        emp.setPasswordHash(passwordEncoder.encode(rawPwd));
        emp.setRole(role);
        emp.setRoleEntity(roleEntity);
        emp.setRegion(region);
        emp.setManagerId(req.getManagerId() != null ? req.getManagerId() : actor.getId());
        emp.setActive(req.getActive() == null || req.getActive());
        emp = employeeRepository.save(emp);

        if (role == Employee.Role.REGIONAL_HEAD && region != null) {
            UserRegionAssignment ura = new UserRegionAssignment();
            ura.setUser(emp);
            ura.setRegion(region);
            ura.setAssignedById(actor.getId());
            ura.setActive(true);
            userRegionAssignmentRepository.save(ura);
        }

        auditService.record(actor, "CREATE_EMPLOYEE", "Employee", emp.getId(),
                "Created employee " + emp.getFullName() + " (" + emp.getRole() + ")");

        return enrichDto(emp);
    }

    @Transactional
    public EmployeeDto updateEmployee(Long id, CreateEmployeeRequestDto req) {
        accessControlService.assertHeadOrRegionalHead();
        Employee actor = accessControlService.getCurrentEmployee();
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));

        if (actor.getRole() == Employee.Role.REGIONAL_HEAD && !accessControlService.canAccessEmployeeRecords(id)) {
            throw new AccessDeniedException("Cannot edit an employee outside your authorized regions.");
        }
        if (actor.getId().equals(emp.getId()) && StringUtils.hasText(req.getRole())
                && !req.getRole().trim().equalsIgnoreCase(emp.getRole().name())) {
            throw new AccessDeniedException("Users cannot change their own role.");
        }

        if (StringUtils.hasText(req.getFullName())) {
            emp.setFullName(req.getFullName().trim());
        }
        if (StringUtils.hasText(req.getEmail())) {
            emp.setEmail(req.getEmail().trim().toLowerCase(Locale.ROOT));
        }
        if (req.getPhone() != null) {
            emp.setPhone(req.getPhone().trim());
        }
        if (req.getRegionId() != null) {
            Region region = regionRepository.findById(req.getRegionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Region not found."));
            List<Long> allowed = accessControlService.getAuthorizedRegionIds();
            if (allowed != null && !allowed.contains(region.getId())) {
                throw new AccessDeniedException("Cannot move employee outside your authorized regions.");
            }
            emp.setRegion(region);
        }
        if (StringUtils.hasText(req.getRole()) && actor.getRole() == Employee.Role.HEAD) {
            Employee.Role role = Employee.Role.valueOf(req.getRole().trim().toUpperCase(Locale.ROOT));
            emp.setRole(role);
            emp.setRoleEntity(roleRepository.findByNameIgnoreCase(role.name()).orElse(null));
        }
        if (req.getActive() != null) {
            emp.setActive(req.getActive());
        }

        emp = employeeRepository.save(emp);
        auditService.record(actor, "UPDATE_EMPLOYEE", "Employee", emp.getId(), "Updated employee " + emp.getFullName());
        return enrichDto(emp);
    }

    @Transactional
    public EmployeeDto toggleEmployeeActive(Long id, boolean active) {
        accessControlService.assertHeadOrRegionalHead();
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));
        emp.setActive(active);
        emp = employeeRepository.save(emp);

        Employee actor = accessControlService.getCurrentEmployee();
        auditService.record(actor, active ? "ACTIVATE_EMPLOYEE" : "DEACTIVATE_EMPLOYEE",
                "Employee", emp.getId(), "Set active=" + active + " for " + emp.getFullName());

        return enrichDto(emp);
    }

    @Transactional
    public int assignCustomersToEmployee(AssignCustomersRequestDto request) {
        accessControlService.assertHeadOrRegionalHead();
        Employee actor = accessControlService.getCurrentEmployee();
        Employee targetEmployee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Target employee not found."));

        if (!targetEmployee.isActive()) {
            throw new IllegalArgumentException("Cannot assign customers to an inactive employee.");
        }
        if (actor.getRole() == Employee.Role.REGIONAL_HEAD) {
            List<Long> allowedRegions = accessControlService.getAuthorizedRegionIds();
            if (targetEmployee.getRegion() == null || allowedRegions == null
                    || !allowedRegions.contains(targetEmployee.getRegion().getId())) {
                throw new AccessDeniedException("Regional Heads can only assign customers to employees in their own regions.");
            }
        }

        int count = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Long customerDbId : request.getCustomerIds()) {
            accessControlService.assertCanAccessCustomer(customerDbId);
            Customer customer = customerRepository.findById(customerDbId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerDbId));

            Employee previousEmployee = null;
            CustomerAssignment activePrev = assignmentRepository.findFirstByCustomerIdAndActiveTrue(customerDbId).orElse(null);
            if (activePrev != null) {
                previousEmployee = activePrev.getEmployee();
                activePrev.setActive(false);
                activePrev.setAssignmentStatus("REASSIGNED");
                activePrev.setReassignmentDate(now);
                assignmentRepository.save(activePrev);
            }

            if (targetEmployee.getRegion() != null && customer.getRegion() == null) {
                customer.setRegion(targetEmployee.getRegion());
                customerRepository.save(customer);
            }

            CustomerAssignment assignment = new CustomerAssignment();
            assignment.setCustomer(customer);
            assignment.setRegion(customer.getRegion() != null ? customer.getRegion() : targetEmployee.getRegion());
            assignment.setEmployee(targetEmployee);
            assignment.setPreviousEmployee(previousEmployee);
            assignment.setAssignedById(actor.getId());
            assignment.setAssignedByName(actor.getFullName());
            assignment.setAssignedAt(now);
            if (previousEmployee != null) {
                assignment.setReassignmentDate(now);
            }
            assignment.setAssignmentStatus("ACTIVE");
            assignment.setActive(true);
            if (StringUtils.hasText(request.getRemarks())) {
                assignment.setRemarks(request.getRemarks().trim());
            } else {
                assignment.setRemarks("Assigned to " + targetEmployee.getFullName());
            }
            assignmentRepository.save(assignment);

            CustomerRecoverySummary summary = summaryRepository.findById(customerDbId).orElseGet(() -> {
                CustomerRecoverySummary s = new CustomerRecoverySummary();
                s.setCustomer(customer);
                s.setLatestRecoveryStatus("Pending Contact");
                return s;
            });
            if (targetEmployee.getRole() == Employee.Role.REGIONAL_HEAD) {
                summary.setAssignedRegionalHead(targetEmployee);
                summary.setAssignedRegionalHeadName(targetEmployee.getFullName());
                summary.setAssignmentFlag("MANUAL_ASSIGNED_RH");
            } else {
                summary.setAssignedEmployee(targetEmployee);
                summary.setAssignedEmployeeName(targetEmployee.getFullName());
                summary.setAssignmentFlag("MANUAL_ASSIGNED");
            }
            summary.setRegion(customer.getRegion() != null ? customer.getRegion() : targetEmployee.getRegion());
            summary.setAssignmentFlagReason(null);
            summaryRepository.save(summary);
            count++;
        }

        auditService.record(actor, "ASSIGN_CUSTOMERS", "Employee", targetEmployee.getId(),
                "Assigned " + count + " customer(s) to " + targetEmployee.getFullName());

        return count;
    }

    private EmployeeDto enrichDto(Employee emp) {
        EmployeeDto dto = customerMapper.toEmployeeDto(emp);
        if (emp.getRole() == Employee.Role.REGIONAL_HEAD) {
            List<Long> regIds = userRegionAssignmentRepository.findByUserIdAndActiveTrue(emp.getId()).stream()
                    .map(ura -> ura.getRegion().getId())
                    .toList();
            dto.setAssignedRegionIds(regIds);
        } else if (emp.getRegion() != null) {
            dto.setAssignedRegionIds(List.of(emp.getRegion().getId()));
        } else {
            dto.setAssignedRegionIds(List.of());
        }
        dto.setAssignedCustomerCount(assignmentRepository.findByEmployeeIdAndActiveTrue(emp.getId()).size());
        dto.setFulfilledPtpCount(ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc().stream()
                .filter(p -> p.getEmployee() != null && p.getEmployee().getId().equals(emp.getId())
                        && p.getStatus() == com.recovery.crm.entity.PtpRecord.PtpStatus.FULFILLED)
                .count());
        return dto;
    }
}
