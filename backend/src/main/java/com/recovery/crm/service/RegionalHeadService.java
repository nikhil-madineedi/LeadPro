package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerAssignment;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.entity.PtpRecord;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.RoleEntity;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.EmployeeRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.RoleRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RegionalHeadService {

    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerAssignmentRepository assignmentRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final BptpRecordRepository bptpRecordRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    public RegionalHeadService(EmployeeRepository employeeRepository,
                               RoleRepository roleRepository,
                               RegionRepository regionRepository,
                               UserRegionAssignmentRepository userRegionAssignmentRepository,
                               CustomerRepository customerRepository,
                               CustomerRecoverySummaryRepository summaryRepository,
                               CustomerAssignmentRepository assignmentRepository,
                               PtpRecordRepository ptpRecordRepository,
                               BptpRecordRepository bptpRecordRepository,
                               PaymentRecordRepository paymentRecordRepository,
                               PasswordEncoder passwordEncoder,
                               AccessControlService accessControlService,
                               AuditService auditService) {
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.assignmentRepository = assignmentRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.bptpRecordRepository = bptpRecordRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllRegionalHeads() {
        accessControlService.assertHead();
        List<Employee> heads = employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.REGIONAL_HEAD);
        List<CustomerRecoverySummary> allSummaries = summaryRepository.findAll();
        List<PtpRecord> allPtps = ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc();
        List<BptpRecord> allBptps = bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc();
        List<PaymentRecord> allPayments = paymentRecordRepository.findAllWithCustomerOrderByDateDesc();

        Map<Long, Long> custCountByRegion = new HashMap<>();
        for (Region reg : regionRepository.findAll()) {
            custCountByRegion.put(reg.getId(), customerRepository.countByRegionId(reg.getId()));
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (Employee rh : heads) {
            List<UserRegionAssignment> assignments = userRegionAssignmentRepository.findByUserIdAndActiveTrue(rh.getId());
            List<Map<String, Object>> assignedRegions = new ArrayList<>();
            List<Long> regionIds = new ArrayList<>();

            for (UserRegionAssignment ura : assignments) {
                Region reg = ura.getRegion();
                if (reg == null) continue;
                regionIds.add(reg.getId());
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("id", reg.getId());
                rm.put("name", reg.getName());
                rm.put("code", reg.getCode());
                rm.put("customerCount", custCountByRegion.getOrDefault(reg.getId(), 0L));
                assignedRegions.add(rm);
            }

            Set<Long> rhRegionIdSet = regionIds.stream().collect(Collectors.toSet());
            long customerCount = allSummaries.stream()
                    .filter(s -> (s.getAssignedRegionalHead() != null && s.getAssignedRegionalHead().getId().equals(rh.getId()))
                            || (s.getRegion() != null && rhRegionIdSet.contains(s.getRegion().getId())))
                    .count();

            List<PtpRecord> rhPtps = allPtps.stream()
                    .filter(p -> {
                        Long regId = p.getRegion() != null ? p.getRegion().getId()
                                : (p.getCustomer().getRegion() != null ? p.getCustomer().getRegion().getId() : null);
                        return regId != null && rhRegionIdSet.contains(regId);
                    })
                    .toList();

            long activePtps = rhPtps.stream()
                    .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                    .count();
            long fulfilledPtps = rhPtps.stream()
                    .filter(p -> p.getStatus() == PtpRecord.PtpStatus.FULFILLED)
                    .count();
            long bptpCount = allBptps.stream()
                    .filter(b -> {
                        Long regId = b.getRegion() != null ? b.getRegion().getId()
                                : (b.getCustomer().getRegion() != null ? b.getCustomer().getRegion().getId() : null);
                        return regId != null && rhRegionIdSet.contains(regId);
                    })
                    .count();

            BigDecimal ptpCollected = rhPtps.stream()
                    .map(p -> p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal directCollected = allPayments.stream()
                    .filter(pay -> pay.getPtpRecord() == null)
                    .filter(pay -> {
                        Long regId = pay.getRegion() != null ? pay.getRegion().getId()
                                : (pay.getCustomer().getRegion() != null ? pay.getCustomer().getRegion().getId() : null);
                        return regId != null && rhRegionIdSet.contains(regId);
                    })
                    .map(pay -> pay.getAmountPaid() != null ? pay.getAmountPaid() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("id", rh.getId());
            dto.put("employeeCode", rh.getEmployeeCode());
            dto.put("fullName", rh.getFullName());
            dto.put("email", rh.getEmail());
            dto.put("phone", rh.getPhone());
            dto.put("active", rh.isActive());
            dto.put("dateJoined", rh.getDateJoined());
            dto.put("assignedRegionIds", regionIds);
            dto.put("assignedRegions", assignedRegions);
            dto.put("assignedCustomerCount", customerCount);
            dto.put("activePtpCount", activePtps);
            dto.put("fulfilledPtpCount", fulfilledPtps);
            dto.put("bptpCount", bptpCount);
            dto.put("totalCollectedAmount", ptpCollected.add(directCollected));
            results.add(dto);
        }
        return results;
    }

    @Transactional
    public Map<String, Object> createRegionalHead(Map<String, Object> req) {
        Employee headActor = accessControlService.getCurrentEmployee();
        String fullName = asText(req.get("fullName"));
        String email = asText(req.get("email"));
        String phone = asText(req.get("phone"));
        String customCode = asText(req.get("employeeCode"));
        if (!StringUtils.hasText(fullName)) {
            throw new IllegalArgumentException("Regional Head name is required.");
        }
        if (!StringUtils.hasText(email)) {
            email = fullName.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", ".") + "@finrecover.local";
        }
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.findByEmailIgnoreCase(cleanEmail).isPresent()) {
            throw new IllegalArgumentException("A Regional Head with email '" + cleanEmail + "' already exists.");
        }

        String code = StringUtils.hasText(customCode)
                ? customCode.trim().toUpperCase(Locale.ROOT)
                : "RH-" + String.format("%03d", employeeRepository.count() + 1);
        if (employeeRepository.findByEmployeeCodeIgnoreCase(code).isPresent()) {
            throw new IllegalArgumentException("Code '" + code + "' already exists.");
        }

        RoleEntity rhRole = roleRepository.findByNameIgnoreCase("REGIONAL_HEAD").orElse(null);

        Employee rh = new Employee();
        rh.setEmployeeCode(code);
        rh.setFullName(fullName.trim());
        rh.setEmail(cleanEmail);
        rh.setPhone(StringUtils.hasText(phone) ? phone.trim() : null);
        rh.setPasswordHash(passwordEncoder.encode("NonLoginRecord@123"));
        rh.setRole(Employee.Role.REGIONAL_HEAD);
        rh.setRoleEntity(rhRole);
        rh.setManagerId(headActor.getId());
        rh.setActive(req.get("active") == null || Boolean.parseBoolean(String.valueOf(req.get("active"))));
        rh = employeeRepository.save(rh);

        List<Long> regionIds = parseIdList(req.get("regionIds"));
        updateRegionsForRegionalHeadInternal(rh, regionIds, headActor);

        auditService.record(headActor, "CREATE_REGIONAL_HEAD", "Employee", rh.getId(),
                "Created Regional Head record " + rh.getFullName() + " with " + regionIds.size() + " region(s)");

        return findSingleSummary(rh.getId());
    }

    @Transactional
    public Map<String, Object> updateRegionalHead(Long id, Map<String, Object> req) {
        Employee headActor = accessControlService.getCurrentEmployee();
        Employee rh = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Regional Head not found with ID: " + id));
        if (rh.getRole() != Employee.Role.REGIONAL_HEAD) {
            throw new IllegalArgumentException("Record is not a Regional Head.");
        }

        String fullName = asText(req.get("fullName"));
        String email = asText(req.get("email"));
        String phone = asText(req.get("phone"));
        if (StringUtils.hasText(fullName)) {
            rh.setFullName(fullName.trim());
        }
        if (StringUtils.hasText(email)) {
            String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
            employeeRepository.findByEmailIgnoreCase(cleanEmail).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    throw new IllegalArgumentException("Email '" + cleanEmail + "' is already used by another record.");
                }
            });
            rh.setEmail(cleanEmail);
        }
        if (phone != null) {
            rh.setPhone(phone.trim());
        }
        if (req.get("active") != null) {
            rh.setActive(Boolean.parseBoolean(String.valueOf(req.get("active"))));
        }
        rh = employeeRepository.save(rh);

        if (req.containsKey("regionIds")) {
            List<Long> regionIds = parseIdList(req.get("regionIds"));
            updateRegionsForRegionalHeadInternal(rh, regionIds, headActor);
        }

        auditService.record(headActor, "UPDATE_REGIONAL_HEAD", "Employee", rh.getId(),
                "Updated Regional Head record " + rh.getFullName());
        return findSingleSummary(rh.getId());
    }

    @Transactional
    public Map<String, Object> updateRegionsForRegionalHead(Long id, List<Long> regionIds) {
        Employee headActor = accessControlService.getCurrentEmployee();
        Employee rh = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Regional Head not found with ID: " + id));
        if (rh.getRole() != Employee.Role.REGIONAL_HEAD) {
            throw new IllegalArgumentException("Target record is not a Regional Head.");
        }
        updateRegionsForRegionalHeadInternal(rh, regionIds != null ? regionIds : List.of(), headActor);
        auditService.record(headActor, "UPDATE_RH_REGIONS", "Employee", rh.getId(),
                "Updated assigned regions for Regional Head " + rh.getFullName());
        return findSingleSummary(rh.getId());
    }

    @Transactional
    public Map<String, Object> syncUnassignedCustomersByRegion() {
        return syncCustomerAssignmentsByRegion(false);
    }

    @Transactional
    public Map<String, Object> syncCustomerAssignmentsByRegion(boolean includeReassign) {
        Employee headActor = accessControlService.getCurrentEmployee();
        List<CustomerRecoverySummary> allSummaries = summaryRepository.findAll();

        Map<Long, Employee> regionToRh = new HashMap<>();
        Set<Long> ambiguousRegions = new java.util.HashSet<>();
        for (Region reg : regionRepository.findAll()) {
            List<UserRegionAssignment> activeList = userRegionAssignmentRepository.findByRegionIdAndActiveTrue(reg.getId()).stream()
                    .filter(u -> u.getUser() != null && u.getUser().isActive() && u.getUser().getRole() == Employee.Role.REGIONAL_HEAD)
                    .toList();
            if (activeList.size() == 1) {
                regionToRh.put(reg.getId(), activeList.get(0).getUser());
            } else if (activeList.size() > 1) {
                ambiguousRegions.add(reg.getId());
            }
        }

        int newlyAssigned = 0;
        int reassigned = 0;
        int stillFlagged = 0;
        LocalDateTime now = LocalDateTime.now();

        for (CustomerRecoverySummary s : allSummaries) {
            Customer c = s.getCustomer();
            Region region = c.getRegion();
            if (region == null) {
                if (s.getAssignedRegionalHead() == null) {
                    s.setAssignmentFlag("FLAGGED_MISSING_REGION");
                    s.setAssignmentFlagReason("Customer region is missing; assign manually.");
                    summaryRepository.save(s);
                    stillFlagged++;
                }
                continue;
            }
            if (ambiguousRegions.contains(region.getId())) {
                if (s.getAssignedRegionalHead() == null) {
                    s.setAssignmentFlag("FLAGGED_AMBIGUOUS_REGIONAL_HEAD");
                    s.setAssignmentFlagReason("Multiple Regional Heads are assigned to region '" + region.getName() + "'.");
                    summaryRepository.save(s);
                    stillFlagged++;
                }
                continue;
            }
            Employee rh = regionToRh.get(region.getId());
            if (rh == null) {
                if (s.getAssignedRegionalHead() == null) {
                    s.setAssignmentFlag("FLAGGED_NO_REGIONAL_HEAD");
                    s.setAssignmentFlagReason("No Regional Head mapped to region '" + region.getName() + "'.");
                    summaryRepository.save(s);
                    stillFlagged++;
                }
                continue;
            }

            boolean wasAssigned = s.getAssignedRegionalHead() != null;
            if (wasAssigned) {
                if (!includeReassign || s.getAssignedRegionalHead().getId().equals(rh.getId())) {
                    continue;
                }
            }

            s.setRegion(region);
            s.setAssignedRegionalHead(rh);
            s.setAssignedRegionalHeadName(rh.getFullName());
            s.setAssignmentFlag(wasAssigned ? "REASSIGNED_RH" : "AUTO_ASSIGNED_RH");
            s.setAssignmentFlagReason(null);
            summaryRepository.save(s);

            CustomerAssignment prev = assignmentRepository.findFirstByCustomerIdAndActiveTrue(c.getId()).orElse(null);
            Employee prevEmp = null;
            if (prev != null) {
                prevEmp = prev.getEmployee();
                prev.setActive(false);
                prev.setAssignmentStatus("REASSIGNED");
                prev.setReassignmentDate(now);
                assignmentRepository.save(prev);
            }
            CustomerAssignment ca = new CustomerAssignment();
            ca.setCustomer(c);
            ca.setRegion(region);
            ca.setEmployee(rh);
            ca.setPreviousEmployee(prevEmp);
            ca.setAssignedById(headActor.getId());
            ca.setAssignedByName(headActor.getFullName());
            ca.setAssignedAt(now);
            ca.setAssignmentStatus("ACTIVE");
            ca.setActive(true);
            ca.setRemarks((wasAssigned ? "Reassigned" : "Auto-synced") + " to Regional Head via region mapping: " + region.getName());
            assignmentRepository.save(ca);
            if (wasAssigned) {
                reassigned++;
            } else {
                newlyAssigned++;
            }
        }

        auditService.record(headActor, "SYNC_REGION_ASSIGNMENTS", "Region", null,
                "Synced Regional Head assignments: newlyAssigned=" + newlyAssigned + ", reassigned=" + reassigned + ", stillFlagged=" + stillFlagged);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("newlyAssignedCount", newlyAssigned);
        out.put("reassignedCount", reassigned);
        out.put("flaggedCount", stillFlagged);
        return out;
    }

    private void updateRegionsForRegionalHeadInternal(Employee rh, List<Long> targetRegionIds, Employee actor) {
        Set<Long> targetSet = targetRegionIds.stream().collect(Collectors.toSet());
        List<UserRegionAssignment> currentAssignments = userRegionAssignmentRepository.findByUserIdAndActiveTrue(rh.getId());

        for (UserRegionAssignment existing : currentAssignments) {
            if (!targetSet.contains(existing.getRegion().getId())) {
                existing.setActive(false);
                userRegionAssignmentRepository.save(existing);
            }
        }

        Region primaryRegion = null;
        for (Long regionId : targetRegionIds) {
            Region reg = regionRepository.findById(regionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Region not found with ID: " + regionId));
            if (primaryRegion == null) {
                primaryRegion = reg;
            }
            // Deactivate other Regional Heads on this region so region -> Regional Head stays unambiguous
            for (UserRegionAssignment other : userRegionAssignmentRepository.findByRegionIdAndActiveTrue(reg.getId())) {
                if (!other.getUser().getId().equals(rh.getId())) {
                    other.setActive(false);
                    userRegionAssignmentRepository.save(other);
                }
            }
            if (userRegionAssignmentRepository.findByUserIdAndRegionIdAndActiveTrue(rh.getId(), reg.getId()).isEmpty()) {
                UserRegionAssignment ura = new UserRegionAssignment();
                ura.setUser(rh);
                ura.setRegion(reg);
                ura.setAssignedById(actor.getId());
                ura.setActive(true);
                userRegionAssignmentRepository.save(ura);
            }
        }
        rh.setRegion(primaryRegion);
        employeeRepository.save(rh);
    }

    private Map<String, Object> findSingleSummary(Long rhId) {
        return getAllRegionalHeads().stream()
                .filter(m -> rhId.equals(m.get("id")))
                .findFirst()
                .orElse(Map.of("id", rhId));
    }

    private String asText(Object val) {
        return val != null ? val.toString() : null;
    }

    private List<Long> parseIdList(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Number n) {
                ids.add(n.longValue());
            } else if (item != null && StringUtils.hasText(item.toString())) {
                ids.add(Long.parseLong(item.toString().trim()));
            }
        }
        return ids;
    }
}
