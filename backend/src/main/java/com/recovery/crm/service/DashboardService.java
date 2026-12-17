package com.recovery.crm.service;

import com.recovery.crm.dto.ActivityLogDto;
import com.recovery.crm.dto.BankSummaryDto;
import com.recovery.crm.dto.BptpRecordDto;
import com.recovery.crm.dto.BreakdownItemDto;
import com.recovery.crm.dto.DashboardStatsDto;
import com.recovery.crm.dto.EmployeeActivitySummaryDto;
import com.recovery.crm.dto.FollowUpItemDto;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.entity.DailyExcelBatch;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.ImportHistory;
import com.recovery.crm.entity.OcbcPerformanceReport;
import com.recovery.crm.entity.OcbcPerformanceRow;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.entity.PtpRecord;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSpecifications;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.repository.DailyExcelBatchRepository;
import com.recovery.crm.repository.EmployeeRepository;
import com.recovery.crm.repository.ImportHistoryRepository;
import com.recovery.crm.repository.OcbcPerformanceReportRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final DailyActivityLogRepository activityLogRepository;
    private final DailyExcelBatchRepository dailyExcelBatchRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final BptpRecordRepository bptpRecordRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final RegionRepository regionRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final OcbcPerformanceReportRepository ocbcReportRepository;
    private final CustomerMapper customerMapper;
    private final FollowUpService followUpService;

    public DashboardService(CustomerRepository customerRepository,
                            CustomerRecoverySummaryRepository summaryRepository,
                            DailyActivityLogRepository activityLogRepository,
                            DailyExcelBatchRepository dailyExcelBatchRepository,
                            PtpRecordRepository ptpRecordRepository,
                            BptpRecordRepository bptpRecordRepository,
                            PaymentRecordRepository paymentRecordRepository,
                            ImportHistoryRepository importHistoryRepository,
                            RegionRepository regionRepository,
                            EmployeeRepository employeeRepository,
                            UserRegionAssignmentRepository userRegionAssignmentRepository,
                            OcbcPerformanceReportRepository ocbcReportRepository,
                            CustomerMapper customerMapper,
                            FollowUpService followUpService) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.activityLogRepository = activityLogRepository;
        this.dailyExcelBatchRepository = dailyExcelBatchRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.bptpRecordRepository = bptpRecordRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.regionRepository = regionRepository;
        this.employeeRepository = employeeRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.ocbcReportRepository = ocbcReportRepository;
        this.customerMapper = customerMapper;
        this.followUpService = followUpService;
    }

    @Transactional(readOnly = true)
    public DashboardStatsDto getDashboardStats() {
        return getDashboardStats(null, null);
    }

    @Transactional(readOnly = true)
    public DashboardStatsDto getDashboardStats(LocalDate filterDate, Long filterRegionId) {
        LocalDate targetDate = filterDate != null ? filterDate : LocalDate.now();
        LocalDate monthStart = targetDate.withDayOfMonth(1);
        LocalDateTime startOfDay = targetDate.atStartOfDay();
        LocalDateTime endOfDay = targetDate.plusDays(1).atStartOfDay();

        DashboardStatsDto dto = new DashboardStatsDto();
        dto.setFilterDate(targetDate);
        dto.setFilterRegionId(filterRegionId);

        Region selectedRegion = filterRegionId != null ? regionRepository.findById(filterRegionId).orElse(null) : null;

        if (filterRegionId == null) {
            dto.setTotalCustomers(customerRepository.count());
            dto.setN1Customers(customerRepository.countByCdBucket1IgnoreCase("N1"));
            dto.setN2Customers(customerRepository.countByCdBucket1IgnoreCase("N2"));
            dto.setN3Customers(customerRepository.countByCdBucket1IgnoreCase("N3"));
            dto.setTotalOutstandingPrincipal(safeZero(customerRepository.sumOutstandingPrincipal()));
            dto.setTotalMonthTad(safeZero(customerRepository.sumMonthTad()));
            dto.setTotalMonthMad(safeZero(customerRepository.sumMonthMad()));
            dto.setTotalStates(customerRepository.countDistinctStates());
            dto.setTotalCities(customerRepository.countDistinctCities());
            dto.setCustomersByState(mergeAndSortBreakdowns(customerRepository.countGroupByState(), 10));
            dto.setCustomersByCdBucket(mergeAndSortBreakdowns(customerRepository.countGroupByCdBucket(), 10));
            dto.setCustomersByOccupation(mergeAndSortBreakdowns(customerRepository.countGroupByOccupation(), 10));
            dto.setBankSummaries(buildBankSummaries(customerRepository.summarizeByBank()));
        } else {
            Specification<Customer> spec = CustomerSpecifications.withFiltersAndRegions(
                    null, null, null, null, null, null, null, null,
                    filterRegionId, null, null, null, null, null, null, null
            );
            List<Customer> scopedCustomers = customerRepository.findAll(spec);
            populateScopedCustomerStats(dto, scopedCustomers);
        }

        List<Region> allRegions = regionRepository.findAllByOrderByNameAsc();
        dto.setTotalRegions(allRegions.size());
        dto.setActiveRegions(allRegions.stream().filter(r -> r.getStatus() == Region.Status.ACTIVE).count());

        List<Employee> allRegionalHeads = employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.REGIONAL_HEAD);
        dto.setRegionalHeadsCount(allRegionalHeads.stream().filter(Employee::isActive).count());
        dto.setEmployeesCount(employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.EMPLOYEE).size());

        List<CustomerRecoverySummary> allSummaries = summaryRepository.findAll();
        List<CustomerRecoverySummary> filteredSummaries = allSummaries.stream()
                .filter(s -> filterRegionId == null || (resolveRegionId(s.getRegion(), s.getCustomer()) != null
                        && filterRegionId.equals(resolveRegionId(s.getRegion(), s.getCustomer()))))
                .toList();

        long assignedCount = filteredSummaries.stream()
                .filter(s -> s.getAssignedRegionalHead() != null || s.getAssignedEmployee() != null)
                .count();
        long flaggedCount = filteredSummaries.stream()
                .filter(s -> s.getAssignmentFlag() != null && s.getAssignmentFlag().startsWith("FLAGGED"))
                .count();
        dto.setAssignedCustomers(assignedCount);
        dto.setUnassignedCustomers(Math.max(0, dto.getTotalCustomers() - assignedCount));
        dto.setFlaggedCustomers(flaggedCount);

        // Daily Contacts & Follow-ups (date + region filtered)
        List<DailyActivityLog> allActivities = activityLogRepository.findAllWithCustomerOrderByContactDateTimeDesc();
        List<DailyActivityLog> filteredActivities = allActivities.stream()
                .filter(l -> filterRegionId == null || filterRegionId.equals(resolveRegionId(l.getRegion(), l.getCustomer())))
                .toList();

        long contactedToday = filteredActivities.stream()
                .filter(l -> !l.getContactDateTime().isBefore(startOfDay) && l.getContactDateTime().isBefore(endOfDay))
                .map(l -> l.getCustomer().getId())
                .distinct()
                .count();
        dto.setContactedToday(contactedToday);
        dto.setNotContactedToday(Math.max(0, dto.getTotalCustomers() - contactedToday));

        long followUpsDueToday = 0;
        long followUpsOverdue = 0;
        List<FollowUpItemDto> upcomingFollowUps = new ArrayList<>();
        List<CustomerRecoverySummary> withFollowUps = filteredSummaries.stream()
                .filter(s -> s.getNextFollowUpDate() != null)
                .sorted(Comparator.comparing(CustomerRecoverySummary::getNextFollowUpDate))
                .toList();
        for (CustomerRecoverySummary s : withFollowUps) {
            if (s.getNextFollowUpDate().isBefore(targetDate)) {
                followUpsOverdue++;
            } else if (s.getNextFollowUpDate().isEqual(targetDate)) {
                followUpsDueToday++;
            }
            if (!s.getNextFollowUpDate().isBefore(targetDate) && upcomingFollowUps.size() < 10) {
                FollowUpItemDto item = followUpService.toFollowUpDto(s);
                item.setBucketCategory(s.getNextFollowUpDate().isEqual(targetDate) ? "TODAY" : "UPCOMING");
                upcomingFollowUps.add(item);
            }
        }
        dto.setFollowUpsDueToday(followUpsDueToday);
        dto.setFollowUpsOverdue(followUpsOverdue);
        dto.setUpcomingFollowUps(upcomingFollowUps);

        // PTP, BPTP & Payment Collections Statistics
        List<PtpRecord> allPtps = ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc().stream()
                .filter(p -> filterRegionId == null || filterRegionId.equals(resolveRegionId(p.getRegion(), p.getCustomer())))
                .toList();

        List<PtpRecord> stockPtps = allPtps.stream()
                .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                .toList();
        BigDecimal ptpStockVal = stockPtps.stream()
                .map(p -> safeZero(p.getPromisedAmount()).subtract(safeZero(p.getPaidAmount())).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PtpRecord> freshPtps = allPtps.stream()
                .filter(p -> p.getCreatedDate() != null && targetDate.equals(p.getCreatedDate().toLocalDate()))
                .toList();

        List<BptpRecord> allBptps = bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc().stream()
                .filter(b -> filterRegionId == null || filterRegionId.equals(resolveRegionId(b.getRegion(), b.getCustomer())))
                .toList();

        dto.setActivePtps(stockPtps.size());
        dto.setPtpStockCount(stockPtps.size());
        dto.setPtpStockValue(ptpStockVal);
        dto.setFreshPtpsToday(freshPtps.size());
        dto.setFreshPtpAmountToday(freshPtps.stream().map(p -> safeZero(p.getPromisedAmount())).reduce(BigDecimal.ZERO, BigDecimal::add));
        dto.setPtpsDueToday(stockPtps.stream().filter(p -> targetDate.equals(p.getPromiseDate())).count());
        dto.setFulfilledPtps(allPtps.stream().filter(p -> p.getStatus() == PtpRecord.PtpStatus.FULFILLED).count());
        dto.setBrokenPtps(allPtps.stream().filter(p -> p.getStatus() == PtpRecord.PtpStatus.BROKEN).count());
        dto.setBptpCount(allBptps.size());
        dto.setTotalPromisedAmount(ptpStockVal);

        // Payment collections (Total, Today, MTD)
        List<PaymentRecord> filteredPayments = paymentRecordRepository.findAllWithCustomerOrderByDateDesc().stream()
                .filter(p -> filterRegionId == null || filterRegionId.equals(resolveRegionId(p.getRegion(), p.getCustomer())))
                .toList();

        BigDecimal totalCollections = filteredPayments.stream()
                .map(p -> safeZero(p.getAmountPaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal todayCollections = filteredPayments.stream()
                .filter(p -> targetDate.equals(p.getPaymentDate()))
                .map(p -> safeZero(p.getAmountPaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal mtdCollections = filteredPayments.stream()
                .filter(p -> p.getPaymentDate() != null
                        && !p.getPaymentDate().isBefore(monthStart)
                        && !p.getPaymentDate().isAfter(targetDate))
                .map(p -> safeZero(p.getAmountPaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        dto.setTotalCollections(totalCollections);
        dto.setTodayCollections(todayCollections);
        dto.setMtdCollections(mtdCollections);
        dto.setTotalCollectedAmount(totalCollections);

        dto.setRecentActivities(filteredActivities.stream().limit(8).map(customerMapper::toActivityLogDto).toList());
        dto.setRecentBptpCases(allBptps.stream().limit(8).map(customerMapper::toBptpDto).toList());

        List<EmployeeActivitySummaryDto> empSummary = activityLogRepository.summarizeByEmployee().stream()
                .map(row -> new EmployeeActivitySummaryDto(
                        row[0] != null ? row[0].toString() : "Caller",
                        ((Number) row[1]).longValue(),
                        ((Number) row[2]).longValue()
                ))
                .limit(10)
                .toList();
        dto.setEmployeeActivitySummary(empSummary);

        dto.setRecentImports(
                importHistoryRepository.findTop5ByOrderByUploadDateDesc().stream()
                        .map(customerMapper::toImportHistoryDto)
                        .toList()
        );

        // Region-wise performance & allocation
        List<Map<String, Object>> regPerf = new ArrayList<>();
        for (Region reg : allRegions) {
            if (filterRegionId != null && !reg.getId().equals(filterRegionId)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", reg.getId());
            m.put("name", reg.getName());
            m.put("status", reg.getStatus().name());
            String rhName = userRegionAssignmentRepository.findByRegionIdAndActiveTrue(reg.getId()).stream()
                    .findFirst()
                    .map(UserRegionAssignment::getUser)
                    .map(Employee::getFullName)
                    .orElse("Unassigned");
            m.put("regionalHeadName", rhName);

            List<CustomerRecoverySummary> regSums = allSummaries.stream()
                    .filter(s -> reg.getId().equals(resolveRegionId(s.getRegion(), s.getCustomer())))
                    .toList();
            long regCustomers = customerRepository.countByRegionId(reg.getId());
            long regAssigned = regSums.stream()
                    .filter(s -> s.getAssignedRegionalHead() != null || s.getAssignedEmployee() != null)
                    .count();

            List<PtpRecord> regPtps = allPtps.stream()
                    .filter(p -> reg.getId().equals(resolveRegionId(p.getRegion(), p.getCustomer())))
                    .toList();
            BigDecimal regCollected = filteredPayments.stream()
                    .filter(p -> reg.getId().equals(resolveRegionId(p.getRegion(), p.getCustomer())))
                    .map(p -> safeZero(p.getAmountPaid()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            m.put("customers", regCustomers);
            m.put("assigned", regAssigned);
            m.put("unassigned", Math.max(0, regCustomers - regAssigned));
            m.put("activePtps", regPtps.stream().filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT).count());
            m.put("fulfilled", regPtps.stream().filter(p -> p.getStatus() == PtpRecord.PtpStatus.FULFILLED).count());
            m.put("broken", regPtps.stream().filter(p -> p.getStatus() == PtpRecord.PtpStatus.BROKEN).count());
            m.put("collected", regCollected);
            regPerf.add(m);
        }
        dto.setRegionPerformance(regPerf);

        // Regional Head-wise allocation & performance
        List<Map<String, Object>> rhList = new ArrayList<>();
        for (Employee rh : allRegionalHeads) {
            List<UserRegionAssignment> assignments = userRegionAssignmentRepository.findByUserIdAndActiveTrue(rh.getId());
            Set<Long> rhRegionIds = assignments.stream().map(a -> a.getRegion().getId()).collect(Collectors.toSet());
            if (filterRegionId != null && !rhRegionIds.contains(filterRegionId)) continue;

            String regionNames = assignments.stream()
                    .map(a -> a.getRegion().getName())
                    .collect(Collectors.joining(", "));

            long rhCustCount = allSummaries.stream()
                    .filter(s -> (s.getAssignedRegionalHead() != null && s.getAssignedRegionalHead().getId().equals(rh.getId()))
                            || (resolveRegionId(s.getRegion(), s.getCustomer()) != null
                            && rhRegionIds.contains(resolveRegionId(s.getRegion(), s.getCustomer()))))
                    .count();
            long rhPtpStock = stockPtps.stream()
                    .filter(p -> {
                        Long rid = resolveRegionId(p.getRegion(), p.getCustomer());
                        return rid != null && rhRegionIds.contains(rid);
                    })
                    .count();
            long rhBptps = allBptps.stream()
                    .filter(b -> {
                        Long rid = resolveRegionId(b.getRegion(), b.getCustomer());
                        return rid != null && rhRegionIds.contains(rid);
                    })
                    .count();
            BigDecimal rhCollected = filteredPayments.stream()
                    .filter(p -> {
                        Long rid = resolveRegionId(p.getRegion(), p.getCustomer());
                        return rid != null && rhRegionIds.contains(rid);
                    })
                    .map(p -> safeZero(p.getAmountPaid()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", rh.getId());
            row.put("fullName", rh.getFullName());
            row.put("employeeCode", rh.getEmployeeCode());
            row.put("active", rh.isActive());
            row.put("regions", StringUtils.hasText(regionNames) ? regionNames : "Unassigned");
            row.put("customers", rhCustCount);
            row.put("ptpStock", rhPtpStock);
            row.put("bptps", rhBptps);
            row.put("collected", rhCollected);
            rhList.add(row);
        }
        dto.setRegionalHeadAllocation(rhList);
        dto.setEmployeePerformance(buildCallerPerformanceSummary(filteredSummaries, filteredPayments, allPtps, empSummary));

        // Latest Daily / Master Import Status
        populateLatestImportStatus(dto);

        // OCBC NPA Daily Performance Snapshot (matched to filterDate or latest report)
        populateOcbcDashboardSnapshot(dto, targetDate, selectedRegion);

        return dto;
    }

    private List<Map<String, Object>> buildCallerPerformanceSummary(List<CustomerRecoverySummary> summaries,
                                                                      List<PaymentRecord> payments,
                                                                      List<PtpRecord> ptps,
                                                                      List<EmployeeActivitySummaryDto> empSummary) {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        for (CustomerRecoverySummary s : summaries) {
            String caller = StringUtils.hasText(s.getLastCallerName()) ? s.getLastCallerName().trim()
                    : (s.getCustomer() != null && StringUtils.hasText(s.getCustomer().getTcName()) ? s.getCustomer().getTcName().trim() : null);
            if (!StringUtils.hasText(caller)) continue;
            Map<String, Object> m = map.computeIfAbsent(caller, k -> initCallerMap(k));
            m.put("allocated", ((Number) m.get("allocated")).longValue() + 1L);
        }
        for (PaymentRecord p : payments) {
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName().trim() : p.getVerifiedByName();
            if (!StringUtils.hasText(caller)) continue;
            Map<String, Object> m = map.computeIfAbsent(caller, k -> initCallerMap(k));
            m.put("paymentsCount", ((Number) m.get("paymentsCount")).longValue() + 1L);
            m.put("collectedValue", ((BigDecimal) m.get("collectedValue")).add(safeZero(p.getAmountPaid())));
        }
        for (PtpRecord p : ptps) {
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName().trim() : p.getEmployeeName();
            if (!StringUtils.hasText(caller)) continue;
            Map<String, Object> m = map.computeIfAbsent(caller, k -> initCallerMap(k));
            m.put("ptpCount", ((Number) m.get("ptpCount")).longValue() + 1L);
        }
        for (EmployeeActivitySummaryDto e : empSummary) {
            if (!StringUtils.hasText(e.getEmployeeName())) continue;
            Map<String, Object> m = map.computeIfAbsent(e.getEmployeeName().trim(), k -> initCallerMap(k));
            m.put("activities", e.getActivityCount());
            m.put("customers", e.getUniqueCustomersContacted());
        }
        return map.values().stream()
                .sorted((a, b) -> ((BigDecimal) b.get("collectedValue")).compareTo((BigDecimal) a.get("collectedValue")))
                .limit(12)
                .toList();
    }

    private Map<String, Object> initCallerMap(String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("allocated", 0L);
        m.put("activities", 0L);
        m.put("customers", 0L);
        m.put("paymentsCount", 0L);
        m.put("collectedValue", BigDecimal.ZERO);
        m.put("ptpCount", 0L);
        return m;
    }

    private void populateLatestImportStatus(DashboardStatsDto dto) {
        Map<String, Object> status = new LinkedHashMap<>();
        List<DailyExcelBatch> batches = dailyExcelBatchRepository.findAllByOrderByUploadedAtDesc();
        if (!batches.isEmpty()) {
            DailyExcelBatch b = batches.get(0);
            status.put("hasDailyImport", true);
            status.put("dailyBatchId", b.getId());
            status.put("dailyFileName", b.getOriginalFileName());
            status.put("dailyStatus", b.getStatus());
            status.put("reportingDate", b.getReportingDate());
            status.put("dailyUploadedAt", b.getUploadedAt());
            status.put("totalRowsProcessed", b.getTotalRowsProcessed());
            status.put("paymentUpdates", b.getPaymentUpdatesCount());
            status.put("newPtps", b.getNewPtpsCount());
            status.put("newBptps", b.getNewBptpsCount());
            status.put("newActivities", b.getNewActivitiesCount());
            status.put("duplicatesSkipped", b.getDuplicateRecordsSkippedCount());
            status.put("unmatchedRows", b.getUnmatchedCustomersCount());
            status.put("hasDiscrepancies", b.isHasDiscrepancies());
        } else {
            status.put("hasDailyImport", false);
        }

        List<ImportHistory> masterImports = importHistoryRepository.findTop5ByOrderByUploadDateDesc();
        if (!masterImports.isEmpty()) {
            ImportHistory ih = masterImports.get(0);
            status.put("hasMasterImport", true);
            status.put("masterFileName", ih.getOriginalFileName());
            status.put("masterStatus", ih.getImportStatus());
            status.put("masterUploadDate", ih.getUploadDate());
            status.put("masterSelectedRecords", ih.getSuccessfulRecords());
        } else {
            status.put("hasMasterImport", false);
        }
        dto.setLatestImportStatus(status);
    }

    private void populateOcbcDashboardSnapshot(DashboardStatsDto dto, LocalDate targetDate, Region selectedRegion) {
        List<OcbcPerformanceReport> allOcbc = ocbcReportRepository.findByIsCurrentTrueOrderByReportDateDescUploadedAtDesc();
        if (allOcbc.isEmpty()) {
            dto.setOcbcReportSummary(Map.of("available", false));
            dto.setOcbcPerformanceRows(List.of());
            return;
        }
        List<OcbcPerformanceReport> dateMatched = allOcbc.stream()
                .filter(r -> targetDate.equals(r.getReportDate()))
                .toList();
        boolean exactDate = !dateMatched.isEmpty();
        LocalDate effectiveDate = exactDate ? targetDate : allOcbc.get(0).getReportDate();

        List<OcbcPerformanceReport> effectiveReports = allOcbc.stream()
                .filter(r -> effectiveDate.equals(r.getReportDate()))
                .filter(r -> selectedRegion == null || r.getState() == null
                        || r.getState().equalsIgnoreCase(selectedRegion.getName()))
                .toList();

        List<Map<String, Object>> rows = new ArrayList<>();
        for (OcbcPerformanceReport rep : effectiveReports) {
            for (OcbcPerformanceRow r : rep.getRows()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("reportDate", rep.getReportDate());
                m.put("state", rep.getState());
                m.put("callerName", r.getCallerName());
                m.put("teamLeadName", r.getTeamLeadName());
                m.put("dataOrigin", r.getDataOrigin());
                m.put("rowType", r.getRowType());
                m.put("allocationCount", r.getAllocationCount());
                m.put("allocationValue", r.getAllocationValue());
                m.put("monthTarget", r.getMonthTarget());
                m.put("mtdCollectionCount", r.getMtdCollectionCount());
                m.put("mtdCollectionValue", r.getMtdCollectionValue());
                m.put("todayCollectionCount", r.getTodayCollectionCount());
                m.put("todayCollectionValue", r.getTodayCollectionValue());
                m.put("tomorrowPlanCount", r.getTomorrowPlanCount());
                m.put("ptpStockCount", r.getPtpStockCount());
                m.put("ptpStockValue", r.getPtpStockValue());
                m.put("rorPercent", r.getRorPercent());
                m.put("freshPtpCount", r.getFreshPtpCount());
                m.put("freshPtpValue", r.getFreshPtpValue());
                rows.add(m);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("available", true);
        summary.put("reportDate", effectiveDate);
        summary.put("exactDateMatch", exactDate);
        summary.put("reportCount", effectiveReports.size());
        summary.put("hasDiscrepancies", effectiveReports.stream().anyMatch(OcbcPerformanceReport::isHasDiscrepancies));
        summary.put("bankReportName", effectiveReports.isEmpty() ? "OCBC NPA" : effectiveReports.get(0).getBankReportName());
        dto.setOcbcReportSummary(summary);
        dto.setOcbcPerformanceRows(rows);
    }

    private Long resolveRegionId(Region directRegion, Customer c) {
        if (directRegion != null) return directRegion.getId();
        return (c != null && c.getRegion() != null) ? c.getRegion().getId() : null;
    }

    private void populateScopedCustomerStats(DashboardStatsDto dto, List<Customer> customers) {
        dto.setTotalCustomers(customers.size());
        dto.setN1Customers(customers.stream().filter(c -> "N1".equalsIgnoreCase(c.getCdBucket1())).count());
        dto.setN2Customers(customers.stream().filter(c -> "N2".equalsIgnoreCase(c.getCdBucket1())).count());
        dto.setN3Customers(customers.stream().filter(c -> "N3".equalsIgnoreCase(c.getCdBucket1())).count());
        dto.setTotalOutstandingPrincipal(customers.stream().map(c -> safeZero(c.getOsPrincipalMonthend())).reduce(BigDecimal.ZERO, BigDecimal::add));
        dto.setTotalMonthTad(customers.stream().map(c -> safeZero(c.getMonthTad())).reduce(BigDecimal.ZERO, BigDecimal::add));
        dto.setTotalMonthMad(customers.stream().map(c -> safeZero(c.getMonthMad())).reduce(BigDecimal.ZERO, BigDecimal::add));
        dto.setTotalStates(customers.stream().map(Customer::getState).filter(StringUtils::hasText).distinct().count());
        dto.setTotalCities(customers.stream().map(Customer::getCity).filter(StringUtils::hasText).distinct().count());
        dto.setCustomersByState(groupCustomers(customers, Customer::getState));
        dto.setCustomersByCdBucket(groupCustomers(customers, Customer::getCdBucket1));
        dto.setCustomersByOccupation(groupCustomers(customers, Customer::getOccupation));
        dto.setBankSummaries(List.of());
    }

    private List<BreakdownItemDto> groupCustomers(List<Customer> customers, java.util.function.Function<Customer, String> keyFn) {
        Map<String, BreakdownItemDto> map = new LinkedHashMap<>();
        for (Customer c : customers) {
            String raw = keyFn.apply(c);
            String label = StringUtils.hasText(raw) ? raw.trim() : "Not Specified";
            BigDecimal principal = safeZero(c.getOsPrincipalMonthend());
            map.merge(label, new BreakdownItemDto(label, 1, principal), (a, b) -> {
                a.setCount(a.getCount() + b.getCount());
                a.setTotalOutstandingPrincipal(a.getTotalOutstandingPrincipal().add(b.getTotalOutstandingPrincipal()));
                return a;
            });
        }
        return map.values().stream()
                .sorted(Comparator.comparingLong(BreakdownItemDto::getCount).reversed())
                .limit(10)
                .toList();
    }

    private List<BreakdownItemDto> mergeAndSortBreakdowns(List<Object[]> rawRows, int limit) {
        Map<String, BreakdownItemDto> merged = new LinkedHashMap<>();
        for (Object[] row : rawRows) {
            String rawLabel = row[0] != null ? row[0].toString().trim() : "";
            String label = StringUtils.hasText(rawLabel) ? rawLabel : "Not Specified";
            long count = ((Number) row[1]).longValue();
            BigDecimal principal = row[2] != null ? new BigDecimal(row[2].toString()) : BigDecimal.ZERO;

            merged.merge(label, new BreakdownItemDto(label, count, principal), (a, b) -> {
                a.setCount(a.getCount() + b.getCount());
                a.setTotalOutstandingPrincipal(a.getTotalOutstandingPrincipal().add(b.getTotalOutstandingPrincipal()));
                return a;
            });
        }
        return merged.values().stream()
                .sorted(Comparator.comparingLong(BreakdownItemDto::getCount).reversed())
                .limit(limit)
                .toList();
    }

    private List<BankSummaryDto> buildBankSummaries(List<Object[]> rawRows) {
        List<BankSummaryDto> list = new ArrayList<>();
        for (Object[] row : rawRows) {
            String rawName = row[0] != null ? row[0].toString().trim() : "";
            String bankName = StringUtils.hasText(rawName) ? rawName : "Unspecified Bank";
            long count = ((Number) row[1]).longValue();
            BigDecimal principal = row[2] != null ? new BigDecimal(row[2].toString()) : BigDecimal.ZERO;
            BigDecimal tad = row[3] != null ? new BigDecimal(row[3].toString()) : BigDecimal.ZERO;
            BigDecimal mad = row[4] != null ? new BigDecimal(row[4].toString()) : BigDecimal.ZERO;
            String latestMonth = row[5] != null ? row[5].toString() : null;
            list.add(new BankSummaryDto(bankName, count, principal, tad, mad, latestMonth));
        }
        return list;
    }

    private BigDecimal safeZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
