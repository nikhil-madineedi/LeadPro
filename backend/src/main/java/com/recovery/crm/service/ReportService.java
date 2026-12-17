package com.recovery.crm.service;

import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.entity.OcbcPerformanceReport;
import com.recovery.crm.entity.OcbcPerformanceRow;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.entity.PtpRecord;
import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSpecifications;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.repository.OcbcPerformanceReportRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final DailyActivityLogRepository activityLogRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final BptpRecordRepository bptpRecordRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final OcbcPerformanceReportRepository ocbcReportRepository;
    private final OcbcReportService ocbcReportService;
    private final ExcelService excelService;
    private final CustomerMapper customerMapper;

    public ReportService(CustomerRepository customerRepository,
                         CustomerRecoverySummaryRepository summaryRepository,
                         DailyActivityLogRepository activityLogRepository,
                         PtpRecordRepository ptpRecordRepository,
                         BptpRecordRepository bptpRecordRepository,
                         PaymentRecordRepository paymentRecordRepository,
                         OcbcPerformanceReportRepository ocbcReportRepository,
                         OcbcReportService ocbcReportService,
                         ExcelService excelService,
                         CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.activityLogRepository = activityLogRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.bptpRecordRepository = bptpRecordRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.ocbcReportRepository = ocbcReportRepository;
        this.ocbcReportService = ocbcReportService;
        this.excelService = excelService;
        this.customerMapper = customerMapper;
    }

    public record ReportFilter(
            String type,
            LocalDate fromDate,
            LocalDate toDate,
            LocalDate asOfDate,
            Long regionId,
            Long employeeId,
            String callerName,
            String cdBucket,
            String paymentStatus,
            String ptpStatus,
            String state
    ) {
        public static ReportFilter of(String type, LocalDate date, LocalDate fromDate, LocalDate toDate, LocalDate asOfDate,
                                      Long regionId, Long employeeId, String callerName, String cdBucket,
                                      String paymentStatus, String ptpStatus, String state) {
            LocalDate effectiveFrom = fromDate != null ? fromDate : date;
            LocalDate effectiveTo = toDate != null ? toDate : date;
            return new ReportFilter(
                    StringUtils.hasText(type) ? type.trim().toUpperCase(Locale.ROOT) : "ALL_CUSTOMERS",
                    effectiveFrom, effectiveTo, asOfDate, regionId, employeeId,
                    StringUtils.hasText(callerName) ? callerName.trim() : null,
                    StringUtils.hasText(cdBucket) ? cdBucket.trim().toUpperCase(Locale.ROOT) : null,
                    StringUtils.hasText(paymentStatus) ? paymentStatus.trim().toUpperCase(Locale.ROOT) : null,
                    StringUtils.hasText(ptpStatus) ? ptpStatus.trim().toUpperCase(Locale.ROOT) : null,
                    StringUtils.hasText(state) ? state.trim() : null
            );
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportReport(String type, String cdBucket, Long employeeId, String state, LocalDate date) {
        return exportReport(ReportFilter.of(type, date, null, null, null, null, employeeId, null, cdBucket, null, null, state));
    }

    @Transactional(readOnly = true)
    public byte[] exportReport(ReportFilter filter) {
        String reportType = filter.type();
        return switch (reportType) {
            case "ALL_ACTIVE", "ALL_CUSTOMERS", "N1", "N2", "N3", "N1_CUSTOMERS", "N2_CUSTOMERS", "N3_CUSTOMERS" -> {
                String bucket = reportType.startsWith("N1") ? "N1"
                        : reportType.startsWith("N2") ? "N2"
                        : reportType.startsWith("N3") ? "N3"
                        : filter.cdBucket();
                List<Customer> customers = findFilteredCustomers(filter, bucket);
                yield excelService.buildBankOriginalWorkbook(customers);
            }
            case "PAID_UNPAID" -> buildTabularWorkbook("Paid Unpaid Customers", buildPaidUnpaidData(filter));
            case "DAILY_COLLECTIONS", "COLLECTIONS", "PAYMENT_HISTORY" -> buildTabularWorkbook("Payment History", buildPaymentHistoryData(filter));
            case "ACTIVE_PTP", "PTP_ALL", "PTP_HISTORY", "FULFILLED_PTP", "PTP_FULFILLED" -> {
                String effPtpStatus = reportType.contains("FULFILLED") ? "FULFILLED" : filter.ptpStatus();
                ReportFilter adj = new ReportFilter(filter.type(), filter.fromDate(), filter.toDate(), filter.asOfDate(),
                        filter.regionId(), filter.employeeId(), filter.callerName(), filter.cdBucket(),
                        filter.paymentStatus(), effPtpStatus, filter.state());
                yield buildTabularWorkbook("PTP History", buildPtpHistoryData(adj));
            }
            case "BPTP", "BPTP_ALL", "BPTP_HISTORY" -> buildTabularWorkbook("BPTP History", buildBptpHistoryData(filter));
            case "DAILY_ACTIVITY", "DAILY_ACTIVITIES", "FOLLOWUPS_DUE", "FOLLOW_UPS" -> buildTabularWorkbook("Daily Activities", buildDailyActivitiesData(filter));
            case "EMPLOYEE_ACTIVITY", "EMPLOYEE_WISE", "EMPLOYEE_PERFORMANCE", "CALLER_PERFORMANCE" -> buildTabularWorkbook("Caller Performance", buildCallerPerformanceData(filter));
            case "REGION_WISE", "REGION_PERFORMANCE", "RECOVERY_SUMMARY", "MONTHLY_RECOVERY" -> buildTabularWorkbook("Region Performance", buildRegionPerformanceData(filter));
            case "OCBC_DAILY_PERFORMANCE" -> exportOcbcDailyPerformance(filter);
            case "DAILY_COLLECTION_TRACKER" -> {
                LocalDate targetDate = filter.asOfDate() != null ? filter.asOfDate() : filter.toDate();
                yield ocbcReportService.exportDailyTrackerExcel(targetDate, filter.callerName());
            }
            default -> throw new IllegalArgumentException("Unsupported report type: " + reportType);
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> previewReport(String type, Long regionId, Long employeeId, String cdBucket, LocalDate date) {
        return previewReport(ReportFilter.of(type, date, null, null, null, regionId, employeeId, null, cdBucket, null, null, null));
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<String, Object> previewReport(ReportFilter filter) {
        String reportType = filter.type();
        ReportTable table = switch (reportType) {
            case "N1_CUSTOMERS", "N2_CUSTOMERS", "N3_CUSTOMERS", "N1", "N2", "N3", "ALL_CUSTOMERS", "ALL_ACTIVE" -> {
                String bucket = reportType.startsWith("N1") ? "N1"
                        : reportType.startsWith("N2") ? "N2"
                        : reportType.startsWith("N3") ? "N3"
                        : filter.cdBucket();
                yield buildCustomersPreviewData(filter, bucket);
            }
            case "PAID_UNPAID" -> buildPaidUnpaidData(filter);
            case "PAYMENT_HISTORY", "DAILY_COLLECTIONS", "COLLECTIONS" -> buildPaymentHistoryData(filter);
            case "PTP_HISTORY", "PTP_ALL", "PTP_FULFILLED", "ACTIVE_PTP", "FULFILLED_PTP" -> {
                String effPtpStatus = reportType.contains("FULFILLED") ? "FULFILLED" : filter.ptpStatus();
                ReportFilter adj = new ReportFilter(filter.type(), filter.fromDate(), filter.toDate(), filter.asOfDate(),
                        filter.regionId(), filter.employeeId(), filter.callerName(), filter.cdBucket(),
                        filter.paymentStatus(), effPtpStatus, filter.state());
                yield buildPtpHistoryData(adj);
            }
            case "BPTP_HISTORY", "BPTP_ALL", "BPTP" -> buildBptpHistoryData(filter);
            case "DAILY_ACTIVITIES", "DAILY_ACTIVITY", "FOLLOWUPS_DUE", "FOLLOW_UPS" -> buildDailyActivitiesData(filter);
            case "CALLER_PERFORMANCE", "EMPLOYEE_WISE", "EMPLOYEE_PERFORMANCE", "EMPLOYEE_ACTIVITY" -> buildCallerPerformanceData(filter);
            case "REGION_PERFORMANCE", "REGION_WISE", "RECOVERY_SUMMARY", "MONTHLY_RECOVERY" -> buildRegionPerformanceData(filter);
            case "OCBC_DAILY_PERFORMANCE" -> buildOcbcPerformancePreviewData(filter);
            case "DAILY_COLLECTION_TRACKER" -> buildDailyTrackerPreviewData(filter);
            default -> throw new IllegalArgumentException("Unsupported report type: " + reportType);
        };

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("columns", table.columns());
        out.put("rows", table.rows());
        out.put("totalRows", table.rows().size());
        return out;
    }

    private ReportTable buildCustomersPreviewData(ReportFilter filter, String bucket) {
        List<Map<String, String>> cols = List.of(
                col("customerId", "Customer ID"),
                col("realid", "Real ID"),
                col("name", "Customer Name"),
                col("phone", "Phone"),
                col("region", "Region"),
                col("regionalHead", "Regional Head"),
                col("caller", "Caller Name"),
                col("bucket1", "CD Bucket"),
                col("principal", "O/S Principal"),
                col("paymentStatus", "Payment Status"),
                col("collectedAmount", "Collected"),
                col("status", "Dispo / Status")
        );
        List<Customer> customers = findFilteredCustomers(filter, bucket);
        Map<Long, CustomerRecoverySummary> sumMap = loadSummaryMap(customers);
        Map<Long, BigDecimal> asOfPaidMap = loadPaidAmountsUpTo(filter.asOfDate());

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Customer c : customers) {
            CustomerRecoverySummary s = sumMap.get(c.getId());
            BigDecimal paid = filter.asOfDate() != null
                    ? asOfPaidMap.getOrDefault(c.getId(), BigDecimal.ZERO)
                    : (s != null && s.getLatestCollectionAmount() != null ? s.getLatestCollectionAmount() : BigDecimal.ZERO);
            boolean isPaid = paid.compareTo(BigDecimal.ZERO) > 0
                    || (s != null && "paid".equalsIgnoreCase(s.getPaymentStatus()));
            String payLabel = isPaid ? "Paid" : "Unpaid";
            if (!matchesPaymentStatus(filter.paymentStatus(), isPaid)) continue;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", c.getId());
            r.put("customerId", safe(c.getCustomerId()));
            r.put("realid", safe(c.getRealid()));
            r.put("name", customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
            r.put("phone", safe(c.getPrimaryPhoneNo()));
            r.put("region", regionNameOf(c));
            r.put("regionalHead", s != null && StringUtils.hasText(s.getAssignedRegionalHeadName()) ? s.getAssignedRegionalHeadName() : "Unassigned");
            r.put("caller", s != null && StringUtils.hasText(s.getLastCallerName()) ? s.getLastCallerName() : safe(c.getTcName()));
            r.put("bucket1", safe(c.getCdBucket1()));
            r.put("principal", c.getOsPrincipalMonthend() != null ? c.getOsPrincipalMonthend() : BigDecimal.ZERO);
            r.put("paymentStatus", payLabel);
            r.put("collectedAmount", paid);
            r.put("status", s != null && StringUtils.hasText(s.getDispoStatus()) ? s.getDispoStatus()
                    : (s != null && StringUtils.hasText(s.getLatestRecoveryStatus()) ? s.getLatestRecoveryStatus() : "Pending Contact"));
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildPaidUnpaidData(ReportFilter filter) {
        return buildCustomersPreviewData(filter, filter.cdBucket());
    }

    private ReportTable buildPaymentHistoryData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("paymentId", "Payment ID"),
                col("customerId", "Customer ID"),
                col("realid", "Real ID"),
                col("customer", "Customer Name"),
                col("bucket", "CD Bucket"),
                col("region", "Region"),
                col("paymentDate", "Payment Date"),
                col("amountPaid", "Paid Amount"),
                col("paymentType", "Payment Type"),
                col("caller", "Caller Name"),
                col("enrAmount", "ENR"),
                col("mode", "Source / Mode")
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PaymentRecord p : paymentRecordRepository.findAllWithCustomerOrderByDateDesc()) {
            Customer c = p.getCustomer();
            if (!inDateRange(p.getPaymentDate(), filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(c, filter)) continue;
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName() : p.getVerifiedByName();
            if (!matchesCaller(caller, filter.callerName())) continue;
            if ("UNPAID".equalsIgnoreCase(filter.paymentStatus())) continue;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", p.getId());
            r.put("paymentId", p.getId());
            r.put("customerId", safe(c.getCustomerId()));
            r.put("realid", safe(c.getRealid()));
            r.put("customer", customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
            r.put("bucket", safe(c.getCdBucket1()));
            r.put("region", p.getRegion() != null ? p.getRegion().getName() : regionNameOf(c));
            r.put("paymentDate", p.getPaymentDate() != null ? p.getPaymentDate().toString() : "");
            r.put("amountPaid", p.getAmountPaid() != null ? p.getAmountPaid() : BigDecimal.ZERO);
            r.put("paymentType", StringUtils.hasText(p.getPaymentType()) ? p.getPaymentType() : safe(p.getPaymentMode()));
            r.put("caller", safe(caller));
            r.put("enrAmount", p.getEnrAmount() != null ? p.getEnrAmount() : BigDecimal.ZERO);
            r.put("mode", safe(p.getPaymentMode()));
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildPtpHistoryData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("ptpId", "PTP ID"),
                col("customerId", "Customer ID"),
                col("realid", "Real ID"),
                col("customer", "Customer Name"),
                col("bucket", "CD Bucket"),
                col("region", "Region"),
                col("caller", "Caller Name"),
                col("promisedAmount", "Promised Amount"),
                col("paidAmount", "Paid Amount"),
                col("promiseDate", "Promise Date"),
                col("paymentType", "Payment Type"),
                col("status", "Status"),
                col("createdDate", "Created Date")
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PtpRecord p : ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc()) {
            Customer c = p.getCustomer();
            LocalDate createdDay = p.getCreatedDate() != null ? p.getCreatedDate().toLocalDate() : p.getPromiseDate();
            if (filter.asOfDate() != null && createdDay != null && createdDay.isAfter(filter.asOfDate())) continue;
            if (filter.fromDate() != null && p.getPromiseDate() != null && p.getPromiseDate().isBefore(filter.fromDate())) continue;
            if (filter.toDate() != null && p.getPromiseDate() != null && p.getPromiseDate().isAfter(filter.toDate())) continue;
            if (!matchesCustomerScope(c, filter)) continue;
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName() : p.getEmployeeName();
            if (!matchesCaller(caller, filter.callerName())) continue;
            if (StringUtils.hasText(filter.ptpStatus()) && !filter.ptpStatus().equalsIgnoreCase(p.getStatus().name())) continue;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", p.getId());
            r.put("ptpId", p.getId());
            r.put("customerId", safe(c.getCustomerId()));
            r.put("realid", safe(c.getRealid()));
            r.put("customer", customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
            r.put("bucket", safe(c.getCdBucket1()));
            r.put("region", regionNameOf(c));
            r.put("caller", safe(caller));
            r.put("promisedAmount", p.getPromisedAmount() != null ? p.getPromisedAmount() : BigDecimal.ZERO);
            r.put("paidAmount", p.getPaidAmount() != null ? p.getPaidAmount() : BigDecimal.ZERO);
            r.put("promiseDate", p.getPromiseDate() != null ? p.getPromiseDate().toString() : "");
            r.put("paymentType", safe(p.getPaymentType()));
            r.put("status", p.getStatus().name());
            r.put("createdDate", createdDay != null ? createdDay.toString() : "");
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildBptpHistoryData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("bptpId", "BPTP ID"),
                col("ptpId", "Linked PTP ID"),
                col("customerId", "Customer ID"),
                col("realid", "Real ID"),
                col("customer", "Customer Name"),
                col("bucket", "CD Bucket"),
                col("region", "Region"),
                col("caller", "Caller Name"),
                col("promisedAmount", "Promised Amount"),
                col("originalPromiseDate", "Original Promise Date"),
                col("brokenDate", "Broken Date"),
                col("paymentType", "Payment Type"),
                col("reason", "Reason")
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BptpRecord b : bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc()) {
            Customer c = b.getCustomer();
            if (!inDateRange(b.getBrokenDate(), filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(c, filter)) continue;
            String caller = StringUtils.hasText(b.getCallerName()) ? b.getCallerName() : b.getEmployeeName();
            if (!matchesCaller(caller, filter.callerName())) continue;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", b.getId());
            r.put("bptpId", b.getId());
            r.put("ptpId", b.getPtpRecord() != null ? b.getPtpRecord().getId() : null);
            r.put("customerId", safe(c.getCustomerId()));
            r.put("realid", safe(c.getRealid()));
            r.put("customer", customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
            r.put("bucket", safe(c.getCdBucket1()));
            r.put("region", regionNameOf(c));
            r.put("caller", safe(caller));
            r.put("promisedAmount", b.getPromisedAmount() != null ? b.getPromisedAmount() : BigDecimal.ZERO);
            r.put("originalPromiseDate", b.getOriginalPromisedDate() != null ? b.getOriginalPromisedDate().toString() : "");
            r.put("brokenDate", b.getBrokenDate() != null ? b.getBrokenDate().toString() : "");
            r.put("paymentType", safe(b.getPaymentType()));
            r.put("reason", safe(b.getReason()));
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildDailyActivitiesData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("activityId", "Activity ID"),
                col("date", "Contact Date & Time"),
                col("customerId", "Customer ID"),
                col("realid", "Real ID"),
                col("customer", "Customer Name"),
                col("bucket", "CD Bucket"),
                col("region", "Region"),
                col("caller", "Caller / User"),
                col("method", "Method"),
                col("outcome", "Outcome"),
                col("status", "Dispo / Status"),
                col("nextFollowUp", "Next Follow-up"),
                col("remarks", "Remarks")
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DailyActivityLog l : activityLogRepository.findAllWithCustomerOrderByContactDateTimeDesc()) {
            Customer c = l.getCustomer();
            LocalDate contactDay = l.getContactDateTime() != null ? l.getContactDateTime().toLocalDate() : null;
            if (!inDateRange(contactDay, filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(c, filter)) continue;
            if (!matchesCaller(l.getEmployeeName(), filter.callerName())) continue;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", l.getId());
            r.put("activityId", l.getId());
            r.put("date", l.getContactDateTime() != null ? l.getContactDateTime().toString() : "");
            r.put("customerId", safe(c.getCustomerId()));
            r.put("realid", safe(c.getRealid()));
            r.put("customer", customerMapper.buildFullName(c.getFirstName(), c.getLastName()));
            r.put("bucket", safe(c.getCdBucket1()));
            r.put("region", regionNameOf(c));
            r.put("caller", safe(l.getEmployeeName()));
            r.put("method", safe(l.getContactMethod()));
            r.put("outcome", safe(l.getContactOutcome()));
            r.put("status", safe(l.getRecoveryStatus()));
            r.put("nextFollowUp", l.getNextFollowUpDate() != null ? l.getNextFollowUpDate().toString() : "");
            r.put("remarks", safe(l.getRemarks()));
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildCallerPerformanceData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("callerName", "Caller Name"),
                col("allocatedCustomers", "Allocated Accounts"),
                col("activitiesLogged", "Daily Activities"),
                col("paymentsCount", "Payments #"),
                col("collectionsValue", "Collected Value"),
                col("ptpCount", "PTPs #"),
                col("ptpValue", "PTP Promised Value"),
                col("bptpCount", "BPTPs #")
        );

        Map<String, CallerAgg> aggMap = new LinkedHashMap<>();
        List<Customer> customers = findFilteredCustomers(filter, filter.cdBucket());
        Map<Long, CustomerRecoverySummary> sumMap = loadSummaryMap(customers);
        for (Customer c : customers) {
            CustomerRecoverySummary s = sumMap.get(c.getId());
            String caller = s != null && StringUtils.hasText(s.getLastCallerName()) ? s.getLastCallerName().trim()
                    : (StringUtils.hasText(c.getTcName()) ? c.getTcName().trim() : null);
            if (!StringUtils.hasText(caller) || !matchesCaller(caller, filter.callerName())) continue;
            aggMap.computeIfAbsent(caller, CallerAgg::new).allocatedCustomers++;
        }

        for (PaymentRecord p : paymentRecordRepository.findAllWithCustomerOrderByDateDesc()) {
            if (!inDateRange(p.getPaymentDate(), filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(p.getCustomer(), filter)) continue;
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName().trim() : p.getVerifiedByName();
            if (!StringUtils.hasText(caller) || !matchesCaller(caller, filter.callerName())) continue;
            CallerAgg agg = aggMap.computeIfAbsent(caller, CallerAgg::new);
            agg.paymentsCount++;
            if (p.getAmountPaid() != null) agg.collectionsValue = agg.collectionsValue.add(p.getAmountPaid());
        }

        for (PtpRecord p : ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc()) {
            LocalDate day = p.getCreatedDate() != null ? p.getCreatedDate().toLocalDate() : p.getPromiseDate();
            if (!inDateRange(day, filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(p.getCustomer(), filter)) continue;
            String caller = StringUtils.hasText(p.getCallerName()) ? p.getCallerName().trim() : p.getEmployeeName();
            if (!StringUtils.hasText(caller) || !matchesCaller(caller, filter.callerName())) continue;
            CallerAgg agg = aggMap.computeIfAbsent(caller, CallerAgg::new);
            agg.ptpCount++;
            if (p.getPromisedAmount() != null) agg.ptpValue = agg.ptpValue.add(p.getPromisedAmount());
        }

        for (BptpRecord b : bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc()) {
            if (!inDateRange(b.getBrokenDate(), filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(b.getCustomer(), filter)) continue;
            String caller = StringUtils.hasText(b.getCallerName()) ? b.getCallerName().trim() : b.getEmployeeName();
            if (!StringUtils.hasText(caller) || !matchesCaller(caller, filter.callerName())) continue;
            aggMap.computeIfAbsent(caller, CallerAgg::new).bptpCount++;
        }

        for (DailyActivityLog l : activityLogRepository.findAllWithCustomerOrderByContactDateTimeDesc()) {
            LocalDate day = l.getContactDateTime() != null ? l.getContactDateTime().toLocalDate() : null;
            if (!inDateRange(day, filter.fromDate(), filter.toDate(), filter.asOfDate())) continue;
            if (!matchesCustomerScope(l.getCustomer(), filter)) continue;
            String caller = StringUtils.hasText(l.getEmployeeName()) ? l.getEmployeeName().trim() : null;
            if (!StringUtils.hasText(caller) || !matchesCaller(caller, filter.callerName())) continue;
            aggMap.computeIfAbsent(caller, CallerAgg::new).activitiesLogged++;
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (CallerAgg agg : aggMap.values()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", agg.callerName);
            r.put("callerName", agg.callerName);
            r.put("allocatedCustomers", agg.allocatedCustomers);
            r.put("activitiesLogged", agg.activitiesLogged);
            r.put("paymentsCount", agg.paymentsCount);
            r.put("collectionsValue", agg.collectionsValue);
            r.put("ptpCount", agg.ptpCount);
            r.put("ptpValue", agg.ptpValue);
            r.put("bptpCount", agg.bptpCount);
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildRegionPerformanceData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("region", "Region"),
                col("regionalHead", "Regional Head"),
                col("customers", "Total Customers"),
                col("n1", "N1"),
                col("n2", "N2"),
                col("n3", "N3"),
                col("principal", "O/S Principal"),
                col("collectedValue", "Collected Value"),
                col("fulfilledPtps", "Fulfilled PTPs"),
                col("bptps", "Broken PTPs")
        );

        List<Customer> customers = findFilteredCustomers(filter, filter.cdBucket());
        Map<Long, CustomerRecoverySummary> sumMap = loadSummaryMap(customers);
        Map<Long, BigDecimal> paidMap = loadPaidAmountsUpTo(filter.asOfDate(), filter.fromDate(), filter.toDate());
        Set<Long> fulfilledCustomerIds = ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc().stream()
                .filter(p -> p.getStatus() == PtpRecord.PtpStatus.FULFILLED)
                .filter(p -> inDateRange(p.getCreatedDate() != null ? p.getCreatedDate().toLocalDate() : p.getPromiseDate(),
                        filter.fromDate(), filter.toDate(), filter.asOfDate()))
                .map(p -> p.getCustomer().getId())
                .collect(Collectors.toSet());
        Map<Long, Long> bptpByCustomer = bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc().stream()
                .filter(b -> inDateRange(b.getBrokenDate(), filter.fromDate(), filter.toDate(), filter.asOfDate()))
                .collect(Collectors.groupingBy(b -> b.getCustomer().getId(), Collectors.counting()));

        Map<String, List<Customer>> byReg = customers.stream()
                .collect(Collectors.groupingBy(this::regionNameOf, LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<Customer>> entry : byReg.entrySet()) {
            List<Customer> list = entry.getValue();
            String rh = list.stream()
                    .map(c -> sumMap.get(c.getId()))
                    .filter(Objects::nonNull)
                    .map(CustomerRecoverySummary::getAssignedRegionalHeadName)
                    .filter(StringUtils::hasText)
                    .findFirst()
                    .orElse("Unassigned");
            BigDecimal principal = list.stream()
                    .map(c -> c.getOsPrincipalMonthend() != null ? c.getOsPrincipalMonthend() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal collected = list.stream()
                    .map(c -> paidMap.getOrDefault(c.getId(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long fulfilled = list.stream().filter(c -> fulfilledCustomerIds.contains(c.getId())).count();
            long bptps = list.stream().mapToLong(c -> bptpByCustomer.getOrDefault(c.getId(), 0L)).sum();

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", entry.getKey());
            r.put("region", entry.getKey());
            r.put("regionalHead", rh);
            r.put("customers", list.size());
            r.put("n1", list.stream().filter(c -> "N1".equalsIgnoreCase(c.getCdBucket1())).count());
            r.put("n2", list.stream().filter(c -> "N2".equalsIgnoreCase(c.getCdBucket1())).count());
            r.put("n3", list.stream().filter(c -> "N3".equalsIgnoreCase(c.getCdBucket1())).count());
            r.put("principal", principal);
            r.put("collectedValue", collected);
            r.put("fulfilledPtps", fulfilled);
            r.put("bptps", bptps);
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private ReportTable buildOcbcPerformancePreviewData(ReportFilter filter) {
        List<Map<String, String>> cols = List.of(
                col("reportDate", "Report Date"),
                col("callerName", "Caller Name"),
                col("teamLead", "Team Lead"),
                col("state", "State"),
                col("allocationCount", "Alloc #"),
                col("monthTarget", "Month Target"),
                col("mtdCount", "MTD #"),
                col("mtdValue", "MTD Value"),
                col("todayCount", "Today #"),
                col("todayValue", "Today Value"),
                col("ptpStockCount", "PTP Stock #"),
                col("ptpStockValue", "PTP Stock Value"),
                col("rorPercent", "ROR %"),
                col("dataOrigin", "Origin")
        );

        OcbcPerformanceReport target = resolveOcbcReport(filter);
        List<Map<String, Object>> rows = new ArrayList<>();
        if (target != null) {
            for (OcbcPerformanceRow row : target.getRows()) {
                if (!matchesCaller(row.getCallerName(), filter.callerName())) continue;
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("id", row.getId());
                r.put("reportDate", target.getReportDate().toString());
                r.put("callerName", safe(row.getCallerName()));
                r.put("teamLead", safe(row.getTeamLeadName()));
                r.put("state", safe(row.getStateOrRegion()));
                r.put("allocationCount", row.getAllocationCount());
                r.put("monthTarget", row.getMonthTarget());
                r.put("mtdCount", row.getMtdCollectionCount());
                r.put("mtdValue", row.getMtdCollectionValue());
                r.put("todayCount", row.getTodayCollectionCount());
                r.put("todayValue", row.getTodayCollectionValue());
                r.put("ptpStockCount", row.getPtpStockCount());
                r.put("ptpStockValue", row.getPtpStockValue());
                r.put("rorPercent", row.getRorPercent());
                r.put("dataOrigin", safe(row.getDataOrigin()));
                rows.add(r);
            }
        }
        return new ReportTable(cols, rows);
    }

    @SuppressWarnings("unchecked")
    private ReportTable buildDailyTrackerPreviewData(ReportFilter filter) {
        LocalDate targetDate = filter.asOfDate() != null ? filter.asOfDate() : filter.toDate();
        Map<String, Object> tracker = ocbcReportService.getDailyTracker(targetDate, filter.callerName());
        List<String> callers = (List<String>) tracker.get("callers");
        List<Map<String, Object>> entries = (List<Map<String, Object>>) tracker.get("entries");

        List<Map<String, String>> cols = new ArrayList<>();
        cols.add(col("date", "Date"));
        cols.add(col("targetCount", "Target #"));
        cols.add(col("targetValue", "Target Value"));
        cols.add(col("cumTargetCount", "Cum Target #"));
        cols.add(col("cumTargetValue", "Cum Target Value"));
        for (String c : callers) {
            cols.add(col("cnt_" + c, c + " #"));
            cols.add(col("val_" + c, c + " Value"));
        }
        cols.add(col("totalCount", "Total #"));
        cols.add(col("totalValue", "Total Value"));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> e : entries) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", e.get("id"));
            r.put("date", e.get("trackerDate") != null ? e.get("trackerDate").toString() : "Total");
            r.put("targetCount", e.get("targetCount"));
            r.put("targetValue", e.get("targetValue"));
            r.put("cumTargetCount", e.get("cumulativeTargetCount"));
            r.put("cumTargetValue", e.get("cumulativeTargetValue"));
            Map<String, Object> sc = (Map<String, Object>) e.get("sourceCallerCounts");
            Map<String, Object> sv = (Map<String, Object>) e.get("sourceCallerValues");
            for (String c : callers) {
                r.put("cnt_" + c, sc.get(c));
                r.put("val_" + c, sv.get(c));
            }
            r.put("totalCount", e.get("totalCollectionCount"));
            r.put("totalValue", e.get("totalCollectionValue"));
            rows.add(r);
        }
        return new ReportTable(cols, rows);
    }

    private byte[] exportOcbcDailyPerformance(ReportFilter filter) {
        OcbcPerformanceReport target = resolveOcbcReport(filter);
        if (target != null) {
            return ocbcReportService.exportReportExcel(target.getId());
        }
        return buildTabularWorkbook("OCBC Daily Performance", buildOcbcPerformancePreviewData(filter));
    }

    private OcbcPerformanceReport resolveOcbcReport(ReportFilter filter) {
        List<OcbcPerformanceReport> all = ocbcReportRepository.findByIsCurrentTrueOrderByReportDateDescUploadedAtDesc();
        LocalDate cutoff = filter.asOfDate() != null ? filter.asOfDate() : filter.toDate();
        return all.stream()
                .filter(r -> cutoff == null || !r.getReportDate().isAfter(cutoff))
                .filter(r -> !StringUtils.hasText(filter.state()) || (r.getState() != null && r.getState().equalsIgnoreCase(filter.state())))
                .findFirst()
                .orElse(all.isEmpty() ? null : all.get(0));
    }

    private List<Customer> findFilteredCustomers(ReportFilter filter, String bucket) {
        Specification<Customer> spec = CustomerSpecifications.withFiltersAndRegions(
                null, filter.state(), null, bucket, null, null, null, null,
                filter.regionId(), filter.employeeId(), null, null, null, null,
                null, null, null, filter.callerName()
        );
        return customerRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "id")).stream()
                .filter(c -> filter.asOfDate() == null || c.getCreatedAt() == null
                        || !c.getCreatedAt().toLocalDate().isAfter(filter.asOfDate()))
                .toList();
    }

    private Map<Long, CustomerRecoverySummary> loadSummaryMap(List<Customer> customers) {
        List<Long> ids = customers.stream().map(Customer::getId).toList();
        return ids.isEmpty() ? Map.of()
                : summaryRepository.findByCustomerIdIn(ids).stream()
                        .collect(Collectors.toMap(CustomerRecoverySummary::getCustomerId, s -> s));
    }

    private Map<Long, BigDecimal> loadPaidAmountsUpTo(LocalDate asOfDate) {
        return loadPaidAmountsUpTo(asOfDate, null, null);
    }

    private Map<Long, BigDecimal> loadPaidAmountsUpTo(LocalDate asOfDate, LocalDate fromDate, LocalDate toDate) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        for (PaymentRecord p : paymentRecordRepository.findAllWithCustomerOrderByDateDesc()) {
            if (!inDateRange(p.getPaymentDate(), fromDate, toDate, asOfDate)) continue;
            if (p.getAmountPaid() != null) {
                map.merge(p.getCustomer().getId(), p.getAmountPaid(), BigDecimal::add);
            }
        }
        return map;
    }

    private boolean matchesCustomerScope(Customer c, ReportFilter filter) {
        if (c == null) return false;
        if (filter.regionId() != null) {
            if (c.getRegion() == null || !filter.regionId().equals(c.getRegion().getId())) return false;
        }
        if (StringUtils.hasText(filter.cdBucket()) && !filter.cdBucket().equalsIgnoreCase(c.getCdBucket1())) {
            return false;
        }
        if (StringUtils.hasText(filter.state()) && (c.getState() == null || !filter.state().equalsIgnoreCase(c.getState()))) {
            return false;
        }
        return true;
    }

    private boolean matchesCaller(String actual, String filterCaller) {
        if (!StringUtils.hasText(filterCaller)) return true;
        return StringUtils.hasText(actual) && actual.toLowerCase(Locale.ROOT).contains(filterCaller.toLowerCase(Locale.ROOT));
    }

    private boolean matchesPaymentStatus(String paymentStatus, boolean isPaid) {
        if (!StringUtils.hasText(paymentStatus)) return true;
        if ("PAID".equalsIgnoreCase(paymentStatus)) return isPaid;
        if ("UNPAID".equalsIgnoreCase(paymentStatus)) return !isPaid;
        return true;
    }

    private boolean inDateRange(LocalDate candidate, LocalDate fromDate, LocalDate toDate, LocalDate asOfDate) {
        if (asOfDate != null && candidate != null && candidate.isAfter(asOfDate)) return false;
        if (fromDate != null && candidate != null && candidate.isBefore(fromDate)) return false;
        if (toDate != null && candidate != null && candidate.isAfter(toDate)) return false;
        return true;
    }

    private String regionNameOf(Customer c) {
        if (c.getRegion() != null && StringUtils.hasText(c.getRegion().getName())) return c.getRegion().getName();
        return StringUtils.hasText(c.getState()) ? c.getState() : "Unassigned";
    }

    private Map<String, String> col(String key, String label) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        return m;
    }

    private byte[] buildTabularWorkbook(String sheetName, ReportTable table) {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(200);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.setCompressTempFiles(true);
            Sheet sheet = workbook.createSheet(sheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row hr = sheet.createRow(0);
            List<Map<String, String>> cols = table.columns();
            for (int c = 0; c < cols.size(); c++) {
                Cell cell = hr.createCell(c);
                cell.setCellValue(cols.get(c).get("label"));
                cell.setCellStyle(headerStyle);
            }

            List<Map<String, Object>> rows = table.rows();
            for (int i = 0; i < rows.size(); i++) {
                Row row = sheet.createRow(i + 1);
                Map<String, Object> map = rows.get(i);
                for (int c = 0; c < cols.size(); c++) {
                    Object val = map.get(cols.get(c).get("key"));
                    Cell cell = row.createCell(c);
                    if (val instanceof Number n) {
                        cell.setCellValue(n.doubleValue());
                    } else {
                        cell.setCellValue(val != null ? val.toString() : "");
                    }
                }
            }

            workbook.write(out);
            workbook.dispose();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate report Excel.", ex);
        }
    }

    private String safe(String val) {
        return val != null ? val : "";
    }

    private record ReportTable(List<Map<String, String>> columns, List<Map<String, Object>> rows) {}

    private static class CallerAgg {
        final String callerName;
        int allocatedCustomers = 0;
        int activitiesLogged = 0;
        int paymentsCount = 0;
        BigDecimal collectionsValue = BigDecimal.ZERO;
        int ptpCount = 0;
        BigDecimal ptpValue = BigDecimal.ZERO;
        int bptpCount = 0;

        CallerAgg(String callerName) {
            this.callerName = callerName;
        }
    }
}
