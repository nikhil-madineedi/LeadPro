package com.recovery.crm.service;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.RegionDto;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.RegionTelecallerMapping;
import com.recovery.crm.entity.RoleEntity;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.EmployeeRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.RegionTelecallerMappingRepository;
import com.recovery.crm.repository.RoleRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import com.recovery.crm.security.AccessControlService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class RegionService {

    private final RegionRepository regionRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final RegionTelecallerMappingRepository tcMappingRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    public RegionService(RegionRepository regionRepository,
                         EmployeeRepository employeeRepository,
                         RoleRepository roleRepository,
                         CustomerRepository customerRepository,
                         UserRegionAssignmentRepository userRegionAssignmentRepository,
                         RegionTelecallerMappingRepository tcMappingRepository,
                         PasswordEncoder passwordEncoder,
                         AccessControlService accessControlService,
                         AuditService auditService) {
        this.regionRepository = regionRepository;
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.tcMappingRepository = tcMappingRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RegionDto> getVisibleRegions() {
        List<Long> authorizedRegionIds = accessControlService.getAuthorizedRegionIds();
        return regionRepository.findAllByOrderByNameAsc().stream()
                .filter(r -> authorizedRegionIds == null || authorizedRegionIds.contains(r.getId()))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRegionTcMappings() {
        List<Long> authorizedRegionIds = accessControlService.getAuthorizedRegionIds();
        return tcMappingRepository.findAllByOrderByRegionNameAsc().stream()
                .filter(m -> authorizedRegionIds == null || authorizedRegionIds.contains(m.getRegion().getId()))
                .map(m -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", m.getId());
                    row.put("regionId", m.getRegion().getId());
                    row.put("regionName", m.getRegion().getName());
                    row.put("employeeId", m.getEmployee().getId());
                    row.put("employeeName", m.getEmployee().getFullName());
                    row.put("tcName", m.getTcName());
                    row.put("sourceImportId", m.getSourceImportId());
                    row.put("updatedAt", m.getUpdatedAt());
                    return row;
                })
                .toList();
    }

    @Transactional
    public RegionDto createRegion(RegionDto request) {
        accessControlService.assertHead();
        if (!StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("Region name is required.");
        }
        String name = request.getName().trim();
        if (regionRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new IllegalArgumentException("A region named '" + name + "' already exists.");
        }

        Region region = new Region();
        region.setName(name);
        region.setCode(StringUtils.hasText(request.getCode()) ? request.getCode().trim().toUpperCase(Locale.ROOT) : null);
        region.setDescription(request.getDescription());
        region.setStatus(parseStatus(request.getStatus()));
        region = regionRepository.save(region);

        Long resolvedRhId = resolveOrCreateRegionalHeadId(request.getRegionalHeadId(), request.getRegionalHeadName(), region);
        if (resolvedRhId != null) {
            assignRegionalHead(region, resolvedRhId);
        }

        Employee actor = accessControlService.getCurrentEmployee();
        auditService.record(actor, "CREATE_REGION", "Region", region.getId(), "Created region " + region.getName());
        return toDto(region);
    }

    @Transactional
    public RegionDto updateRegion(Long id, RegionDto request) {
        accessControlService.assertHead();
        Region region = regionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Region not found with ID: " + id));

        if (StringUtils.hasText(request.getName())) {
            String trimmedName = request.getName().trim();
            regionRepository.findByNameIgnoreCase(trimmedName).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new IllegalArgumentException("A region named '" + trimmedName + "' already exists.");
                }
            });
            region.setName(trimmedName);
        }
        if (request.getCode() != null) {
            region.setCode(StringUtils.hasText(request.getCode()) ? request.getCode().trim().toUpperCase(Locale.ROOT) : null);
        }
        if (request.getDescription() != null) {
            region.setDescription(request.getDescription());
        }
        if (StringUtils.hasText(request.getStatus())) {
            region.setStatus(parseStatus(request.getStatus()));
        }
        region = regionRepository.save(region);

        Long resolvedRhId = resolveOrCreateRegionalHeadId(request.getRegionalHeadId(), request.getRegionalHeadName(), region);

        // Update Regional Head mapping cleanly without deleting assignment history or altering historical reports
        List<UserRegionAssignment> existingActive = userRegionAssignmentRepository.findByRegionIdAndActiveTrue(region.getId());
        for (UserRegionAssignment ura : existingActive) {
            if (resolvedRhId == null || !ura.getUser().getId().equals(resolvedRhId)) {
                ura.setActive(false);
                userRegionAssignmentRepository.save(ura);
            }
        }
        if (resolvedRhId != null) {
            assignRegionalHead(region, resolvedRhId);
        }

        Employee actor = accessControlService.getCurrentEmployee();
        auditService.record(actor, "UPDATE_REGION", "Region", region.getId(), "Updated region " + region.getName());
        return toDto(region);
    }

    @Transactional
    public List<RegionDto> bulkAssignRegionalHead(List<Long> regionIds, Long regionalHeadId, String regionalHeadName) {
        accessControlService.assertHead();
        if (regionIds == null || regionIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one region to assign.");
        }
        Long resolvedRhId = resolveOrCreateRegionalHeadId(regionalHeadId, regionalHeadName, null);
        List<RegionDto> updated = new ArrayList<>();
        for (Long regionId : regionIds) {
            Region region = regionRepository.findById(regionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Region not found with ID: " + regionId));
            for (UserRegionAssignment existing : userRegionAssignmentRepository.findByRegionIdAndActiveTrue(region.getId())) {
                if (resolvedRhId == null || !existing.getUser().getId().equals(resolvedRhId)) {
                    existing.setActive(false);
                    userRegionAssignmentRepository.save(existing);
                }
            }
            if (resolvedRhId != null) {
                assignRegionalHead(region, resolvedRhId);
            }
            updated.add(toDto(region));
        }
        Employee actor = accessControlService.getCurrentEmployee();
        auditService.record(actor, "BULK_ASSIGN_REGION_HEAD", "Region", null,
                "Updated Regional Head mapping across " + regionIds.size() + " region(s).");
        return updated;
    }

    private Long resolveOrCreateRegionalHeadId(Long regionalHeadId, String regionalHeadName, Region defaultRegion) {
        if (regionalHeadId != null) {
            return regionalHeadId;
        }
        if (!StringUtils.hasText(regionalHeadName)) {
            return null;
        }
        String trimmed = regionalHeadName.trim();
        for (Employee existing : employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.REGIONAL_HEAD)) {
            if (existing.getFullName() != null && existing.getFullName().trim().equalsIgnoreCase(trimmed)) {
                if (!existing.isActive()) {
                    existing.setActive(true);
                    employeeRepository.save(existing);
                }
                return existing.getId();
            }
        }
        RoleEntity rhRole = roleRepository.findByNameIgnoreCase("REGIONAL_HEAD").orElseGet(() -> {
            RoleEntity role = new RoleEntity();
            role.setName("REGIONAL_HEAD");
            role.setDescription("Regional Head management record");
            return roleRepository.save(role);
        });
        String slug = trimmed.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", ".");
        if (slug.isBlank()) slug = "rh";
        Employee rh = new Employee();
        rh.setEmployeeCode("RH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        rh.setFullName(trimmed);
        rh.setEmail(slug + "." + System.currentTimeMillis() + "@finrecover.local");
        rh.setPhone("9000000000");
        rh.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        rh.setRole(Employee.Role.REGIONAL_HEAD);
        rh.setRoleEntity(rhRole);
        rh.setRegion(defaultRegion);
        rh.setActive(true);
        rh.setManagerId(accessControlService.getCurrentEmployee().getId());
        rh = employeeRepository.save(rh);
        return rh.getId();
    }

    private void assignRegionalHead(Region region, Long regionalHeadId) {
        Employee rh = employeeRepository.findById(regionalHeadId)
                .orElseThrow(() -> new ResourceNotFoundException("Regional Head not found with ID: " + regionalHeadId));
        if (rh.getRole() != Employee.Role.REGIONAL_HEAD) {
            throw new IllegalArgumentException("Assigned user must have the REGIONAL_HEAD role.");
        }
        // Keep region -> Regional Head mapping unambiguous without deleting historical assignments
        for (UserRegionAssignment existing : userRegionAssignmentRepository.findByRegionIdAndActiveTrue(region.getId())) {
            if (!existing.getUser().getId().equals(rh.getId())) {
                existing.setActive(false);
                userRegionAssignmentRepository.save(existing);
            }
        }
        if (userRegionAssignmentRepository.findByUserIdAndRegionIdAndActiveTrue(rh.getId(), region.getId()).isEmpty()) {
            UserRegionAssignment ura = new UserRegionAssignment();
            ura.setUser(rh);
            ura.setRegion(region);
            ura.setAssignedById(accessControlService.getCurrentEmployee().getId());
            ura.setActive(true);
            userRegionAssignmentRepository.save(ura);
        }
    }

    private Region.Status parseStatus(String raw) {
        if (!StringUtils.hasText(raw)) {
            return Region.Status.ACTIVE;
        }
        return Region.Status.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    }

    private RegionDto toDto(Region region) {
        RegionDto dto = new RegionDto();
        dto.setId(region.getId());
        dto.setName(region.getName());
        dto.setCode(region.getCode());
        dto.setDescription(region.getDescription());
        dto.setStatus(region.getStatus().name());
        dto.setEmployeeCount(employeeRepository.findByRegionIdAndActiveTrue(region.getId()).size());
        dto.setCustomerCount(customerRepository.countByRegionId(region.getId()));

        userRegionAssignmentRepository.findByRegionIdAndActiveTrue(region.getId()).stream()
                .findFirst()
                .ifPresent(ura -> {
                    dto.setRegionalHeadId(ura.getUser().getId());
                    dto.setRegionalHeadName(ura.getUser().getFullName());
                });

        tcMappingRepository.findByRegionId(region.getId()).ifPresent(tc -> {
            dto.setDesignatedTcEmployeeId(tc.getEmployee().getId());
            dto.setDesignatedTcName(tc.getEmployee().getFullName());
        });
        return dto;
    }
}
