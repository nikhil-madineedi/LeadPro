package com.recovery.crm.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.entity.BptpRecord;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerAssignment;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.CustomerSourceData;
import com.recovery.crm.entity.DailyActivityLog;
import com.recovery.crm.entity.DailyCollectionTrackerEntry;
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
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSourceDataRepository;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.repository.DailyCollectionTrackerRepository;
import com.recovery.crm.repository.DailyExcelBatchRepository;
import com.recovery.crm.repository.ImportHistoryRepository;
import com.recovery.crm.repository.OcbcPerformanceReportRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import com.recovery.crm.security.AccessControlService;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DailyExcelService {

    private static final Pattern DISPO_DAY_PATTERN = Pattern.compile("^(\\d{1,2})(?:st|nd|rd|th)?[\\s_\\-]*dispo.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern PARTIAL_DAY_MONTH = Pattern.compile("^(\\d{1,2})[\\-\\s]+([A-Za-z]{3,})$");
    private static final Set<String> ALLOWED_BUCKETS = Set.of("N1", "N2", "N3");

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("M/d/yy"),
            DateTimeFormatter.ofPattern("MM/dd/yy"),
            DateTimeFormatter.ofPattern("d/M/yy"),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH)
    );

    private final DailyExcelBatchRepository batchRepository;
    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerSourceDataRepository sourceDataRepository;
    private final CustomerAssignmentRepository assignmentRepository;
    private final DailyActivityLogRepository activityLogRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final PtpRecordRepository ptpRecordRepository;
    private final BptpRecordRepository bptpRecordRepository;
    private final RegionRepository regionRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final OcbcPerformanceReportRepository ocbcReportRepository;
    private final DailyCollectionTrackerRepository trackerRepository;
    private final AccessControlService accessControlService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDirRoot;

    public DailyExcelService(DailyExcelBatchRepository batchRepository,
                             CustomerRepository customerRepository,
                             CustomerRecoverySummaryRepository summaryRepository,
                             CustomerSourceDataRepository sourceDataRepository,
                             CustomerAssignmentRepository assignmentRepository,
                             DailyActivityLogRepository activityLogRepository,
                             PaymentRecordRepository paymentRecordRepository,
                             PtpRecordRepository ptpRecordRepository,
                             BptpRecordRepository bptpRecordRepository,
                             RegionRepository regionRepository,
                             UserRegionAssignmentRepository userRegionAssignmentRepository,
                             ImportHistoryRepository importHistoryRepository,
                             OcbcPerformanceReportRepository ocbcReportRepository,
                             DailyCollectionTrackerRepository trackerRepository,
                             AccessControlService accessControlService,
                             AuditService auditService,
                             ObjectMapper objectMapper) {
        this.batchRepository = batchRepository;
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.sourceDataRepository = sourceDataRepository;
        this.assignmentRepository = assignmentRepository;
        this.activityLogRepository = activityLogRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.ptpRecordRepository = ptpRecordRepository;
        this.bptpRecordRepository = bptpRecordRepository;
        this.regionRepository = regionRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.ocbcReportRepository = ocbcReportRepository;
        this.trackerRepository = trackerRepository;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> stageDailyExcel(MultipartFile file) {
        return stageDailyExcel(file, null);
    }

    @Transactional
    public Map<String, Object> stageDailyExcel(MultipartFile file, LocalDate reportingDateOverride) {
        accessControlService.assertHead();
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a non-empty .xlsx or .csv daily report file.");
        }
        String fileName = sanitizeFileName(file.getOriginalFilename());
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".xlsx") && !lower.endsWith(".csv")) {
            throw new IllegalArgumentException("Only .xlsx and .csv files are supported.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read uploaded file.");
        }

        Employee head = accessControlService.getCurrentEmployee();
        String storedPath = storeFile(bytes, fileName);
        String fileHash = sha256(bytes);

        DailyExcelBatch prevApprovedSameHash = StringUtils.hasText(fileHash)
                ? batchRepository.findFirstByFileHashAndStatusOrderByUploadedAtDesc(fileHash, "APPROVED").orElse(null)
                : null;
        boolean identicalFile = prevApprovedSameHash != null;

        Map<String, SheetGrid> sheets = new LinkedHashMap<>();
        List<String> sheetNames = new ArrayList<>();
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            if (lower.endsWith(".csv")) {
                SheetGrid csvGrid = parseCsvToGrid(is);
                sheets.put("flat", csvGrid);
                sheetNames.add("CSV");
            } else {
                parseWorkbookSheets(is, sheets, sheetNames);
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unable to parse daily workbook: " + ex.getMessage());
        }

        if (sheets.isEmpty()) {
            throw new IllegalArgumentException("No readable worksheets found in uploaded workbook.");
        }

        // Determine reportingDate (override -> Sheet1 / MIS report date -> today)
        LocalDate reportingDate = reportingDateOverride != null
                ? reportingDateOverride
                : detectReportingDateFromWorkbook(sheets);

        // Pre-index existing customers by realid (PRIMARY), customerId, and unique phone
        Map<String, Customer> dbByRealId = new HashMap<>();
        Map<String, Customer> dbByCustId = new HashMap<>();
        Map<String, List<Customer>> dbByPhone = new HashMap<>();
        for (Customer c : customerRepository.findAll()) {
            if (StringUtils.hasText(c.getRealid())) {
                dbByRealId.putIfAbsent(normId(c.getRealid()), c);
            }
            if (StringUtils.hasText(c.getCustomerId())) {
                dbByCustId.putIfAbsent(normId(c.getCustomerId()), c);
            }
            if (StringUtils.hasText(c.getPrimaryPhoneNo())) {
                dbByPhone.computeIfAbsent(normId(c.getPrimaryPhoneNo()), k -> new ArrayList<>()).add(c);
            }
        }

        // Existing transactions & state for duplicate / change detection
        Map<Long, CustomerRecoverySummary> sumByCustId = new HashMap<>();
        for (CustomerRecoverySummary sum : summaryRepository.findAll()) {
            sumByCustId.put(sum.getCustomerId(), sum);
        }

        Set<String> seenPayments = new HashSet<>();
        Set<String> dbPaymentKeys = new HashSet<>();
        for (PaymentRecord p : paymentRecordRepository.findAllWithCustomerOrderByDateDesc()) {
            String pk = paymentDupKey(normId(p.getCustomer().getRealid()), p.getCustomer().getId(),
                    p.getAmountPaid(), p.getPaymentDate(), p.getPaymentType());
            seenPayments.add(pk);
            dbPaymentKeys.add(pk);
        }

        Set<String> seenActivities = new HashSet<>();
        Set<String> dbActivityKeys = new HashSet<>();
        Map<String, DailyActivityLog> existingActByCustDate = new HashMap<>();
        for (DailyActivityLog a : activityLogRepository.findAllWithCustomerOrderByContactDateTimeDesc()) {
            LocalDate actDay = a.getContactDateTime().toLocalDate();
            String ak = activityDupKey(normId(a.getCustomer().getRealid()), a.getCustomer().getId(),
                    actDay, a.getContactOutcome(), a.getRemarks());
            seenActivities.add(ak);
            dbActivityKeys.add(ak);
            existingActByCustDate.putIfAbsent(a.getCustomer().getId() + "|" + actDay, a);
        }

        Set<String> seenPtps = new HashSet<>();
        Set<String> dbPtpKeys = new HashSet<>();
        Map<Long, List<PtpRecord>> dbPtpsByCustomer = new HashMap<>();
        for (PtpRecord ptp : ptpRecordRepository.findAllWithCustomerOrderByCreatedDateDesc()) {
            dbPtpsByCustomer.computeIfAbsent(ptp.getCustomer().getId(), k -> new ArrayList<>()).add(ptp);
            if (ptp.getStatus() == PtpRecord.PtpStatus.ACTIVE || ptp.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT) {
                String ptk = ptpDupKey(normId(ptp.getCustomer().getRealid()), ptp.getCustomer().getId(),
                        ptp.getPromisedAmount(), ptp.getPromiseDate());
                seenPtps.add(ptk);
                dbPtpKeys.add(ptk);
            }
        }

        Set<String> seenBptps = new HashSet<>();
        Set<String> dbBptpKeys = new HashSet<>();
        for (BptpRecord b : bptpRecordRepository.findAllWithDetailsOrderByBrokenDateDesc()) {
            String bk = bptpDupKey(normId(b.getCustomer().getRealid()), b.getCustomer().getId(),
                    b.getPromisedAmount(), b.getOriginalPromisedDate());
            seenBptps.add(bk);
            dbBptpKeys.add(bk);
        }

        // Also index customers staged for creation in the Master sheet so Payment/PTP/BPTP/Feedback in same workbook link seamlessly
        Map<String, Map<String, Object>> stagedNewByRealId = new HashMap<>();
        Map<String, Map<String, Object>> stagedNewByCustId = new HashMap<>();
        Map<String, List<Map<String, Object>>> stagedNewByPhone = new HashMap<>();
        List<Map<String, Object>> stagedRows = new ArrayList<>();
        List<Map<String, Object>> modifications = new ArrayList<>();

        StagingCounters counters = new StagingCounters();

        // Track workbook-level facts for MIS Formula Reproduction & Reconciliation
        Map<String, CallerAggregate> calcByCaller = new LinkedHashMap<>();
        Map<LocalDate, Map<String, CallerAggregate>> calcTrackerByDateCaller = new LinkedHashMap<>();
        String detailPeriodMonth = detectDetailPeriodMonth(sheets, reportingDate);

        // 1. Process Master (or flat CSV sheet)
        SheetGrid masterGrid = sheets.containsKey("master") ? sheets.get("master") : sheets.get("flat");
        boolean isFlatSingleSheet = sheets.containsKey("flat") && sheets.size() == 1;
        List<String> detectedHeaders = new ArrayList<>();

        if (masterGrid != null && !masterGrid.rows().isEmpty()) {
            List<String> headers = masterGrid.rows().get(0);
            detectedHeaders.addAll(headers);
            int firstCdBucketCol = findFirstCdBucketIndex(headers);

            for (int r = 1; r < masterGrid.rows().size(); r++) {
                List<String> vals = masterGrid.rows().get(r);
                if (isBlankList(vals)) continue;
                counters.totalRows++;

                if (isFlatSingleSheet) {
                    processFlatRow(r + 1, headers, vals, reportingDate,
                            dbByRealId, dbByCustId, dbByPhone, dbPtpsByCustomer,
                            seenPayments, seenActivities, seenPtps, seenBptps,
                            stagedRows, counters);
                    continue;
                }

                Map<String, String> rowMap = mapRowByHeader(headers, vals);
                String realId = firstNonBlank(rowMap, "realid", "real_id");
                String customerId = firstNonBlank(rowMap, "customer_id", "cust_id");
                String phone = firstNonBlank(rowMap, "primary_phone_no", "primary_phone", "mobile_no", "phone");
                String tcName = firstNonBlank(rowMap, "tc_name", "tcname", "caller_name", "caller");
                String state = firstNonBlank(rowMap, "state");
                String city = firstNonBlank(rowMap, "city");
                String statusStr = firstNonBlank(rowMap, "status");
                BigDecimal enr = parseDecOrNull(firstNonBlank(rowMap, "month_start_enr"));
                BigDecimal masterColl = parseDecOrNull(firstNonBlank(rowMap, "coll$", "coll", "coll_amt"));
                LocalDate masterCollDate = parseFlexibleDate(firstNonBlank(rowMap, "date"), reportingDate);

                // First cd_bucket check
                String bucket1 = firstCdBucketCol >= 0 && firstCdBucketCol < vals.size()
                        ? cleanNull(vals.get(firstCdBucketCol)) : firstNonBlank(rowMap, "cd_bucket");
                String bucketUpper = bucket1 != null ? bucket1.trim().toUpperCase(Locale.ROOT) : "";

                String firstName = firstNonBlank(rowMap, "first_name");
                if (StringUtils.hasText(tcName)) {
                    CallerAggregate agg = calcByCaller.computeIfAbsent(normId(tcName), k -> new CallerAggregate(tcName.trim()));
                    agg.allocationCount++;
                    if (enr != null) agg.allocationValue = agg.allocationValue.add(enr);
                    if ("paid".equalsIgnoreCase(safeText(statusStr))) {
                        agg.masterPaidCount++;
                    }
                    if (masterColl != null) {
                        agg.addMasterCollection(masterColl, realId, firstName, masterCollDate);
                        if (masterCollDate != null) {
                            calcTrackerByDateCaller
                                    .computeIfAbsent(masterCollDate, d -> new LinkedHashMap<>())
                                    .computeIfAbsent(normId(tcName), k -> new CallerAggregate(tcName.trim()))
                                    .addPayment(masterColl);
                        }
                    }
                }

                Customer matched = matchExistingCustomer(realId, customerId, phone, dbByRealId, dbByCustId, dbByPhone);
                Map<String, Object> rowOut = new LinkedHashMap<>();
                rowOut.put("sheet", "Master");
                rowOut.put("rowNumber", r + 1);
                rowOut.put("realid", realId);
                rowOut.put("customerId", customerId);
                rowOut.put("phone", phone);
                rowOut.put("callerName", tcName);

                if (matched == null) {
                    if (!ALLOWED_BUCKETS.contains(bucketUpper) || (!StringUtils.hasText(realId) && !StringUtils.hasText(customerId))) {
                        continue; // Skip non-N1/N2/N3 buckets per business rule
                    }
                    String dedupKey = normId(StringUtils.hasText(realId) ? realId : customerId);
                    if (stagedNewByRealId.containsKey(dedupKey) || stagedNewByCustId.containsKey(dedupKey)) {
                        rowOut.put("action", "DUPLICATE_SKIPPED");
                        rowOut.put("status", "SKIPPED");
                        rowOut.put("reason", "Duplicate customer identifier inside Master worksheet.");
                        counters.duplicateSkipped++;
                        stagedRows.add(rowOut);
                        continue;
                    }
                    rowOut.put("action", "CREATE_CUSTOMER");
                    rowOut.put("status", "READY");
                    rowOut.put("cdBucket", bucketUpper);
                    rowOut.put("firstName", firstNonBlank(rowMap, "first_name"));
                    rowOut.put("lastName", firstNonBlank(rowMap, "last_name"));
                    rowOut.put("customerName", joinName(firstNonBlank(rowMap, "first_name"), firstNonBlank(rowMap, "last_name")));
                    rowOut.put("bank", firstNonBlank(rowMap, "bank"));
                    rowOut.put("state", state);
                    rowOut.put("city", city);
                    rowOut.put("regionHint", StringUtils.hasText(state) ? state : city);
                    rowOut.put("email", firstNonBlank(rowMap, "email"));
                    rowOut.put("pincode", firstNonBlank(rowMap, "pincode"));
                    rowOut.put("reportingMonth", firstNonBlank(rowMap, "reporting_month"));
                    rowOut.put("monthTad", firstNonBlank(rowMap, "month_tad"));
                    rowOut.put("monthMad", firstNonBlank(rowMap, "month_mad"));
                    rowOut.put("monthStartEnr", enr);
                    rowOut.put("osPrincipal", firstNonBlank(rowMap, "os_principal_monthend"));
                    rowOut.put("dpdMonthend", firstNonBlank(rowMap, "dpd_monthend"));
                    rowOut.put("occupation", firstNonBlank(rowMap, "occupation"));
                    rowOut.put("paymentStatus", statusStr);
                    rowOut.put("latestCollectionAmount", masterColl);
                    rowOut.put("latestCollectionDate", masterCollDate != null ? masterCollDate.toString() : null);
                    rowOut.put("dispoStatus", firstNonBlank(rowMap, "dispo"));
                    rowOut.put("tracingRequired", firstNonBlank(rowMap, "tracing_required?", "tracing_required"));
                    rowOut.put("tracingAttempted", firstNonBlank(rowMap, "tracing_attempted?", "tracing_attempted"));
                    rowOut.put("tracedStatus", firstNonBlank(rowMap, "tracied?", "traced?", "traced"));
                    rowOut.put("rawHeaders", headers);
                    rowOut.put("rawValues", vals);

                    if (StringUtils.hasText(realId)) stagedNewByRealId.put(normId(realId), rowOut);
                    if (StringUtils.hasText(customerId)) stagedNewByCustId.put(normId(customerId), rowOut);
                    if (StringUtils.hasText(phone)) stagedNewByPhone.computeIfAbsent(normId(phone), k -> new ArrayList<>()).add(rowOut);
                    stagedRows.add(rowOut);
                    counters.newRecordsCreated++;
                    counters.newCount++;
                } else {
                    CustomerRecoverySummary existingSum = sumByCustId.get(matched.getId());
                    String dispoIn = firstNonBlank(rowMap, "dispo");
                    String traceReqIn = firstNonBlank(rowMap, "tracing_required?", "tracing_required");
                    String traceAttIn = firstNonBlank(rowMap, "tracing_attempted?", "tracing_attempted");
                    String tracedIn = firstNonBlank(rowMap, "tracied?", "traced?", "traced");

                    List<Map<String, String>> diffs = computeMasterDiffs(
                            matched, existingSum, statusStr, masterColl, masterCollDate,
                            dispoIn, tcName, traceReqIn, traceAttIn, tracedIn, bucketUpper
                    );

                    if (diffs.isEmpty()) {
                        rowOut.put("action", "UNCHANGED_SKIPPED");
                        rowOut.put("status", "UNCHANGED");
                        rowOut.put("changeType", "UNCHANGED");
                        rowOut.put("matchedCustomerDbId", matched.getId());
                        rowOut.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                        rowOut.put("reason", "All Master fields match existing database values.");
                        counters.unchanged++;
                        if (stagedRows.size() < 2500) stagedRows.add(rowOut);
                    } else {
                        rowOut.put("action", "UPDATE_MASTER_SUMMARY");
                        rowOut.put("status", "READY");
                        rowOut.put("changeType", "MODIFIED");
                        rowOut.put("changes", diffs);
                        rowOut.put("matchedCustomerDbId", matched.getId());
                        rowOut.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                        rowOut.put("paymentStatus", statusStr);
                        rowOut.put("latestCollectionAmount", masterColl);
                        rowOut.put("latestCollectionDate", masterCollDate != null ? masterCollDate.toString() : null);
                        rowOut.put("dispoStatus", dispoIn);
                        rowOut.put("tracingRequired", traceReqIn);
                        rowOut.put("tracingAttempted", traceAttIn);
                        rowOut.put("tracedStatus", tracedIn);
                        stagedRows.add(rowOut);
                        counters.modified++;
                        counters.updatedCustomers++;
                        recordModDiffs(modifications, "Master", r + 1, realId != null ? realId : customerId,
                                asString(rowOut.get("customerName")), diffs);
                    }
                }
            }
        }

        // 2. Process Payment worksheet
        if (sheets.containsKey("payment")) {
            SheetGrid payGrid = sheets.get("payment");
            List<String> headers = payGrid.rows().get(0);
            for (int r = 1; r < payGrid.rows().size(); r++) {
                List<String> vals = payGrid.rows().get(r);
                if (isBlankList(vals)) continue;
                counters.totalRows++;
                Map<String, String> rowMap = mapRowByHeader(headers, vals);

                String realId = firstNonBlank(rowMap, "real_id", "realid");
                String firstName = firstNonBlank(rowMap, "first_name", "firstname");
                String phone = firstNonBlank(rowMap, "mobile_no", "primary_phone_no", "phone");
                LocalDate paidDate = parseFlexibleDate(firstNonBlank(rowMap, "paid_date", "payment_date", "date"), reportingDate);
                BigDecimal paidAmt = parseDecOrNull(firstNonBlank(rowMap, "paid_amount", "amount", "coll$"));
                String payType = firstNonBlank(rowMap, "payment_type", "type");
                String tcName = firstNonBlank(rowMap, "tc_name", "caller_name");
                BigDecimal enrAmt = parseDecOrNull(firstNonBlank(rowMap, "enr"));

                if (paidAmt == null || paidAmt.compareTo(BigDecimal.ZERO) <= 0) {
                    addIssueRow(stagedRows, "Payment", r + 1, realId, firstName, tcName, "INVALID",
                            "Missing or invalid PAID AMOUNT on Payment sheet.", counters);
                    counters.invalidRows++;
                    continue;
                }

                MatchResult match = matchCustomerOrStaged(realId, null, phone,
                        dbByRealId, dbByCustId, dbByPhone, stagedNewByRealId, stagedNewByCustId, stagedNewByPhone);
                if (match.status != MatchStatus.MATCHED) {
                    addIssueRow(stagedRows, "Payment", r + 1, realId, firstName, tcName,
                            match.status == MatchStatus.AMBIGUOUS ? "MANUAL_REVIEW" : "UNMATCHED",
                            match.reason, counters);
                    counters.unmatchedCustomers++;
                    continue;
                }

                LocalDate effDate = paidDate != null ? paidDate : reportingDate;
                String dupKey = paymentDupKey(normId(realId), match.dbId, paidAmt, effDate, payType);
                if (!seenPayments.add(dupKey)) {
                    boolean inDb = dbPaymentKeys.contains(dupKey);
                    addIssueRow(stagedRows, "Payment", r + 1, realId, match.displayName, tcName,
                            inDb ? "UNCHANGED_SKIPPED" : "DUPLICATE_SKIPPED",
                            inDb ? "UNCHANGED" : "SKIPPED",
                            inDb ? "Payment already exists in database (" + paidAmt + " on " + effDate + "); unchanged."
                                 : "Duplicate payment row inside workbook (" + paidAmt + " on " + effDate + "); skipped.",
                            counters);
                    counters.duplicateSkipped++;
                    if (inDb) counters.unchanged++;
                    continue;
                }

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "Payment");
                out.put("rowNumber", r + 1);
                out.put("action", "ADD_PAYMENT");
                out.put("status", "READY");
                out.put("changeType", "NEW");
                out.put("realid", realId);
                out.put("customerName", match.displayName);
                out.put("matchedCustomerDbId", match.dbId);
                out.put("paidAmount", paidAmt);
                out.put("paymentDate", effDate.toString());
                out.put("paymentType", payType);
                out.put("callerName", tcName);
                out.put("enrAmount", enrAmt);
                stagedRows.add(out);
                counters.paymentUpdates++;
                counters.newCount++;
                if (match.dbId != null) counters.updatedCustomers++;
            }
        }

        // 3. Process PTP worksheet
        if (sheets.containsKey("ptp")) {
            SheetGrid ptpGrid = sheets.get("ptp");
            List<String> headers = ptpGrid.rows().get(0);
            for (int r = 1; r < ptpGrid.rows().size(); r++) {
                List<String> vals = ptpGrid.rows().get(r);
                if (isBlankList(vals)) continue;
                counters.totalRows++;
                Map<String, String> rowMap = mapRowByHeader(headers, vals);

                String realId = firstNonBlank(rowMap, "realid", "real_id");
                String firstName = firstNonBlank(rowMap, "firstname", "first_name");
                String phone = firstNonBlank(rowMap, "mobile_no", "primary_phone_no", "phone");
                ResolvedDateAmount resolvedPtp = resolveDateAndAmount(
                        firstNonBlank(rowMap, "ptp_date", "promise_date"),
                        firstNonBlank(rowMap, "amount", "ptp_amount", "promised_amount"),
                        reportingDate);
                LocalDate ptpDate = resolvedPtp.date();
                BigDecimal amount = resolvedPtp.amount();
                String payType = firstNonBlank(rowMap, "payment_type");
                String tcName = firstNonBlank(rowMap, "tc_name", "caller_name");
                BigDecimal enrAmt = parseDecOrNull(firstNonBlank(rowMap, "enr"));

                if (amount == null || ptpDate == null) {
                    addIssueRow(stagedRows, "PTP", r + 1, realId, firstName, tcName, "INVALID",
                            "Missing or invalid PTP DATE / AMOUNT on PTP sheet.", counters);
                    counters.invalidRows++;
                    continue;
                }

                if (StringUtils.hasText(tcName)) {
                    CallerAggregate agg = calcByCaller.computeIfAbsent(normId(tcName), k -> new CallerAggregate(tcName.trim()));
                    agg.addPtp(amount, realId, firstName, ptpDate, resolvedPtp.swapped());
                }

                MatchResult match = matchCustomerOrStaged(realId, null, phone,
                        dbByRealId, dbByCustId, dbByPhone, stagedNewByRealId, stagedNewByCustId, stagedNewByPhone);
                if (match.status != MatchStatus.MATCHED) {
                    addIssueRow(stagedRows, "PTP", r + 1, realId, firstName, tcName,
                            match.status == MatchStatus.AMBIGUOUS ? "MANUAL_REVIEW" : "UNMATCHED",
                            match.reason, counters);
                    counters.unmatchedCustomers++;
                    continue;
                }

                String dupKey = ptpDupKey(normId(realId), match.dbId, amount, ptpDate);
                if (!seenPtps.add(dupKey)) {
                    boolean inDb = dbPtpKeys.contains(dupKey);
                    addIssueRow(stagedRows, "PTP", r + 1, realId, match.displayName, tcName,
                            inDb ? "UNCHANGED_SKIPPED" : "DUPLICATE_SKIPPED",
                            inDb ? "UNCHANGED" : "SKIPPED",
                            inDb ? "Active PTP (" + amount + " on " + ptpDate + ") already in database; unchanged."
                                 : "Duplicate PTP (" + amount + " on " + ptpDate + ") inside workbook; skipped.",
                            counters);
                    counters.duplicateSkipped++;
                    if (inDb) counters.unchanged++;
                    continue;
                }

                List<Map<String, String>> ptpDiffs = new ArrayList<>();
                PtpRecord prevActivePtp = match.dbId != null
                        ? dbPtpsByCustomer.getOrDefault(match.dbId, List.of()).stream()
                                .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                                .findFirst().orElse(null)
                        : null;
                if (prevActivePtp != null) {
                    ptpDiffs.add(diffItem("Active PTP Promise",
                            prevActivePtp.getPromisedAmount() + " (" + prevActivePtp.getPromiseDate() + ")",
                            amount + " (" + ptpDate + ")"));
                    recordModDiffs(modifications, "PTP", r + 1, realId, match.displayName, ptpDiffs);
                    counters.modified++;
                } else {
                    counters.newCount++;
                }

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "PTP");
                out.put("rowNumber", r + 1);
                out.put("action", "ADD_PTP");
                out.put("status", "READY");
                out.put("changeType", prevActivePtp != null ? "MODIFIED" : "NEW");
                if (!ptpDiffs.isEmpty()) out.put("changes", ptpDiffs);
                out.put("realid", realId);
                out.put("customerName", match.displayName);
                out.put("matchedCustomerDbId", match.dbId);
                out.put("ptpAmount", amount);
                out.put("ptpDate", ptpDate.toString());
                out.put("paymentType", payType);
                out.put("callerName", tcName);
                out.put("enrAmount", enrAmt);
                stagedRows.add(out);
                counters.newPtps++;
            }
        }

        // 4. Process BPTP worksheet
        if (sheets.containsKey("bptp")) {
            SheetGrid bptpGrid = sheets.get("bptp");
            List<String> headers = bptpGrid.rows().get(0);
            for (int r = 1; r < bptpGrid.rows().size(); r++) {
                List<String> vals = bptpGrid.rows().get(r);
                if (isBlankList(vals)) continue;
                counters.totalRows++;
                Map<String, String> rowMap = mapRowByHeader(headers, vals);

                String realId = firstNonBlank(rowMap, "realid", "real_id");
                String firstName = firstNonBlank(rowMap, "firstname", "first_name");
                String phone = firstNonBlank(rowMap, "mobile_no", "primary_phone_no", "phone");
                ResolvedDateAmount resolvedBptp = resolveDateAndAmount(
                        firstNonBlank(rowMap, "ptp_date", "original_ptp_date"),
                        firstNonBlank(rowMap, "amount", "promised_amount"),
                        reportingDate);
                LocalDate origPtpDate = resolvedBptp.date();
                BigDecimal amount = resolvedBptp.amount();
                String payType = firstNonBlank(rowMap, "payment_type");
                String tcName = firstNonBlank(rowMap, "tc_name", "caller_name");
                BigDecimal enrAmt = parseDecOrNull(firstNonBlank(rowMap, "enr"));

                if (amount == null || origPtpDate == null) {
                    addIssueRow(stagedRows, "BPTP", r + 1, realId, firstName, tcName, "INVALID",
                            "Missing original PTP DATE / AMOUNT on BPTP sheet.", counters);
                    counters.invalidRows++;
                    continue;
                }

                MatchResult match = matchCustomerOrStaged(realId, null, phone,
                        dbByRealId, dbByCustId, dbByPhone, stagedNewByRealId, stagedNewByCustId, stagedNewByPhone);
                if (match.status != MatchStatus.MATCHED) {
                    addIssueRow(stagedRows, "BPTP", r + 1, realId, firstName, tcName,
                            match.status == MatchStatus.AMBIGUOUS ? "MANUAL_REVIEW" : "UNMATCHED",
                            match.reason, counters);
                    counters.unmatchedCustomers++;
                    continue;
                }

                String dupKey = bptpDupKey(normId(realId), match.dbId, amount, origPtpDate);
                if (!seenBptps.add(dupKey)) {
                    boolean inDb = dbBptpKeys.contains(dupKey);
                    addIssueRow(stagedRows, "BPTP", r + 1, realId, match.displayName, tcName,
                            inDb ? "UNCHANGED_SKIPPED" : "DUPLICATE_SKIPPED",
                            inDb ? "UNCHANGED" : "SKIPPED",
                            inDb ? "BPTP (" + amount + " for PTP " + origPtpDate + ") already in database; unchanged."
                                 : "Duplicate BPTP (" + amount + " for PTP " + origPtpDate + ") inside workbook; skipped.",
                            counters);
                    counters.duplicateSkipped++;
                    if (inDb) counters.unchanged++;
                    continue;
                }

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "BPTP");
                out.put("rowNumber", r + 1);
                out.put("action", "ADD_BPTP");
                out.put("status", "READY");
                out.put("changeType", "NEW");
                out.put("realid", realId);
                out.put("customerName", match.displayName);
                out.put("matchedCustomerDbId", match.dbId);
                out.put("promisedAmount", amount);
                out.put("originalPromisedDate", origPtpDate.toString());
                out.put("brokenDate", reportingDate.toString());
                out.put("paymentType", payType);
                out.put("callerName", tcName);
                out.put("enrAmount", enrAmt);
                stagedRows.add(out);
                counters.newBptps++;
                counters.newCount++;
            }
        }

        // 5. Process Feedback worksheet (date-specific dispositions + remarks)
        if (sheets.containsKey("feedback")) {
            SheetGrid fbGrid = sheets.get("feedback");
            List<String> headers = fbGrid.rows().get(0);
            int realIdCol = findHeaderCol(headers, "real_id", "realid");
            int tcCol = findHeaderCol(headers, "tc_name", "caller_name");
            int remarksCol = findHeaderCol(headers, "remarks", "comments");
            Map<Integer, LocalDate> dispoDateCols = new LinkedHashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                String h = headers.get(c);
                if (!StringUtils.hasText(h)) continue;
                Matcher m = DISPO_DAY_PATTERN.matcher(h.trim());
                if (m.matches()) {
                    int day = Integer.parseInt(m.group(1));
                    if (day >= 1 && day <= 31) {
                        int maxDay = reportingDate.lengthOfMonth();
                        dispoDateCols.put(c, reportingDate.withDayOfMonth(Math.min(day, maxDay)));
                    }
                }
            }

            for (int r = 1; r < fbGrid.rows().size(); r++) {
                List<String> vals = fbGrid.rows().get(r);
                if (isBlankList(vals)) continue;
                counters.totalRows++;

                String realId = realIdCol >= 0 && realIdCol < vals.size() ? cleanNull(vals.get(realIdCol)) : null;
                String tcName = tcCol >= 0 && tcCol < vals.size() ? cleanNull(vals.get(tcCol)) : null;
                String remarks = remarksCol >= 0 && remarksCol < vals.size() ? cleanNull(vals.get(remarksCol)) : null;

                MatchResult match = matchCustomerOrStaged(realId, null, null,
                        dbByRealId, dbByCustId, dbByPhone, stagedNewByRealId, stagedNewByCustId, stagedNewByPhone);
                if (match.status != MatchStatus.MATCHED) {
                    addIssueRow(stagedRows, "Feedback", r + 1, realId, null, tcName, "UNMATCHED",
                            match.reason, counters);
                    counters.unmatchedCustomers++;
                    continue;
                }

                for (Map.Entry<Integer, LocalDate> entry : dispoDateCols.entrySet()) {
                    int col = entry.getKey();
                    LocalDate actDate = entry.getValue();
                    String outcome = col < vals.size() ? cleanNull(vals.get(col)) : null;
                    if (!StringUtils.hasText(outcome)) continue;

                    String dupKey = activityDupKey(normId(realId), match.dbId, actDate, outcome, remarks);
                    if (!seenActivities.add(dupKey)) {
                        counters.duplicateSkipped++;
                        if (dbActivityKeys.contains(dupKey)) counters.unchanged++;
                        continue;
                    }

                    DailyActivityLog existingAct = match.dbId != null
                            ? existingActByCustDate.get(match.dbId + "|" + actDate)
                            : null;

                    if (existingAct != null) {
                        List<Map<String, String>> actDiffs = new ArrayList<>();
                        if (!safeText(existingAct.getContactOutcome()).equalsIgnoreCase(outcome.trim())) {
                            actDiffs.add(diffItem("Feedback Dispo (" + actDate + ")", existingAct.getContactOutcome(), outcome));
                        }
                        if (StringUtils.hasText(remarks) && !safeText(existingAct.getRemarks()).equalsIgnoreCase(remarks.trim())) {
                            actDiffs.add(diffItem("Feedback Remarks", existingAct.getRemarks(), remarks));
                        }
                        if (actDiffs.isEmpty()) {
                            counters.unchanged++;
                            continue;
                        }
                        Map<String, Object> out = new LinkedHashMap<>();
                        out.put("sheet", "Feedback");
                        out.put("rowNumber", r + 1);
                        out.put("action", "UPDATE_ACTIVITY");
                        out.put("status", "READY");
                        out.put("changeType", "MODIFIED");
                        out.put("changes", actDiffs);
                        out.put("existingActivityId", existingAct.getId());
                        out.put("realid", realId);
                        out.put("customerName", match.displayName);
                        out.put("matchedCustomerDbId", match.dbId);
                        out.put("callerName", tcName);
                        out.put("contactDate", actDate.toString());
                        out.put("contactMethod", "Phone Call");
                        out.put("contactOutcome", outcome);
                        out.put("recoveryStatus", inferRecoveryStatus(outcome));
                        out.put("remarks", remarks);
                        stagedRows.add(out);
                        counters.modified++;
                        counters.updatedCustomers++;
                        recordModDiffs(modifications, "Feedback", r + 1, realId, match.displayName, actDiffs);
                    } else {
                        Map<String, Object> out = new LinkedHashMap<>();
                        out.put("sheet", "Feedback");
                        out.put("rowNumber", r + 1);
                        out.put("action", "ADD_ACTIVITY");
                        out.put("status", "READY");
                        out.put("changeType", "NEW");
                        out.put("realid", realId);
                        out.put("customerName", match.displayName);
                        out.put("matchedCustomerDbId", match.dbId);
                        out.put("callerName", tcName);
                        out.put("contactDate", actDate.toString());
                        out.put("contactMethod", "Phone Call");
                        out.put("contactOutcome", outcome);
                        out.put("recoveryStatus", inferRecoveryStatus(outcome));
                        out.put("remarks", remarks);
                        stagedRows.add(out);
                        counters.newActivities++;
                        counters.newCount++;
                    }
                }
            }
        }

        // 6. Parse & Reconcile OCBC NPA Daily Performance (Report A) and Daily Collection Tracker (Report B)
        List<Map<String, Object>> discrepancies = new ArrayList<>();
        List<Map<String, Object>> ocbcBlocks = extractOcbcPerformanceBlocks(sheets, reportingDate, detailPeriodMonth, calcByCaller, discrepancies);
        List<Map<String, Object>> trackerRows = extractDailyTrackerRows(sheets.get("mis"), reportingDate, calcTrackerByDateCaller, discrepancies);

        // Compare Report A & Report B against existing persisted reports for change detection
        List<Map<String, Object>> reportChanges = detectOcbcReportChanges(ocbcBlocks, modifications, counters);
        List<Map<String, Object>> trackerChanges = detectTrackerChanges(trackerRows, modifications, counters);

        Map<String, Object> changeSummary = new LinkedHashMap<>();
        changeSummary.put("identicalFile", identicalFile);
        changeSummary.put("previousBatchId", prevApprovedSameHash != null ? prevApprovedSameHash.getId() : null);
        changeSummary.put("previousUploadedAt", prevApprovedSameHash != null ? prevApprovedSameHash.getUploadedAt() : null);
        changeSummary.put("newCount", counters.newCount);
        changeSummary.put("modifiedCount", counters.modified);
        changeSummary.put("unchangedCount", counters.unchanged);
        changeSummary.put("duplicateCount", counters.duplicateSkipped);
        changeSummary.put("unmatchedCount", counters.unmatchedCustomers);
        changeSummary.put("invalidCount", counters.invalidRows);
        changeSummary.put("reportChanges", reportChanges);
        changeSummary.put("trackerChanges", trackerChanges);
        changeSummary.put("modifications", modifications);

        DailyExcelBatch batch = new DailyExcelBatch();
        batch.setOriginalFileName(fileName);
        batch.setStoredFilePath(storedPath);
        batch.setFileHash(fileHash);
        batch.setUploadedBy(head.getFullName());
        batch.setReportingDate(reportingDate);
        batch.setStatus("PENDING_APPROVAL");
        batch.setTotalRowsProcessed(counters.totalRows);
        batch.setUpdatedCustomersCount(counters.updatedCustomers);
        batch.setNewRecordsCreatedCount(counters.newRecordsCreated);
        batch.setPaymentUpdatesCount(counters.paymentUpdates);
        batch.setNewPtpsCount(counters.newPtps);
        batch.setNewActivitiesCount(counters.newActivities);
        batch.setNewBptpsCount(counters.newBptps);
        batch.setDuplicateRecordsSkippedCount(counters.duplicateSkipped);
        batch.setUnmatchedCustomersCount(counters.unmatchedCustomers);
        batch.setInvalidRowsCount(counters.invalidRows);
        batch.setManualReviewCount(counters.manualReview);
        batch.setUnchangedCount(counters.unchanged);
        batch.setModifiedCount(counters.modified);
        batch.setIdenticalFile(identicalFile);
        batch.setHasDiscrepancies(!discrepancies.isEmpty());
        batch.setSheetsDetectedJson(toJson(sheetNames));
        batch.setDetectedHeadersJson(toJson(detectedHeaders));
        batch.setReconciliationJson(toJson(discrepancies));
        batch.setChangeSummaryJson(toJson(changeSummary));
        batch.setOcbcPreviewJson(toJson(ocbcBlocks));
        batch.setDailyTrackerJson(toJson(trackerRows));
        batch.setStagedRowsJson(toJson(stagedRows));
        batch = batchRepository.save(batch);

        auditService.record(head, "STAGE_DAILY_EXCEL", "DailyExcelBatch", batch.getId(),
                String.format("Staged '%s' (%s): new=%d, modified=%d, unchanged=%d, dup=%d, unmatched=%d, identicalFile=%s",
                        fileName, reportingDate, counters.newCount, counters.modified,
                        counters.unchanged, counters.duplicateSkipped, counters.unmatchedCustomers, identicalFile));

        return toBatchDto(batch, true);
    }

    @Transactional
    public Map<String, Object> approveBatch(Long batchId) {
        accessControlService.assertHead();
        Employee head = accessControlService.getCurrentEmployee();
        DailyExcelBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily Excel batch not found with ID: " + batchId));

        if (!"PENDING_APPROVAL".equalsIgnoreCase(batch.getStatus())) {
            throw new IllegalArgumentException("Batch #" + batchId + " has already been " + batch.getStatus() + ".");
        }
        if (batch.isIdenticalFile()) {
            throw new IllegalArgumentException("This workbook is identical to an already-approved upload and contains no new or modified data.");
        }

        List<Map<String, Object>> stagedRows = parseJsonListMap(batch.getStagedRowsJson());
        Map<String, Region> regionCache = new HashMap<>();
        regionRepository.findAll().forEach(r -> regionCache.put(r.getName().trim().toLowerCase(Locale.ROOT), r));

        Long importHistoryId = null;
        if (batch.getNewRecordsCreatedCount() > 0) {
            ImportHistory ih = new ImportHistory();
            ih.setOriginalFileName(batch.getOriginalFileName());
            ih.setStoredFilePath(batch.getStoredFilePath());
            ih.setUploadedByUser(head);
            ih.setUploadedBy(head.getFullName());
            ih.setUploadDate(LocalDateTime.now());
            ih.setTotalRecords(batch.getTotalRowsProcessed());
            ih.setSuccessfulRecords(batch.getNewRecordsCreatedCount());
            ih.setExcludedRecords(0);
            ih.setFailedRecords(batch.getInvalidRowsCount());
            ih.setAutoAssignedRecords(0);
            ih.setFlaggedRecords(0);
            ih.setDuplicateSkippedRecords(batch.getDuplicateRecordsSkippedCount());
            ih.setTotalColumns(Math.max(1, parseStringList(batch.getDetectedHeadersJson()).size()));
            ih.setN1Count(0);
            ih.setN2Count(0);
            ih.setN3Count(0);
            ih.setImportStatus("COMPLETED");
            ih.setOriginalHeadersJson(batch.getDetectedHeadersJson());
            ih = importHistoryRepository.save(ih);
            importHistoryId = ih.getId();
        }

        LocalDateTime now = LocalDateTime.now();
        Map<String, Customer> runtimeByRealId = new HashMap<>();
        for (Customer c : customerRepository.findAll()) {
            if (StringUtils.hasText(c.getRealid())) runtimeByRealId.putIfAbsent(normId(c.getRealid()), c);
        }

        // Pass 1: CREATE_CUSTOMER and UPDATE_MASTER_SUMMARY
        for (Map<String, Object> row : stagedRows) {
            String action = asString(row.get("action"));
            if ("CREATE_CUSTOMER".equals(action)) {
                Customer c = new Customer();
                c.setImportId(importHistoryId != null ? importHistoryId : 0L);
                c.setRowNumber(row.get("rowNumber") != null ? ((Number) row.get("rowNumber")).intValue() : null);
                c.setRealid(asString(row.get("realid")));
                c.setCustomerId(asString(row.get("customerId")));
                c.setFirstName(asString(row.get("firstName")));
                c.setLastName(asString(row.get("lastName")));
                c.setPrimaryPhoneNo(asString(row.get("phone")));
                c.setBank(asString(row.get("bank")));
                c.setState(asString(row.get("state")));
                c.setCity(asString(row.get("city")));
                c.setEmail(asString(row.get("email")));
                c.setPincode(asString(row.get("pincode")));
                c.setReportingMonth(asString(row.get("reportingMonth")));
                c.setCdBucket1(asString(row.get("cdBucket")));
                c.setTcName(asString(row.get("callerName")));
                c.setMonthTad(parseDecOrNull(asString(row.get("monthTad"))));
                c.setMonthMad(parseDecOrNull(asString(row.get("monthMad"))));
                c.setMonthStartEnr(parseDecOrNull(asString(row.get("monthStartEnr"))));
                c.setOsPrincipalMonthend(parseDecOrNull(asString(row.get("osPrincipal"))));
                c.setOccupation(asString(row.get("occupation")));
                if (row.get("rawValues") != null) {
                    c.setRawRowJson(toJson(row.get("rawValues")));
                }
                Region resolved = resolveRegion(asString(row.get("regionHint")), asString(row.get("city")), asString(row.get("state")), regionCache);
                c.setRegion(resolved);
                c = customerRepository.save(c);
                if (StringUtils.hasText(c.getRealid())) runtimeByRealId.putIfAbsent(normId(c.getRealid()), c);

                CustomerSourceData src = new CustomerSourceData();
                src.setCustomer(c);
                if (importHistoryId != null) {
                    src.setImportHistory(importHistoryRepository.getReferenceById(importHistoryId));
                }
                src.setHeadersJson(toJson(row.get("rawHeaders")));
                src.setRowValuesJson(c.getRawRowJson() != null ? c.getRawRowJson() : "[]");
                sourceDataRepository.save(src);

                CustomerRecoverySummary sum = new CustomerRecoverySummary();
                sum.setCustomer(c);
                sum.setRegion(resolved);
                applyMasterSummaryFields(sum, row);
                autoAssignRegionalHead(c, resolved, sum, head, now);
                summaryRepository.save(sum);
            } else if ("UPDATE_MASTER_SUMMARY".equals(action)) {
                Customer customer = resolveTargetCustomer(row, runtimeByRealId);
                if (customer == null) continue;
                final Customer custRef = customer;
                CustomerRecoverySummary sum = summaryRepository.findById(custRef.getId()).orElseGet(() -> {
                    CustomerRecoverySummary s = new CustomerRecoverySummary();
                    s.setCustomer(custRef);
                    s.setRegion(custRef.getRegion());
                    s.setLatestRecoveryStatus("Pending Contact");
                    return s;
                });
                applyMasterSummaryFields(sum, row);
                if (sum.getAssignedRegionalHead() == null && custRef.getRegion() != null) {
                    autoAssignRegionalHead(custRef, custRef.getRegion(), sum, head, now);
                }
                summaryRepository.save(sum);
                if (row.get("changes") instanceof List<?> diffs && !diffs.isEmpty()) {
                    auditService.record(head, "MODIFY_CUSTOMER_FROM_DAILY_EXCEL", "Customer", custRef.getId(),
                            "Batch #" + batch.getId() + " modified Master fields: " + toJson(diffs));
                }
            }
        }

        // Pass 2: PTP, Payment, BPTP, Activity
        for (Map<String, Object> row : stagedRows) {
            String action = asString(row.get("action"));
            if ("ADD_PTP".equals(action)) {
                Customer customer = resolveTargetCustomer(row, runtimeByRealId);
                if (customer == null) continue;
                BigDecimal amt = parseDecOrNull(asString(row.get("ptpAmount")));
                LocalDate pDate = parseLocalDate(asString(row.get("ptpDate")));
                if (amt == null || pDate == null) continue;

                String caller = asString(row.get("callerName"));
                List<PtpRecord> existingPtps = ptpRecordRepository.findByCustomerIdOrderByCreatedDateDesc(customer.getId());
                PtpRecord prevActive = existingPtps.stream()
                        .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE)
                        .findFirst().orElse(null);

                PtpRecord ptp = new PtpRecord();
                ptp.setCustomer(customer);
                ptp.setRegion(customer.getRegion());
                ptp.setEmployee(head);
                ptp.setEmployeeName(StringUtils.hasText(caller) ? caller : head.getFullName());
                ptp.setCallerName(caller);
                ptp.setPaymentType(asString(row.get("paymentType")));
                ptp.setEnrAmount(parseDecOrNull(asString(row.get("enrAmount"))));
                ptp.setPromisedAmount(amt);
                ptp.setPaidAmount(BigDecimal.ZERO);
                ptp.setPromiseDate(pDate);
                ptp.setPromiseRemarks("Daily Excel batch #" + batch.getId());
                ptp.setStatus(PtpRecord.PtpStatus.ACTIVE);
                if (prevActive != null) {
                    prevActive.setStatus(PtpRecord.PtpStatus.REVISED);
                    ptpRecordRepository.save(prevActive);
                    ptp.setOriginalPtp(prevActive);
                }
                ptpRecordRepository.save(ptp);

                summaryRepository.findById(customer.getId()).ifPresent(s -> {
                    if (s.getNextFollowUpDate() == null) s.setNextFollowUpDate(pDate);
                    if (StringUtils.hasText(caller)) s.setLastCallerName(caller);
                    if (!"Paid".equalsIgnoreCase(s.getPaymentStatus())) s.setLatestRecoveryStatus("Payment Committed");
                    summaryRepository.save(s);
                });
            }
        }

        for (Map<String, Object> row : stagedRows) {
            String action = asString(row.get("action"));
            if ("ADD_PAYMENT".equals(action)) {
                Customer customer = resolveTargetCustomer(row, runtimeByRealId);
                if (customer == null) continue;
                BigDecimal paidAmt = parseDecOrNull(asString(row.get("paidAmount")));
                LocalDate pDate = parseLocalDate(asString(row.get("paymentDate")));
                if (paidAmt == null) continue;

                String caller = asString(row.get("callerName"));
                PtpRecord activePtp = ptpRecordRepository.findByCustomerIdOrderByCreatedDateDesc(customer.getId()).stream()
                        .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                        .findFirst().orElse(null);

                PaymentRecord pay = new PaymentRecord();
                pay.setCustomer(customer);
                pay.setRegion(customer.getRegion());
                pay.setPtpRecord(activePtp);
                pay.setAmountPaid(paidAmt);
                pay.setPaymentDate(pDate != null ? pDate : LocalDate.now());
                pay.setPaymentType(asString(row.get("paymentType")));
                pay.setPaymentMode(nonBlankOrDefault(asString(row.get("paymentType")), "Daily Excel"));
                pay.setCallerName(caller);
                pay.setEnrAmount(parseDecOrNull(asString(row.get("enrAmount"))));
                pay.setVerifiedById(head.getId());
                pay.setVerifiedByName(StringUtils.hasText(caller) ? caller : head.getFullName());
                pay.setRemarks("Daily Excel batch #" + batch.getId());
                paymentRecordRepository.save(pay);

                if (activePtp != null) {
                    BigDecimal totalPaid = (activePtp.getPaidAmount() != null ? activePtp.getPaidAmount() : BigDecimal.ZERO).add(paidAmt);
                    activePtp.setPaidAmount(totalPaid);
                    activePtp.setStatus(totalPaid.compareTo(activePtp.getPromisedAmount()) >= 0
                            ? PtpRecord.PtpStatus.FULFILLED : PtpRecord.PtpStatus.PARTIAL_PAYMENT);
                    ptpRecordRepository.save(activePtp);
                }

                summaryRepository.findById(customer.getId()).ifPresent(s -> {
                    s.setPaymentStatus("Paid");
                    s.setLatestCollectionAmount(paidAmt);
                    s.setLatestCollectionDate(pay.getPaymentDate());
                    s.setLatestRecoveryStatus("Payment Made");
                    if (StringUtils.hasText(caller)) s.setLastCallerName(caller);
                    summaryRepository.save(s);
                });
            } else if ("ADD_BPTP".equals(action)) {
                Customer customer = resolveTargetCustomer(row, runtimeByRealId);
                if (customer == null) continue;
                BigDecimal amt = parseDecOrNull(asString(row.get("promisedAmount")));
                LocalDate origDate = parseLocalDate(asString(row.get("originalPromisedDate")));
                LocalDate brokenDt = parseLocalDate(asString(row.get("brokenDate")));
                String caller = asString(row.get("callerName"));
                if (amt == null || origDate == null) continue;

                List<PtpRecord> custPtps = ptpRecordRepository.findByCustomerIdOrderByCreatedDateDesc(customer.getId());
                PtpRecord linkedPtp = custPtps.stream()
                        .filter(p -> origDate.equals(p.getPromiseDate())
                                && p.getPromisedAmount().compareTo(amt) == 0
                                && bptpRecordRepository.findFirstByPtpRecordId(p.getId()).isEmpty())
                        .findFirst()
                        .orElse(null);

                if (linkedPtp == null) {
                    linkedPtp = custPtps.stream()
                            .filter(p -> (p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                                    && bptpRecordRepository.findFirstByPtpRecordId(p.getId()).isEmpty())
                            .findFirst().orElse(null);
                }

                if (linkedPtp == null) {
                    // Create preserved linked broken PTP record matching BPTP worksheet's original promise date & amount
                    linkedPtp = new PtpRecord();
                    linkedPtp.setCustomer(customer);
                    linkedPtp.setRegion(customer.getRegion());
                    linkedPtp.setEmployee(head);
                    linkedPtp.setEmployeeName(StringUtils.hasText(caller) ? caller : head.getFullName());
                    linkedPtp.setCallerName(caller);
                    linkedPtp.setPaymentType(asString(row.get("paymentType")));
                    linkedPtp.setEnrAmount(parseDecOrNull(asString(row.get("enrAmount"))));
                    linkedPtp.setPromisedAmount(amt);
                    linkedPtp.setPaidAmount(BigDecimal.ZERO);
                    linkedPtp.setPromiseDate(origDate);
                    linkedPtp.setPromiseRemarks("Linked promise from BPTP worksheet (Batch #" + batch.getId() + ")");
                }
                linkedPtp.setStatus(PtpRecord.PtpStatus.BROKEN);
                linkedPtp = ptpRecordRepository.save(linkedPtp);

                if (bptpRecordRepository.findFirstByPtpRecordId(linkedPtp.getId()).isEmpty()) {
                    BptpRecord bptp = new BptpRecord();
                    bptp.setCustomer(customer);
                    bptp.setPtpRecord(linkedPtp);
                    bptp.setRegion(customer.getRegion());
                    bptp.setEmployee(head);
                    bptp.setEmployeeName(StringUtils.hasText(caller) ? caller : head.getFullName());
                    bptp.setCallerName(caller);
                    bptp.setPaymentType(asString(row.get("paymentType")));
                    bptp.setEnrAmount(parseDecOrNull(asString(row.get("enrAmount"))));
                    bptp.setPromisedAmount(amt);
                    bptp.setOriginalPromisedDate(origDate);
                    bptp.setBrokenDate(brokenDt != null ? brokenDt : batch.getReportingDate());
                    bptp.setReason("Broken PTP from Daily Regional BPTP sheet (" + nonBlankOrDefault(asString(row.get("paymentType")), "BPTP") + ")");
                    bptp.setRemarks("Daily Excel batch #" + batch.getId());
                    bptpRecordRepository.save(bptp);
                }
            } else if ("ADD_ACTIVITY".equals(action)) {
                Customer customer = resolveTargetCustomer(row, runtimeByRealId);
                if (customer == null) continue;
                String caller = asString(row.get("callerName"));
                LocalDate actDt = parseLocalDate(asString(row.get("contactDate")));

                DailyActivityLog log = new DailyActivityLog();
                log.setCustomer(customer);
                log.setEmployee(head);
                log.setRegion(customer.getRegion());
                log.setEmployeeName(StringUtils.hasText(caller) ? caller : head.getFullName());
                log.setContactDateTime((actDt != null ? actDt : LocalDate.now()).atTime(10, 0));
                log.setContactMethod(nonBlankOrDefault(asString(row.get("contactMethod")), "Phone Call"));
                log.setContactOutcome(nonBlankOrDefault(asString(row.get("contactOutcome")), "Contacted"));
                log.setRecoveryStatus(nonBlankOrDefault(asString(row.get("recoveryStatus")), "Follow-up Required"));
                log.setRemarks(asString(row.get("remarks")));
                LocalDate fuDate = parseLocalDate(asString(row.get("nextFollowUpDate")));
                log.setNextFollowUpDate(fuDate);
                activityLogRepository.save(log);

                summaryRepository.findById(customer.getId()).ifPresent(s -> {
                    if (s.getLastContactedAt() == null || log.getContactDateTime().isAfter(s.getLastContactedAt())) {
                        s.setLastContactedAt(log.getContactDateTime());
                        if (!"Paid".equalsIgnoreCase(s.getPaymentStatus())) {
                            s.setLatestRecoveryStatus(log.getRecoveryStatus());
                        }
                    }
                    if (fuDate != null) s.setNextFollowUpDate(fuDate);
                    if (StringUtils.hasText(caller)) s.setLastCallerName(caller);
                    summaryRepository.save(s);
                });
            } else if ("UPDATE_ACTIVITY".equals(action)) {
                Long existingActId = row.get("existingActivityId") != null
                        ? Long.valueOf(row.get("existingActivityId").toString()) : null;
                if (existingActId != null) {
                    final Long effBatchId = batch.getId();
                    activityLogRepository.findById(existingActId).ifPresent(prevLog -> {
                        String oldOutcome = prevLog.getContactOutcome();
                        String oldRemarks = prevLog.getRemarks();
                        String newOutcome = nonBlankOrDefault(asString(row.get("contactOutcome")), oldOutcome);
                        String newRemarks = StringUtils.hasText(asString(row.get("remarks"))) ? asString(row.get("remarks")) : oldRemarks;
                        prevLog.setContactOutcome(newOutcome);
                        prevLog.setRecoveryStatus(nonBlankOrDefault(asString(row.get("recoveryStatus")), prevLog.getRecoveryStatus()));
                        prevLog.setRemarks(newRemarks);
                        activityLogRepository.save(prevLog);
                        auditService.record(head, "MODIFY_DAILY_ACTIVITY", "DailyActivityLog", prevLog.getId(),
                                String.format("Batch #%d corrected activity (%s): outcome '%s' -> '%s', remarks '%s' -> '%s'",
                                        effBatchId, row.get("contactDate"), oldOutcome, newOutcome,
                                        safeText(oldRemarks), safeText(newRemarks)));
                    });
                }
            }
        }

        // Automatically generate and persist Report A (OCBC NPA Daily Performance) & Report B (Daily Collection Tracker)
        persistGeneratedOcbcAndTrackerReports(batch, head);

        batch.setStatus("APPROVED");
        batch.setReviewedBy(head.getFullName());
        batch.setReviewedAt(now);
        batch = batchRepository.save(batch);

        auditService.record(head, "APPROVE_DAILY_EXCEL", "DailyExcelBatch", batch.getId(),
                "Approved Daily Excel batch '" + batch.getOriginalFileName() + "' & auto-generated OCBC + Tracker reports.");

        return toBatchDto(batch, true);
    }

    @Transactional
    public Map<String, Object> rejectBatch(Long batchId) {
        accessControlService.assertHead();
        Employee head = accessControlService.getCurrentEmployee();
        DailyExcelBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily Excel batch not found with ID: " + batchId));
        if (!"PENDING_APPROVAL".equalsIgnoreCase(batch.getStatus())) {
            throw new IllegalArgumentException("Batch #" + batchId + " has already been " + batch.getStatus() + ".");
        }
        if (batch.isIdenticalFile()) {
            throw new IllegalArgumentException("This workbook is identical to an already-approved upload and contains no new or modified data.");
        }
        batch.setStatus("REJECTED");
        batch.setReviewedBy(head.getFullName());
        batch.setReviewedAt(LocalDateTime.now());
        batch = batchRepository.save(batch);
        auditService.record(head, "REJECT_DAILY_EXCEL", "DailyExcelBatch", batch.getId(),
                "Rejected Daily Excel batch '" + batch.getOriginalFileName() + "'");
        return toBatchDto(batch, false);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getBatches() {
        return batchRepository.findAllByOrderByUploadedAtDesc().stream()
                .map(b -> toBatchDto(b, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getBatchById(Long id) {
        DailyExcelBatch batch = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Daily Excel batch not found with ID: " + id));
        return toBatchDto(batch, true);
    }

    // ==================== OCBC NPA & MIS EXTRACTORS + FORMULA ENGINE ====================

    private void persistGeneratedOcbcAndTrackerReports(DailyExcelBatch batch, Employee head) {
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> blocks = parseJsonListMap(batch.getOcbcPreviewJson());
        String reconciliationJson = batch.getReconciliationJson();

        for (Map<String, Object> block : blocks) {
            LocalDate repDate = parseLocalDate(asString(block.get("reportDate")));
            if (repDate == null) repDate = batch.getReportingDate() != null ? batch.getReportingDate() : LocalDate.now();
            String state = asString(block.get("state"));
            String sourceOrigin = nonBlankOrDefault(asString(block.get("sourceOrigin")), "SOURCE_REPORT");

            List<Map<?, ?>> incomingRows = extractRowsList(block.get("rows"));

            // Check existing current report for same reportDate (+ state) to avoid duplicates and preserve version history
            List<OcbcPerformanceReport> existingForDate = ocbcReportRepository.findByReportDateOrderByVersionNumberDescUploadedAtDesc(repDate).stream()
                    .filter(r -> (state == null && r.getState() == null)
                            || (state != null && state.equalsIgnoreCase(r.getState())))
                    .toList();
            OcbcPerformanceReport currentForDate = existingForDate.stream().filter(OcbcPerformanceReport::isCurrent).findFirst().orElse(null);
            int nextVersion = existingForDate.stream().mapToInt(OcbcPerformanceReport::getVersionNumber).max().orElse(0) + 1;

            if (currentForDate != null) {
                List<Map<String, String>> diffs = diffOcbcReportRows(currentForDate.getRows(), incomingRows);
                if (diffs.isEmpty()) {
                    continue; // Identical report for this reportDate: skip creating duplicate
                }
                currentForDate.setCurrent(false);
                currentForDate.setSupersededAt(now);
                currentForDate.setSupersededByBatchId(batch.getId());
                ocbcReportRepository.save(currentForDate);
                auditService.record(head, "SUPERSEDE_OCBC_REPORT", "OcbcPerformanceReport", currentForDate.getId(),
                        "Superseded OCBC Daily Performance v" + currentForDate.getVersionNumber() + " for " + repDate
                                + " due to correction in Batch #" + batch.getId());
            }

            OcbcPerformanceReport rep = new OcbcPerformanceReport();
            rep.setBankReportName("OCBC NPA");
            rep.setReportDate(repDate);
            rep.setReportMonth(repDate.toString().substring(0, 7));
            rep.setCurrent(true);
            rep.setVersionNumber(nextVersion);
            rep.setState(state);
            rep.setOriginalFileName(batch.getOriginalFileName());
            rep.setStoredFilePath(batch.getStoredFilePath());
            rep.setUploadedBy(head.getFullName());
            rep.setDailyBatchId(batch.getId());
            rep.setSourceOrigin(sourceOrigin);
            List<Map<?, ?>> blockDiscrepancies = extractRowsList(block.get("discrepancies"));
            rep.setHasDiscrepancies(!blockDiscrepancies.isEmpty());
            rep.setReconciliationJson(!blockDiscrepancies.isEmpty() ? toJson(blockDiscrepancies) : null);

            List<OcbcPerformanceRow> entityRows = new ArrayList<>();
            int order = 0;
            for (Map<?, ?> rm : incomingRows) {
                OcbcPerformanceRow row = new OcbcPerformanceRow();
                row.setReport(rep);
                row.setRowOrder(order++);
                row.setRowType(nonBlankOrDefault(asString(rm.get("rowType")), "CALLER"));
                row.setCallerName(asString(rm.get("callerName")));
                row.setTeamLeadName(asString(rm.get("teamLeadName")));
                row.setStateOrRegion(asString(rm.get("stateOrRegion")));
                row.setDataOrigin(nonBlankOrDefault(asString(rm.get("dataOrigin")), sourceOrigin));
                row.setAllocationCount(parseIntOrNull(asString(rm.get("allocationCount"))));
                row.setAllocationValue(parseDecOrNull(asString(rm.get("allocationValue"))));
                row.setMonthTarget(parseDecOrNull(asString(rm.get("monthTarget"))));
                row.setMtdCollectionCount(parseIntOrNull(asString(rm.get("mtdCollectionCount"))));
                row.setMtdCollectionValue(parseDecOrNull(asString(rm.get("mtdCollectionValue"))));
                row.setTodayCollectionCount(parseIntOrNull(asString(rm.get("todayCollectionCount"))));
                row.setTodayCollectionValue(parseDecOrNull(asString(rm.get("todayCollectionValue"))));
                row.setTomorrowPlanValue(parseDecOrNull(asString(rm.get("tomorrowPlanValue"))));
                row.setTomorrowPlanCount(parseIntOrNull(asString(rm.get("tomorrowPlanCount"))));
                row.setFreshPtpValue(parseDecOrNull(asString(rm.get("freshPtpValue"))));
                row.setFreshPtpCount(parseIntOrNull(asString(rm.get("freshPtpCount"))));
                row.setPtpStockCount(parseIntOrNull(asString(rm.get("ptpStockCount"))));
                row.setPtpStockValue(parseDecOrNull(asString(rm.get("ptpStockValue"))));
                row.setRorPercent(parseDecOrNull(asString(rm.get("rorPercent"))));
                row.setCalculatedMtdCount(parseIntOrNull(asString(rm.get("calculatedMtdCount"))));
                row.setCalculatedMtdValue(parseDecOrNull(asString(rm.get("calculatedMtdValue"))));
                row.setCalculatedPtpStockCount(parseIntOrNull(asString(rm.get("calculatedPtpStockCount"))));
                row.setCalculatedPtpStockValue(parseDecOrNull(asString(rm.get("calculatedPtpStockValue"))));
                row.setCalculatedRorPercent(parseDecOrNull(asString(rm.get("calculatedRorPercent"))));
                entityRows.add(row);
            }
            rep.setRows(entityRows);
            ocbcReportRepository.save(rep);
        }

        // Persist Report B: Independent Daily Collection Tracker (one current row per trackerDate, versioned & recalculated per month)
        List<Map<String, Object>> trackerList = parseJsonListMap(batch.getDailyTrackerJson());
        if (!trackerList.isEmpty()) {
            LocalDate repDate = batch.getReportingDate() != null ? batch.getReportingDate() : LocalDate.now();
            Set<String> touchedMonths = new LinkedHashSet<>();

            for (Map<String, Object> tm : trackerList) {
                String rowType = nonBlankOrDefault(asString(tm.get("rowType")), "DAILY");
                LocalDate tDate = parseLocalDate(asString(tm.get("trackerDate")));
                if ("TOTAL".equalsIgnoreCase(rowType) || tDate == null) {
                    continue; // Store independent dated rows cleanly; totals are computed accurately per month
                }
                String monthKey = tDate.toString().substring(0, 7);
                touchedMonths.add(monthKey);

                Integer targetCnt = parseIntOrNull(asString(tm.get("targetCount")));
                BigDecimal targetVal = parseDecOrNull(asString(tm.get("targetValue")));
                Integer srcCumCnt = parseIntOrNull(asString(tm.get("cumulativeTargetCount")));
                BigDecimal srcCumVal = parseDecOrNull(asString(tm.get("cumulativeTargetValue")));
                String srcCountsJson = toJson(tm.get("sourceCallerCounts"));
                String srcValsJson = toJson(tm.get("sourceCallerValues"));
                Integer totCnt = parseIntOrNull(asString(tm.get("totalCollectionCount")));
                BigDecimal totVal = parseDecOrNull(asString(tm.get("totalCollectionValue")));

                List<DailyCollectionTrackerEntry> history = trackerRepository.findByTrackerDateOrderByVersionNumberDescCreatedAtDesc(tDate);
                DailyCollectionTrackerEntry existingCurrent = history.stream().filter(DailyCollectionTrackerEntry::isCurrent).findFirst().orElse(null);
                int nextVersion = history.stream().mapToInt(DailyCollectionTrackerEntry::getVersionNumber).max().orElse(0) + 1;

                if (existingCurrent != null) {
                    List<Map<String, String>> diffs = diffTrackerRow(existingCurrent, targetCnt, targetVal, srcCountsJson, srcValsJson, totCnt, totVal);
                    if (diffs.isEmpty()) {
                        continue; // Unchanged date row -> do not duplicate
                    }
                    existingCurrent.setCurrent(false);
                    existingCurrent.setSupersededAt(now);
                    existingCurrent.setSupersededByBatchId(batch.getId());
                    trackerRepository.save(existingCurrent);
                    auditService.record(head, "SUPERSEDE_DAILY_TRACKER", "DailyCollectionTrackerEntry", existingCurrent.getId(),
                            "Superseded Daily Tracker v" + existingCurrent.getVersionNumber() + " for " + tDate
                                    + " (Batch #" + batch.getId() + "): " + toJson(diffs));
                }

                DailyCollectionTrackerEntry e = new DailyCollectionTrackerEntry();
                e.setDailyBatchId(batch.getId());
                e.setReportingDate(repDate);
                e.setTrackerDate(tDate);
                e.setReportMonth(monthKey);
                e.setCurrent(true);
                e.setVersionNumber(nextVersion);
                e.setRowType("DAILY");
                e.setTargetCount(targetCnt);
                e.setTargetValue(targetVal);
                e.setCumulativeTargetCount(srcCumCnt);
                e.setCumulativeTargetValue(srcCumVal);
                e.setSourceCallerCountsJson(srcCountsJson);
                e.setSourceCallerValuesJson(srcValsJson);
                e.setCalculatedCallerCountsJson(toJson(tm.get("calculatedCallerCounts")));
                e.setCalculatedCallerValuesJson(toJson(tm.get("calculatedCallerValues")));
                e.setTotalCollectionCount(totCnt);
                e.setTotalCollectionValue(totVal);
                e.setCalculatedTotalCount(parseIntOrNull(asString(tm.get("calculatedTotalCount"))));
                e.setCalculatedTotalValue(parseDecOrNull(asString(tm.get("calculatedTotalValue"))));
                trackerRepository.save(e);
            }

            for (String m : touchedMonths) {
                recalculateMonthCumulatives(m);
            }
        }
    }

    private void recalculateMonthCumulatives(String monthKey) {
        List<DailyCollectionTrackerEntry> monthRows = trackerRepository.findByReportMonthAndIsCurrentTrueOrderByTrackerDateAscIdAsc(monthKey);
        int runningCnt = 0;
        boolean hasAnyTargetCnt = false;
        BigDecimal runningVal = BigDecimal.ZERO;
        boolean hasAnyTargetVal = false;

        for (DailyCollectionTrackerEntry row : monthRows) {
            if (row.getTargetCount() != null) {
                runningCnt += row.getTargetCount();
                hasAnyTargetCnt = true;
            }
            if (row.getTargetValue() != null) {
                runningVal = runningVal.add(row.getTargetValue());
                hasAnyTargetVal = true;
            }
            row.setCalculatedCumulativeTargetCount(hasAnyTargetCnt ? runningCnt : null);
            row.setCalculatedCumulativeTargetValue(hasAnyTargetVal ? runningVal.setScale(2, RoundingMode.HALF_UP) : null);
        }
        trackerRepository.saveAll(monthRows);
    }

    private List<Map<String, Object>> extractOcbcPerformanceBlocks(
            Map<String, SheetGrid> sheets,
            LocalDate defaultDate,
            String detailPeriodMonth,
            Map<String, CallerAggregate> calcByCaller,
            List<Map<String, Object>> discrepancies
    ) {
        List<Map<String, Object>> blocks = new ArrayList<>();

        // Prefer Sheet1 (contains report blocks), plus embedded OCBC block in MIS rows 16..26
        List<SheetGrid> candidates = new ArrayList<>();
        if (sheets.containsKey("sheet1")) candidates.add(sheets.get("sheet1"));
        if (sheets.containsKey("mis")) candidates.add(sheets.get("mis"));

        for (SheetGrid grid : candidates) {
            for (int r = 0; r < grid.rows().size(); r++) {
                String c0 = cellAt(grid, r, 0);
                if (c0 != null && c0.toLowerCase(Locale.ROOT).contains("ocbc npa") && !c0.toLowerCase(Locale.ROOT).contains("dec")) {
                    Map<String, Object> block = parseSingleOcbcBlock(grid, r, defaultDate, detailPeriodMonth, calcByCaller, discrepancies);
                    if (block != null) blocks.add(block);
                }
            }
        }

        // If neither Sheet1 nor MIS OCBC block existed (e.g. a clean workbook without summary sheets), generate CALCULATED Report A from detailed records!
        if (blocks.isEmpty() && !calcByCaller.isEmpty()) {
            blocks.add(buildCalculatedOcbcBlock(defaultDate, calcByCaller));
        }
        return blocks;
    }

    private Map<String, Object> parseSingleOcbcBlock(
            SheetGrid grid,
            int bannerRowIdx,
            LocalDate defaultDate,
            String detailPeriodMonth,
            Map<String, CallerAggregate> calcByCaller,
            List<Map<String, Object>> discrepancies
    ) {
        LocalDate blockDate = defaultDate;
        String blockState = null;
        if (bannerRowIdx + 1 < grid.rows().size()) {
            List<String> metaRow = grid.rows().get(bannerRowIdx + 1);
            for (int c = 0; c < Math.min(metaRow.size(), 14); c++) {
                String v = cleanNull(metaRow.get(c));
                if (v == null) continue;
                LocalDate parsed = parseFlexibleDate(v, defaultDate);
                if (parsed != null) {
                    blockDate = parsed;
                } else if (!v.toLowerCase(Locale.ROOT).contains("report") && !v.equalsIgnoreCase("State")) {
                    blockState = v;
                }
            }
        }

        String blockMonth = blockDate.toString().substring(0, 7);
        boolean samePeriod = !StringUtils.hasText(detailPeriodMonth) || blockMonth.equals(detailPeriodMonth);

        // Header is typically at bannerRowIdx + 2 & + 3; data rows start at + 4 until TOTAL row
        int dataStart = bannerRowIdx + 4;
        if (dataStart >= grid.rows().size()) return null;

        List<Map<String, Object>> blockRows = new ArrayList<>();
        List<Map<String, Object>> blockDiscrepancies = new ArrayList<>();
        String activeCol0Lead = null;
        for (int r = dataStart; r < Math.min(grid.rows().size(), dataStart + 25); r++) {
            List<String> rowVals = grid.rows().get(r);
            String col0 = cellAt(grid, r, 0);
            String col1 = cellAt(grid, r, 1);

            if (col0 != null && col0.toLowerCase(Locale.ROOT).contains("ocbc npa")) break;
            if (isBlankSlice(rowVals, 0, 14)) {
                if (!blockRows.isEmpty()) break;
                continue;
            }

            boolean isTotalRow = (col0 != null && col0.toLowerCase(Locale.ROOT).contains("total"))
                    || (col1 != null && col1.toLowerCase(Locale.ROOT).contains("total"));
            String callerName = isTotalRow ? (col0 != null ? col0 : col1) : (StringUtils.hasText(col1) ? col1 : col0);
            if (!isTotalRow && StringUtils.hasText(col0) && StringUtils.hasText(col1)) {
                activeCol0Lead = col0.trim();
            }
            String teamLead = isTotalRow ? null : activeCol0Lead;

            // Skip all-zero blank filler rows before TOTAL (like Sheet1 Row 10 / MIS Row 25)
            Integer allocCount = parseIntOrNull(cellAt(grid, r, 2));
            BigDecimal mtdVal = parseDecOrNull(cellAt(grid, r, 6));
            if (!isTotalRow && !StringUtils.hasText(callerName)
                    && (allocCount == null || allocCount == 0)
                    && (mtdVal == null || mtdVal.compareTo(BigDecimal.ZERO) == 0)) {
                continue;
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rowType", isTotalRow ? "TOTAL" : "CALLER");
            m.put("callerName", callerName);
            m.put("teamLeadName", teamLead);
            m.put("stateOrRegion", blockState);
            m.put("dataOrigin", "SOURCE_REPORT");
            m.put("allocationCount", allocCount);
            m.put("allocationValue", parseDecOrNull(cellAt(grid, r, 3)));
            m.put("monthTarget", parseDecOrNull(cellAt(grid, r, 4)));
            m.put("mtdCollectionCount", parseIntOrNull(cellAt(grid, r, 5)));
            m.put("mtdCollectionValue", mtdVal);
            m.put("todayCollectionCount", parseIntOrNull(cellAt(grid, r, 7)));
            m.put("todayCollectionValue", parseDecOrNull(cellAt(grid, r, 8)));
            m.put("tomorrowPlanValue", parseDecOrNull(cellAt(grid, r, 9)));
            m.put("freshPtpValue", parseDecOrNull(cellAt(grid, r, 10)));
            m.put("ptpStockCount", parseIntOrNull(cellAt(grid, r, 11)));
            m.put("ptpStockValue", parseDecOrNull(cellAt(grid, r, 12)));
            m.put("rorPercent", normalizePercent(cellAt(grid, r, 13)));

            // Only reconcile against detailed Master + PTP rows when this report block belongs to the same reporting period!
            if (samePeriod && !isTotalRow && StringUtils.hasText(callerName) && calcByCaller.containsKey(normId(callerName))) {
                CallerAggregate calc = calcByCaller.get(normId(callerName));
                m.put("calculatedMtdCount", calc.masterPaidCount);
                m.put("calculatedMtdValue", calc.masterCollValue.setScale(2, RoundingMode.HALF_UP));
                m.put("calculatedPtpStockCount", calc.ptpCount);
                m.put("calculatedPtpStockValue", calc.ptpValue.setScale(2, RoundingMode.HALF_UP));
                if (calc.allocationValue.compareTo(BigDecimal.ZERO) > 0) {
                    m.put("calculatedRorPercent", calc.masterCollValue
                            .multiply(BigDecimal.valueOf(100))
                            .divide(calc.allocationValue, 2, RoundingMode.HALF_UP));
                }

                checkAndAddDiscrepancy(blockDiscrepancies, blockDate, grid.name(), callerName,
                        "MTD Collection Value", mtdVal, calc.masterCollValue,
                        calc.masterCollRecordCount, calc.masterCollSummary(),
                        "Calculated from Master sheet Coll$ grouped by TC Name for " + blockMonth + ".");
                String ptpNote = calc.ptpSwappedCount > 0
                        ? "Swapped PTP DATE / AMOUNT columns detected on " + calc.ptpSwappedCount
                          + " row(s) in PTP worksheet; Excel SUMIF summed Col E (date serials) instead of Col D (amounts)."
                        : "Calculated from PTP worksheet active promise rows grouped by TC Name for " + blockMonth + ".";
                checkAndAddDiscrepancy(blockDiscrepancies, blockDate, grid.name(), callerName,
                        "PTP Stock Value", parseDecOrNull(cellAt(grid, r, 12)), calc.ptpValue,
                        calc.ptpCount, calc.ptpSummary(), ptpNote);
            }

            blockRows.add(m);
            if (isTotalRow) break;
        }

        discrepancies.addAll(blockDiscrepancies);
        if (blockRows.isEmpty()) return null;
        Map<String, Object> block = new LinkedHashMap<>();
        block.put("reportDate", blockDate.toString());
        block.put("state", blockState);
        block.put("sourceWorksheet", grid.name());
        block.put("sourceOrigin", "SOURCE_REPORT");
        block.put("discrepancies", blockDiscrepancies);
        if (!samePeriod) {
            block.put("periodMatchNote", "Archived report period (" + blockMonth
                    + ") differs from workbook Master/PTP detail period (" + detailPeriodMonth
                    + "); source figures preserved without cross-period mismatch.");
        }
        block.put("rows", blockRows);
        return block;
    }

    private Map<String, Object> buildCalculatedOcbcBlock(LocalDate repDate, Map<String, CallerAggregate> calcByCaller) {
        List<Map<String, Object>> rows = new ArrayList<>();
        int totAlloc = 0, totMtdCnt = 0, totPtpCnt = 0;
        BigDecimal totAllocVal = BigDecimal.ZERO, totMtdVal = BigDecimal.ZERO, totPtpVal = BigDecimal.ZERO;

        for (CallerAggregate agg : calcByCaller.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rowType", "CALLER");
            m.put("callerName", agg.callerName);
            m.put("dataOrigin", "CALCULATED_FROM_RECORDS");
            m.put("allocationCount", agg.allocationCount);
            m.put("allocationValue", agg.allocationValue.setScale(2, RoundingMode.HALF_UP));
            m.put("mtdCollectionCount", agg.masterPaidCount);
            m.put("mtdCollectionValue", agg.masterCollValue.setScale(2, RoundingMode.HALF_UP));
            m.put("ptpStockCount", agg.ptpCount);
            m.put("ptpStockValue", agg.ptpValue.setScale(2, RoundingMode.HALF_UP));
            BigDecimal ror = agg.allocationValue.compareTo(BigDecimal.ZERO) > 0
                    ? agg.masterCollValue.multiply(BigDecimal.valueOf(100)).divide(agg.allocationValue, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            m.put("rorPercent", ror);
            rows.add(m);

            totAlloc += agg.allocationCount;
            totAllocVal = totAllocVal.add(agg.allocationValue);
            totMtdCnt += agg.masterPaidCount;
            totMtdVal = totMtdVal.add(agg.masterCollValue);
            totPtpCnt += agg.ptpCount;
            totPtpVal = totPtpVal.add(agg.ptpValue);
        }

        Map<String, Object> total = new LinkedHashMap<>();
        total.put("rowType", "TOTAL");
        total.put("callerName", "TOTAL");
        total.put("dataOrigin", "CALCULATED_FROM_RECORDS");
        total.put("allocationCount", totAlloc);
        total.put("allocationValue", totAllocVal.setScale(2, RoundingMode.HALF_UP));
        total.put("mtdCollectionCount", totMtdCnt);
        total.put("mtdCollectionValue", totMtdVal.setScale(2, RoundingMode.HALF_UP));
        total.put("ptpStockCount", totPtpCnt);
        total.put("ptpStockValue", totPtpVal.setScale(2, RoundingMode.HALF_UP));
        rows.add(total);

        Map<String, Object> block = new LinkedHashMap<>();
        block.put("reportDate", repDate.toString());
        block.put("sourceOrigin", "CALCULATED_FROM_RECORDS");
        block.put("rows", rows);
        return block;
    }

    private List<Map<String, Object>> extractDailyTrackerRows(
            SheetGrid misGrid,
            LocalDate defaultDate,
            Map<LocalDate, Map<String, CallerAggregate>> calcByDateCaller,
            List<Map<String, Object>> discrepancies
    ) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (misGrid == null || misGrid.rows().size() < 3) {
            return buildCalculatedTrackerOnly(calcByDateCaller);
        }

        // Locate Daily Tracker columns in MIS (typically starting at col 17 with "Date" in row 1 or row 0)
        int dateCol = -1;
        int headerRowIdx = 1;
        for (int hr : new int[]{1, 0}) {
            List<String> candidateRow = misGrid.rows().get(hr);
            for (int c = 0; c < candidateRow.size(); c++) {
                if ("date".equalsIgnoreCase(cleanNull(candidateRow.get(c)))) {
                    dateCol = c;
                    headerRowIdx = hr;
                    break;
                }
            }
            if (dateCol >= 0) break;
        }
        if (dateCol < 0) {
            return buildCalculatedTrackerOnly(calcByDateCaller);
        }

        List<String> row0 = misGrid.rows().get(0);
        List<String> row1 = misGrid.rows().get(Math.min(1, misGrid.rows().size() - 1));
        int dataStartRow = Math.max(headerRowIdx + 1, 2);
        Map<Integer, String> countCols = new LinkedHashMap<>();
        Map<Integer, String> valueCols = new LinkedHashMap<>();
        for (int c = dateCol + 5; c < Math.max(row0.size(), row1.size()); c++) {
            String caller = c < row0.size() ? cleanNull(row0.get(c)) : null;
            String sub = c < row1.size() ? cleanNull(row1.get(c)) : null;
            if (!StringUtils.hasText(caller) || !StringUtils.hasText(sub)) continue;
            if (sub.contains("#")) countCols.put(c, caller);
            else if (sub.contains("$") || sub.toLowerCase(Locale.ROOT).contains("val")) valueCols.put(c, caller);
        }

        int runningCumTargetCnt = 0;
        BigDecimal runningCumTargetVal = BigDecimal.ZERO;

        for (int r = dataStartRow; r < misGrid.rows().size(); r++) {
            String dateCell = cellAt(misGrid, r, dateCol);
            if (dateCell == null) continue;
            boolean isTotal = "total".equalsIgnoreCase(dateCell.trim());
            LocalDate trackerDate = isTotal ? null : parseFlexibleDate(dateCell, defaultDate);
            if (!isTotal && trackerDate == null) continue;

            Integer tCount = parseIntOrNull(cellAt(misGrid, r, dateCol + 1));
            BigDecimal tVal = parseDecOrNull(cellAt(misGrid, r, dateCol + 2));
            Integer srcCumCnt = parseIntOrNull(cellAt(misGrid, r, dateCol + 3));
            BigDecimal srcCumVal = parseDecOrNull(cellAt(misGrid, r, dateCol + 4));

            if (!isTotal) {
                if (tCount != null) runningCumTargetCnt += tCount;
                if (tVal != null) runningCumTargetVal = runningCumTargetVal.add(tVal);
            }

            Map<String, Integer> srcCallerCounts = new LinkedHashMap<>();
            Map<String, BigDecimal> srcCallerValues = new LinkedHashMap<>();
            int rowSrcTotalCnt = 0;
            BigDecimal rowSrcTotalVal = BigDecimal.ZERO;

            for (Map.Entry<Integer, String> entry : countCols.entrySet()) {
                Integer cVal = parseIntOrNull(cellAt(misGrid, r, entry.getKey()));
                srcCallerCounts.put(entry.getValue(), cVal != null ? cVal : 0);
                if (cVal != null) rowSrcTotalCnt += cVal;
            }
            for (Map.Entry<Integer, String> entry : valueCols.entrySet()) {
                BigDecimal vVal = parseDecOrNull(cellAt(misGrid, r, entry.getKey()));
                BigDecimal cleanVal = vVal != null ? vVal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                srcCallerValues.put(entry.getValue(), cleanVal);
                rowSrcTotalVal = rowSrcTotalVal.add(cleanVal);
            }

            // Recompute daily & cumulative counts/values directly from Master/Payment records
            Map<String, Integer> calcCounts = new LinkedHashMap<>();
            Map<String, BigDecimal> calcValues = new LinkedHashMap<>();
            int calcTotCnt = 0;
            BigDecimal calcTotVal = BigDecimal.ZERO;

            if (isTotal) {
                for (Map<String, CallerAggregate> byCaller : calcByDateCaller.values()) {
                    for (CallerAggregate agg : byCaller.values()) {
                        calcCounts.merge(agg.callerName, agg.masterPaidCount, Integer::sum);
                        calcValues.merge(agg.callerName, agg.masterCollValue, BigDecimal::add);
                        calcTotCnt += agg.masterPaidCount;
                        calcTotVal = calcTotVal.add(agg.masterCollValue);
                    }
                }
            } else {
                Map<String, CallerAggregate> dayMap = calcByDateCaller.getOrDefault(trackerDate, Map.of());
                for (String callerName : valueCols.values()) {
                    CallerAggregate agg = dayMap.get(normId(callerName));
                    int cnt = agg != null ? agg.masterPaidCount : 0;
                    BigDecimal val = agg != null ? agg.masterCollValue.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                    calcCounts.put(callerName, cnt);
                    calcValues.put(callerName, val);
                    calcTotCnt += cnt;
                    calcTotVal = calcTotVal.add(val);
                }
            }

            if (isTotal) {
                checkAndAddDiscrepancy(discrepancies, defaultDate, misGrid.name(),
                        "Daily Tracker Total", "Monthly Collection Value", rowSrcTotalVal, calcTotVal,
                        calcTotCnt, calcTotCnt + " dated collection record(s) across Master sheet.",
                        "Calculated by summing Master!Coll$ grouped by Master!Date across the reporting month.");
            }

            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("trackerDate", trackerDate != null ? trackerDate.toString() : null);
            tm.put("rowType", isTotal ? "TOTAL" : "DAILY");
            tm.put("targetCount", tCount);
            tm.put("targetValue", tVal);
            tm.put("cumulativeTargetCount", isTotal ? runningCumTargetCnt : (srcCumCnt != null ? srcCumCnt : runningCumTargetCnt));
            tm.put("cumulativeTargetValue", isTotal ? runningCumTargetVal : (srcCumVal != null ? srcCumVal : runningCumTargetVal));
            tm.put("sourceCallerCounts", srcCallerCounts);
            tm.put("sourceCallerValues", srcCallerValues);
            tm.put("calculatedCallerCounts", calcCounts);
            tm.put("calculatedCallerValues", calcValues);
            tm.put("totalCollectionCount", rowSrcTotalCnt);
            tm.put("totalCollectionValue", rowSrcTotalVal);
            tm.put("calculatedTotalCount", calcTotCnt);
            tm.put("calculatedTotalValue", calcTotVal.setScale(2, RoundingMode.HALF_UP));
            out.add(tm);
            if (isTotal) break;
        }
        return out;
    }

    private List<Map<String, Object>> buildCalculatedTrackerOnly(Map<LocalDate, Map<String, CallerAggregate>> calcByDateCaller) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (calcByDateCaller.isEmpty()) return list;
        int totalCnt = 0;
        BigDecimal totalVal = BigDecimal.ZERO;
        List<LocalDate> sortedDates = calcByDateCaller.keySet().stream().sorted().toList();
        for (LocalDate dt : sortedDates) {
            Map<String, Integer> cMap = new LinkedHashMap<>();
            Map<String, BigDecimal> vMap = new LinkedHashMap<>();
            int dCnt = 0;
            BigDecimal dVal = BigDecimal.ZERO;
            for (CallerAggregate agg : calcByDateCaller.get(dt).values()) {
                cMap.put(agg.callerName, agg.masterPaidCount);
                vMap.put(agg.callerName, agg.masterCollValue);
                dCnt += agg.masterPaidCount;
                dVal = dVal.add(agg.masterCollValue);
            }
            totalCnt += dCnt;
            totalVal = totalVal.add(dVal);

            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("trackerDate", dt.toString());
            tm.put("rowType", "DAILY");
            tm.put("sourceCallerCounts", cMap);
            tm.put("sourceCallerValues", vMap);
            tm.put("calculatedCallerCounts", cMap);
            tm.put("calculatedCallerValues", vMap);
            tm.put("totalCollectionCount", dCnt);
            tm.put("totalCollectionValue", dVal);
            tm.put("calculatedTotalCount", dCnt);
            tm.put("calculatedTotalValue", dVal);
            list.add(tm);
        }
        return list;
    }

    private void checkAndAddDiscrepancy(List<Map<String, Object>> discrepancies, LocalDate reportDate,
                                         String sourceWorksheet, String caller, String metric,
                                         BigDecimal sourceVal, BigDecimal calcVal,
                                         int includedCount, String includedSummary, String note) {
        if (sourceVal == null || calcVal == null) return;
        BigDecimal diff = sourceVal.subtract(calcVal).abs();
        if (diff.compareTo(new BigDecimal("1.00")) > 0) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("reportDate", reportDate != null ? reportDate.toString() : null);
            d.put("sourceWorksheet", sourceWorksheet);
            d.put("callerName", caller);
            d.put("metric", metric);
            d.put("sourceValue", sourceVal.setScale(2, RoundingMode.HALF_UP));
            d.put("calculatedValue", calcVal.setScale(2, RoundingMode.HALF_UP));
            d.put("difference", sourceVal.subtract(calcVal).setScale(2, RoundingMode.HALF_UP));
            d.put("includedRecordsCount", includedCount);
            d.put("includedRecordsSummary", includedSummary);
            d.put("note", note);
            discrepancies.add(d);
        }
    }

    private String detectDetailPeriodMonth(Map<String, SheetGrid> sheets, LocalDate reportingDate) {
        SheetGrid mg = sheets.containsKey("master") ? sheets.get("master") : sheets.get("flat");
        if (mg != null && mg.rows().size() > 1) {
            List<String> headers = mg.rows().get(0);
            for (int r = 1; r < Math.min(mg.rows().size(), 15); r++) {
                Map<String, String> rowMap = mapRowByHeader(headers, mg.rows().get(r));
                LocalDate rm = parseFlexibleDate(firstNonBlank(rowMap, "reporting_month"), reportingDate);
                if (rm != null) return rm.toString().substring(0, 7);
            }
        }
        return reportingDate != null ? reportingDate.toString().substring(0, 7) : null;
    }

    private ResolvedDateAmount resolveDateAndAmount(String rawDate, String rawAmount, LocalDate anchorDate) {
        LocalDate parsedDate = parseFlexibleDate(rawDate, anchorDate);
        BigDecimal parsedAmt = parseDecOrNull(rawAmount);
        if (parsedDate == null && parsedAmt == null && rawDate != null && rawAmount != null) {
            LocalDate amtAsDate = parseFlexibleDate(rawAmount, anchorDate);
            BigDecimal dateAsAmt = parseDecOrNull(rawDate);
            if (amtAsDate != null && dateAsAmt != null) {
                return new ResolvedDateAmount(amtAsDate, dateAsAmt, true);
            }
        }
        return new ResolvedDateAmount(parsedDate, parsedAmt, false);
    }

    // ==================== HELPERS ====================

    private void processFlatRow(
            int rowNumber, List<String> headers, List<String> vals, LocalDate reportingDate,
            Map<String, Customer> dbByRealId, Map<String, Customer> dbByCustId, Map<String, List<Customer>> dbByPhone,
            Map<Long, List<PtpRecord>> dbPtpsByCustomer,
            Set<String> seenPayments, Set<String> seenActivities, Set<String> seenPtps, Set<String> seenBptps,
            List<Map<String, Object>> stagedRows, StagingCounters counters
    ) {
        Map<String, String> rowMap = mapRowByHeader(headers, vals);
        String realId = firstNonBlank(rowMap, "realid", "real_id", "loan_account_no", "account_no");
        String customerId = firstNonBlank(rowMap, "customer_id", "cust_id");
        String phone = firstNonBlank(rowMap, "primary_phone_no", "primary_phone", "mobile_no", "phone");
        String callerName = firstNonBlank(rowMap, "caller_name", "tc_name", "telecaller", "caller");

        Customer matched = matchExistingCustomer(realId, customerId, phone, dbByRealId, dbByCustId, dbByPhone);
        if (matched == null) {
            addIssueRow(stagedRows, "CSV", rowNumber, realId != null ? realId : customerId,
                    firstNonBlank(rowMap, "first_name", "customer_name"), callerName, "UNMATCHED",
                    "Customer not found in database.", counters);
            counters.unmatchedCustomers++;
            return;
        }

        BigDecimal paidAmt = parseDecOrNull(firstNonBlank(rowMap, "paid_amount", "payment_amount", "collected_amount"));
        LocalDate payDate = parseFlexibleDate(firstNonBlank(rowMap, "payment_date", "paid_date"), reportingDate);
        BigDecimal ptpAmt = parseDecOrNull(firstNonBlank(rowMap, "ptp_amount", "promised_amount"));
        LocalDate ptpDate = parseFlexibleDate(firstNonBlank(rowMap, "ptp_date", "promise_date"), reportingDate);
        String outcome = firstNonBlank(rowMap, "contact_outcome", "dispo", "disposition");
        String recStatus = firstNonBlank(rowMap, "recovery_status", "status");
        String remarks = firstNonBlank(rowMap, "remarks", "comments");
        LocalDate fuDate = parseFlexibleDate(firstNonBlank(rowMap, "next_follow_up_date", "follow_up_date"), reportingDate);
        LocalDate actDate = parseFlexibleDate(firstNonBlank(rowMap, "contact_date", "activity_date", "date"), reportingDate);
        if (actDate == null) actDate = reportingDate;

        boolean anyAdded = false;
        boolean anyDup = false;

        String bptpFlag = firstNonBlank(rowMap, "bptp_flag", "is_bptp", "bptp");
        boolean wantsBptp = StringUtils.hasText(bptpFlag) && ("true".equalsIgnoreCase(bptpFlag) || "yes".equalsIgnoreCase(bptpFlag) || "1".equals(bptpFlag));
        if (wantsBptp) {
            List<PtpRecord> existingPtps = dbPtpsByCustomer.getOrDefault(matched.getId(), List.of());
            PtpRecord activePtp = existingPtps.stream()
                    .filter(p -> p.getStatus() == PtpRecord.PtpStatus.ACTIVE || p.getStatus() == PtpRecord.PtpStatus.PARTIAL_PAYMENT)
                    .findFirst().orElse(null);
            if (activePtp == null) {
                addIssueRow(stagedRows, "CSV", rowNumber, realId != null ? realId : customerId,
                        joinName(matched.getFirstName(), matched.getLastName()), callerName, "MANUAL_REVIEW",
                        "Cannot mark BPTP without an existing active PTP record; requires manual verification.", counters);
                return;
            }
            if (seenBptps.add(bptpDupKey(normId(realId), matched.getId(), activePtp.getPromisedAmount(), activePtp.getPromiseDate()))) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "CSV");
                out.put("rowNumber", rowNumber);
                out.put("action", "ADD_BPTP");
                out.put("status", "READY");
                out.put("matchedCustomerDbId", matched.getId());
                out.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                out.put("promisedAmount", activePtp.getPromisedAmount());
                out.put("originalPromisedDate", activePtp.getPromiseDate().toString());
                out.put("brokenDate", reportingDate.toString());
                out.put("callerName", callerName);
                stagedRows.add(out);
                counters.newBptps++;
                anyAdded = true;
            } else anyDup = true;
        }

        if (paidAmt != null && paidAmt.compareTo(BigDecimal.ZERO) > 0) {
            LocalDate effPay = payDate != null ? payDate : reportingDate;
            if (seenPayments.add(paymentDupKey(normId(realId), matched.getId(), paidAmt, effPay, firstNonBlank(rowMap, "payment_type")))) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "CSV");
                out.put("rowNumber", rowNumber);
                out.put("action", "ADD_PAYMENT");
                out.put("status", "READY");
                out.put("matchedCustomerDbId", matched.getId());
                out.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                out.put("paidAmount", paidAmt);
                out.put("paymentDate", effPay.toString());
                out.put("paymentType", firstNonBlank(rowMap, "payment_type", "payment_mode"));
                out.put("callerName", callerName);
                stagedRows.add(out);
                counters.paymentUpdates++;
                anyAdded = true;
            } else anyDup = true;
        }
        if (ptpAmt != null && ptpAmt.compareTo(BigDecimal.ZERO) > 0 && ptpDate != null) {
            if (seenPtps.add(ptpDupKey(normId(realId), matched.getId(), ptpAmt, ptpDate))) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "CSV");
                out.put("rowNumber", rowNumber);
                out.put("action", "ADD_PTP");
                out.put("status", "READY");
                out.put("matchedCustomerDbId", matched.getId());
                out.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                out.put("ptpAmount", ptpAmt);
                out.put("ptpDate", ptpDate.toString());
                out.put("callerName", callerName);
                stagedRows.add(out);
                counters.newPtps++;
                anyAdded = true;
            } else anyDup = true;
        }
        if (StringUtils.hasText(outcome) || StringUtils.hasText(remarks) || fuDate != null) {
            String effOutcome = StringUtils.hasText(outcome) ? outcome : "Contacted";
            if (seenActivities.add(activityDupKey(normId(realId), matched.getId(), actDate, effOutcome, remarks))) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("sheet", "CSV");
                out.put("rowNumber", rowNumber);
                out.put("action", "ADD_ACTIVITY");
                out.put("status", "READY");
                out.put("matchedCustomerDbId", matched.getId());
                out.put("customerName", joinName(matched.getFirstName(), matched.getLastName()));
                out.put("callerName", callerName);
                out.put("contactDate", actDate.toString());
                out.put("contactOutcome", effOutcome);
                out.put("recoveryStatus", StringUtils.hasText(recStatus) ? recStatus : inferRecoveryStatus(effOutcome));
                out.put("remarks", remarks);
                out.put("nextFollowUpDate", fuDate != null ? fuDate.toString() : null);
                stagedRows.add(out);
                counters.newActivities++;
                anyAdded = true;
            } else anyDup = true;
        }
        if (anyAdded) counters.updatedCustomers++;
        else if (anyDup) counters.duplicateSkipped++;
    }

    private void applyMasterSummaryFields(CustomerRecoverySummary sum, Map<String, Object> row) {
        if (StringUtils.hasText(asString(row.get("callerName")))) {
            sum.setLastCallerName(asString(row.get("callerName")).trim());
        }
        if (StringUtils.hasText(asString(row.get("paymentStatus")))) {
            sum.setPaymentStatus(asString(row.get("paymentStatus")).trim());
        }
        BigDecimal collAmt = parseDecOrNull(asString(row.get("latestCollectionAmount")));
        if (collAmt != null) sum.setLatestCollectionAmount(collAmt);
        LocalDate collDt = parseLocalDate(asString(row.get("latestCollectionDate")));
        if (collDt != null) sum.setLatestCollectionDate(collDt);
        if (StringUtils.hasText(asString(row.get("dispoStatus")))) {
            sum.setDispoStatus(asString(row.get("dispoStatus")).trim());
            if (!StringUtils.hasText(sum.getLatestRecoveryStatus()) || "Pending Contact".equalsIgnoreCase(sum.getLatestRecoveryStatus())) {
                sum.setLatestRecoveryStatus(inferRecoveryStatus(asString(row.get("dispoStatus"))));
            }
        }
        if (StringUtils.hasText(asString(row.get("tracingRequired")))) sum.setTracingRequired(asString(row.get("tracingRequired")));
        if (StringUtils.hasText(asString(row.get("tracingAttempted")))) sum.setTracingAttempted(asString(row.get("tracingAttempted")));
        if (StringUtils.hasText(asString(row.get("tracedStatus")))) sum.setTracedStatus(asString(row.get("tracedStatus")));
        if (!StringUtils.hasText(sum.getLatestRecoveryStatus())) sum.setLatestRecoveryStatus("Pending Contact");
    }

    private Customer resolveTargetCustomer(Map<String, Object> row, Map<String, Customer> runtimeByRealId) {
        if (row.get("matchedCustomerDbId") != null) {
            return customerRepository.findById(Long.valueOf(row.get("matchedCustomerDbId").toString())).orElse(null);
        }
        String realId = asString(row.get("realid"));
        return StringUtils.hasText(realId) ? runtimeByRealId.get(normId(realId)) : null;
    }

    private Customer matchExistingCustomer(
            String realId, String customerId, String phone,
            Map<String, Customer> dbByRealId, Map<String, Customer> dbByCustId, Map<String, List<Customer>> dbByPhone
    ) {
        if (StringUtils.hasText(realId) && dbByRealId.containsKey(normId(realId))) {
            return dbByRealId.get(normId(realId));
        }
        if (StringUtils.hasText(customerId) && dbByCustId.containsKey(normId(customerId))) {
            return dbByCustId.get(normId(customerId));
        }
        if (StringUtils.hasText(phone)) {
            List<Customer> hits = dbByPhone.getOrDefault(normId(phone), List.of());
            if (hits.size() == 1) return hits.get(0);
        }
        return null;
    }

    private MatchResult matchCustomerOrStaged(
            String realId, String customerId, String phone,
            Map<String, Customer> dbByRealId, Map<String, Customer> dbByCustId, Map<String, List<Customer>> dbByPhone,
            Map<String, Map<String, Object>> stagedReal, Map<String, Map<String, Object>> stagedCust, Map<String, List<Map<String, Object>>> stagedPhone
    ) {
        if (StringUtils.hasText(realId)) {
            String key = normId(realId);
            if (dbByRealId.containsKey(key)) {
                Customer c = dbByRealId.get(key);
                return new MatchResult(MatchStatus.MATCHED, c.getId(), joinName(c.getFirstName(), c.getLastName()), null);
            }
            if (stagedReal.containsKey(key)) {
                Map<String, Object> m = stagedReal.get(key);
                return new MatchResult(MatchStatus.MATCHED, null, asString(m.get("customerName")), null);
            }
        }
        if (StringUtils.hasText(customerId)) {
            String key = normId(customerId);
            if (dbByCustId.containsKey(key)) {
                Customer c = dbByCustId.get(key);
                return new MatchResult(MatchStatus.MATCHED, c.getId(), joinName(c.getFirstName(), c.getLastName()), null);
            }
            if (stagedCust.containsKey(key)) {
                Map<String, Object> m = stagedCust.get(key);
                return new MatchResult(MatchStatus.MATCHED, null, asString(m.get("customerName")), null);
            }
        }
        if (StringUtils.hasText(phone)) {
            String key = normId(phone);
            List<Customer> hits = dbByPhone.getOrDefault(key, List.of());
            if (hits.size() > 1) {
                return new MatchResult(MatchStatus.AMBIGUOUS, null, null, "Multiple customers share phone '" + phone + "'.");
            }
            if (hits.size() == 1) {
                Customer c = hits.get(0);
                return new MatchResult(MatchStatus.MATCHED, c.getId(), joinName(c.getFirstName(), c.getLastName()), null);
            }
            List<Map<String, Object>> sHits = stagedPhone.getOrDefault(key, List.of());
            if (sHits.size() == 1) {
                return new MatchResult(MatchStatus.MATCHED, null, asString(sHits.get(0).get("customerName")), null);
            }
        }
        return new MatchResult(MatchStatus.UNMATCHED, null, null,
                "Unmatched customer for Real ID='" + safeText(realId) + "' / Phone='" + safeText(phone) + "'");
    }

    private void addIssueRow(List<Map<String, Object>> stagedRows, String sheet, int rowNum,
                             String idVal, String name, String caller, String action, String reason, StagingCounters counters) {
        addIssueRow(stagedRows, sheet, rowNum, idVal, name, caller, action, "MANUAL_REVIEW", reason, counters);
    }

    private void addIssueRow(List<Map<String, Object>> stagedRows, String sheet, int rowNum,
                             String idVal, String name, String caller, String action, String status, String reason, StagingCounters counters) {
        if ("MANUAL_REVIEW".equals(status)) counters.manualReview++;
        Map<String, Object> issue = new LinkedHashMap<>();
        issue.put("sheet", sheet);
        issue.put("rowNumber", rowNum);
        issue.put("realid", idVal);
        issue.put("customerName", name);
        issue.put("callerName", caller);
        issue.put("action", action);
        issue.put("status", status);
        issue.put("changeType", "SKIPPED".equals(status) ? "DUPLICATE" : ("UNCHANGED".equals(status) ? "UNCHANGED" : "ISSUE"));
        issue.put("reason", reason);
        stagedRows.add(issue);
    }

    private void autoAssignRegionalHead(Customer c, Region reg, CustomerRecoverySummary sum, Employee actor, LocalDateTime now) {
        if (reg == null) {
            sum.setAssignmentFlag("FLAGGED_MISSING_REGION");
            sum.setAssignmentFlagReason("Missing region; assign Regional Head manually.");
            return;
        }
        List<Employee> rhs = userRegionAssignmentRepository.findByRegionIdAndActiveTrue(reg.getId()).stream()
                .map(UserRegionAssignment::getUser)
                .filter(u -> u != null && u.isActive() && u.getRole() == Employee.Role.REGIONAL_HEAD)
                .toList();
        if (rhs.size() != 1) {
            sum.setAssignmentFlag(rhs.isEmpty() ? "FLAGGED_NO_REGIONAL_HEAD" : "FLAGGED_AMBIGUOUS_REGIONAL_HEAD");
            sum.setAssignmentFlagReason(rhs.isEmpty()
                    ? "No Regional Head mapped to region '" + reg.getName() + "'."
                    : "Multiple Regional Heads mapped to region '" + reg.getName() + "'.");
            return;
        }
        Employee rh = rhs.get(0);
        sum.setAssignedRegionalHead(rh);
        sum.setAssignedRegionalHeadName(rh.getFullName());
        sum.setAssignmentFlag("AUTO_ASSIGNED_RH");
        sum.setAssignmentFlagReason(null);

        CustomerAssignment ca = new CustomerAssignment();
        ca.setCustomer(c);
        ca.setRegion(reg);
        ca.setEmployee(rh);
        ca.setAssignedById(actor.getId());
        ca.setAssignedByName(actor.getFullName());
        ca.setAssignedAt(now);
        ca.setAssignmentStatus("ACTIVE");
        ca.setActive(true);
        ca.setRemarks("Auto-assigned to Regional Head via region: " + reg.getName());
        assignmentRepository.save(ca);
    }

    private Region resolveRegion(String hint, String city, String state, Map<String, Region> cache) {
        if (StringUtils.hasText(hint)) return getOrCreateRegion(hint, cache);
        if (StringUtils.hasText(city) && cache.containsKey(city.trim().toLowerCase(Locale.ROOT))) {
            return cache.get(city.trim().toLowerCase(Locale.ROOT));
        }
        if (StringUtils.hasText(state)) return getOrCreateRegion(state, cache);
        return null;
    }

    private Region getOrCreateRegion(String rawName, Map<String, Region> cache) {
        String clean = rawName.trim();
        String key = clean.toLowerCase(Locale.ROOT);
        if (cache.containsKey(key)) return cache.get(key);
        Region r = regionRepository.findByNameIgnoreCase(clean).orElseGet(() -> {
            Region reg = new Region();
            reg.setName(clean);
            reg.setDescription("Auto-created from Daily Excel upload: " + clean);
            reg.setStatus(Region.Status.ACTIVE);
            return regionRepository.save(reg);
        });
        cache.put(key, r);
        return r;
    }

    private LocalDate detectReportingDateFromWorkbook(Map<String, SheetGrid> sheets) {
        LocalDate candidate = null;
        if (sheets.containsKey("master")) {
            SheetGrid mg = sheets.get("master");
            if (mg.rows().size() > 1) {
                Map<String, String> row1 = mapRowByHeader(mg.rows().get(0), mg.rows().get(1));
                LocalDate rm = parseFlexibleDate(firstNonBlank(row1, "reporting_month"), LocalDate.now());
                if (rm != null) candidate = rm;
            }
        }
        LocalDate yearAnchor = candidate != null ? candidate : LocalDate.now();
        List<SheetGrid> order = new ArrayList<>();
        if (sheets.containsKey("mis")) order.add(sheets.get("mis"));
        if (sheets.containsKey("sheet1")) order.add(sheets.get("sheet1"));
        LocalDate latestFound = null;
        for (SheetGrid g : order) {
            for (int r = 0; r < Math.min(g.rows().size(), 30); r++) {
                String c0 = cellAt(g, r, 0);
                if (c0 != null && c0.toLowerCase(Locale.ROOT).contains("report date")) {
                    for (int c = 1; c < Math.min(g.rows().get(r).size(), 5); c++) {
                        LocalDate d = parseFlexibleDate(cellAt(g, r, c), yearAnchor);
                        if (d != null && (latestFound == null || d.isAfter(latestFound))) latestFound = d;
                    }
                }
            }
        }
        return latestFound != null ? latestFound : yearAnchor;
    }

    private void parseWorkbookSheets(InputStream is, Map<String, SheetGrid> out, List<String> names) throws IOException {
        try (Workbook wb = WorkbookFactory.create(is)) {
            DataFormatter fmt = new DataFormatter();
            for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                Sheet sheet = wb.getSheetAt(s);
                String name = sheet.getSheetName().trim();
                names.add(name);
                int lastRow = sheet.getLastRowNum();
                int maxCols = 0;
                for (int r = 0; r <= lastRow; r++) {
                    Row row = sheet.getRow(r);
                    if (row != null && row.getLastCellNum() > maxCols) maxCols = row.getLastCellNum();
                }
                List<List<String>> rows = new ArrayList<>();
                for (int r = 0; r <= lastRow; r++) {
                    Row row = sheet.getRow(r);
                    List<String> vals = new ArrayList<>(maxCols);
                    for (int c = 0; c < maxCols; c++) {
                        vals.add(row != null ? extractCell(row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL), fmt) : null);
                    }
                    rows.add(vals);
                }
                out.put(name.toLowerCase(Locale.ROOT), new SheetGrid(name, rows, sheet.getMergedRegions()));
            }
        }
    }

    private SheetGrid parseCsvToGrid(InputStream is) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (rows.isEmpty() && line.startsWith("\uFEFF")) line = line.substring(1);
                if (!line.isBlank()) rows.add(splitCsv(line));
            }
        }
        return new SheetGrid("CSV", rows, List.of());
    }

    private String extractCell(Cell cell, DataFormatter fmt) {
        if (cell == null) return null;
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        if (type == CellType.BLANK || type == CellType.ERROR) return null;
        if (type == CellType.BOOLEAN) return String.valueOf(cell.getBooleanCellValue());
        if (type == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            }
            return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
        }
        String t = fmt.formatCellValue(cell);
        return t != null ? t.trim() : null;
    }

    private String inferRecoveryStatus(String outcome) {
        if (!StringUtils.hasText(outcome)) return "Follow-up Required";
        String low = outcome.toLowerCase(Locale.ROOT);
        if (low.contains("paid") || low.contains("payment made")) return "Payment Made";
        if (low.contains("promise") || low.contains("ptp") || low.contains("sett")) return "Payment Committed";
        if (low.contains("rnr") || low.contains("no response") || low.contains("switch") || low.contains("busy") || low.contains("wrong")) {
            return "Unable to Contact";
        }
        return "Follow-up Required";
    }

    private LocalDate parseFlexibleDate(String raw, LocalDate anchor) {
        if (!StringUtils.hasText(raw)) return null;
        String clean = cleanNull(raw);
        if (clean == null) return null;

        LocalDate full = parseLocalDate(clean);
        if (full != null) return full;

        // Excel partial dates like "1-Dec", "10-Nov", "16-Dec"
        Matcher m = PARTIAL_DAY_MONTH.matcher(clean);
        if (m.matches()) {
            try {
                int day = Integer.parseInt(m.group(1));
                String monStr = m.group(2).substring(0, 3).toUpperCase(Locale.ENGLISH);
                Month month = switch (monStr) {
                    case "JAN" -> Month.JANUARY; case "FEB" -> Month.FEBRUARY; case "MAR" -> Month.MARCH;
                    case "APR" -> Month.APRIL; case "MAY" -> Month.MAY; case "JUN" -> Month.JUNE;
                    case "JUL" -> Month.JULY; case "AUG" -> Month.AUGUST; case "SEP" -> Month.SEPTEMBER;
                    case "OCT" -> Month.OCTOBER; case "NOV" -> Month.NOVEMBER; case "DEC" -> Month.DECEMBER;
                    default -> null;
                };
                if (month != null) {
                    int year = (anchor != null ? anchor.getYear() : LocalDate.now().getYear());
                    return LocalDate.of(year, month, Math.min(day, month.length(LocalDate.of(year, 1, 1).isLeapYear())));
                }
            } catch (Exception ignored) { }
        }
        return null;
    }

    private LocalDate parseLocalDate(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String trimmed = raw.trim();
        if (trimmed.length() >= 10 && trimmed.charAt(4) == '-' && trimmed.charAt(7) == '-') {
            try { return LocalDate.parse(trimmed.substring(0, 10)); } catch (Exception ignored) { }
        }
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDate.parse(trimmed, fmt); } catch (Exception ignored) { }
        }
        return null;
    }

    private BigDecimal normalizePercent(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String clean = cleanNull(raw);
        if (clean == null) return null;
        boolean hasPct = clean.contains("%");
        BigDecimal d = parseDecOrNull(clean.replace("%", ""));
        if (d == null) return null;
        // Cached formula percentages are stored as decimals (e.g. 0.00734 => 0.73%) unless formatted > 1 with %
        if (!hasPct && d.abs().compareTo(BigDecimal.ONE) < 0 && d.compareTo(BigDecimal.ZERO) > 0) {
            return d.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        }
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    private Integer parseIntOrNull(String raw) {
        BigDecimal d = parseDecOrNull(raw);
        return d != null ? d.intValue() : null;
    }

    private BigDecimal parseDecOrNull(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String c = cleanNull(raw);
        if (c == null) return null;
        c = c.replaceAll("[₹$,%\\s]", "");
        if (!StringUtils.hasText(c) || "-".equals(c)) return null;
        try { return new BigDecimal(c); } catch (Exception e) { return null; }
    }

    private Map<String, Object> toBatchDto(DailyExcelBatch b, boolean includeDetails) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", b.getId());
        dto.put("originalFileName", b.getOriginalFileName());
        dto.put("uploadedBy", b.getUploadedBy());
        dto.put("uploadedAt", b.getUploadedAt());
        dto.put("reportingDate", b.getReportingDate());
        dto.put("status", b.getStatus());
        dto.put("reviewedBy", b.getReviewedBy());
        dto.put("reviewedAt", b.getReviewedAt());
        dto.put("hasDiscrepancies", b.isHasDiscrepancies());
        dto.put("totalRowsProcessed", b.getTotalRowsProcessed());
        dto.put("updatedCustomersCount", b.getUpdatedCustomersCount());
        dto.put("newRecordsCreatedCount", b.getNewRecordsCreatedCount());
        dto.put("paymentUpdatesCount", b.getPaymentUpdatesCount());
        dto.put("newPtpsCount", b.getNewPtpsCount());
        dto.put("newActivitiesCount", b.getNewActivitiesCount());
        dto.put("newBptpsCount", b.getNewBptpsCount());
        dto.put("duplicateRecordsSkippedCount", b.getDuplicateRecordsSkippedCount());
        dto.put("unmatchedCustomersCount", b.getUnmatchedCustomersCount());
        dto.put("invalidRowsCount", b.getInvalidRowsCount());
        dto.put("manualReviewCount", b.getManualReviewCount());
        dto.put("unchangedCount", b.getUnchangedCount());
        dto.put("modifiedCount", b.getModifiedCount());
        dto.put("identicalFile", b.isIdenticalFile());
        dto.put("sheetsDetected", parseStringList(b.getSheetsDetectedJson()));
        dto.put("detectedHeaders", parseStringList(b.getDetectedHeadersJson()));
        dto.put("reconciliationDiscrepancies", parseJsonListMap(b.getReconciliationJson()));
        dto.put("changeSummary", parseJsonObjMap(b.getChangeSummaryJson()));
        if (includeDetails) {
            dto.put("stagedRows", parseJsonListMap(b.getStagedRowsJson()));
            dto.put("ocbcPreview", parseJsonListMap(b.getOcbcPreviewJson()));
            dto.put("dailyTrackerPreview", parseJsonListMap(b.getDailyTrackerJson()));
        }
        return dto;
    }

    private int findFirstCdBucketIndex(List<String> headers) {
        for (int i = 0; i < headers.size(); i++) {
            String n = normalizeHeader(headers.get(i));
            if ("cd_bucket".equals(n) || "cdbucket".equals(n)) return i;
        }
        return -1;
    }

    private int findHeaderCol(List<String> headers, String... names) {
        for (int i = 0; i < headers.size(); i++) {
            String n = normalizeHeader(headers.get(i));
            for (String target : names) if (n.equals(target)) return i;
        }
        return -1;
    }

    private Map<String, String> mapRowByHeader(List<String> headers, List<String> vals) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String k = normalizeHeader(headers.get(i));
            String v = i < vals.size() ? cleanNull(vals.get(i)) : null;
            if (v != null && !m.containsKey(k)) m.put(k, v);
        }
        return m;
    }

    private String firstNonBlank(Map<String, String> row, String... keys) {
        for (String k : keys) {
            String v = row.get(k);
            if (StringUtils.hasText(v)) return v.trim();
        }
        return null;
    }

    private String cellAt(SheetGrid grid, int r, int c) {
        if (r < 0 || r >= grid.rows().size()) return null;
        List<String> row = grid.rows().get(r);
        return c >= 0 && c < row.size() ? cleanNull(row.get(c)) : null;
    }

    private boolean isBlankSlice(List<String> row, int from, int to) {
        for (int c = from; c < Math.min(to, row.size()); c++) {
            if (StringUtils.hasText(cleanNull(row.get(c)))) return false;
        }
        return true;
    }

    private boolean isBlankList(List<String> vals) {
        for (String v : vals) if (StringUtils.hasText(cleanNull(v))) return false;
        return true;
    }

    private String normalizeHeader(String h) {
        return h == null ? "" : h.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s\\-/]+", "_").replaceAll("[^a-z0-9_$?]", "");
    }

    private String normId(String raw) {
        if (!StringUtils.hasText(raw)) return "";
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if (t.endsWith(".0")) t = t.substring(0, t.length() - 2);
        return t;
    }

    private String cleanNull(String val) {
        if (!StringUtils.hasText(val)) return null;
        String t = val.trim();
        if ("NULL".equalsIgnoreCase(t) || "N/A".equalsIgnoreCase(t) || "NA".equalsIgnoreCase(t)
                || "NONE".equalsIgnoreCase(t) || "#N/A".equalsIgnoreCase(t) || "#DIV/0!".equalsIgnoreCase(t)
                || "#VALUE!".equalsIgnoreCase(t) || "#REF!".equalsIgnoreCase(t)) return null;
        return t;
    }

    private String paymentDupKey(String realId, Long dbId, BigDecimal amt, LocalDate dt, String type) {
        String idPart = StringUtils.hasText(realId) ? "R:" + realId : "D:" + dbId;
        return idPart + "|" + (amt != null ? amt.stripTrailingZeros().toPlainString() : "0") + "|" + dt;
    }

    private String activityDupKey(String realId, Long dbId, LocalDate dt, String outcome, String remarks) {
        String idPart = StringUtils.hasText(realId) ? "R:" + realId : "D:" + dbId;
        return idPart + "|" + dt + "|" + safeText(outcome).toLowerCase(Locale.ROOT);
    }

    private String ptpDupKey(String realId, Long dbId, BigDecimal amt, LocalDate dt) {
        String idPart = StringUtils.hasText(realId) ? "R:" + realId : "D:" + dbId;
        return idPart + "|" + (amt != null ? amt.stripTrailingZeros().toPlainString() : "0") + "|" + dt;
    }

    private String bptpDupKey(String realId, Long dbId, BigDecimal amt, LocalDate origDt) {
        String idPart = StringUtils.hasText(realId) ? "R:" + realId : "D:" + dbId;
        return idPart + "|" + (amt != null ? amt.stripTrailingZeros().toPlainString() : "0") + "|" + origDt;
    }

    private String joinName(String f, String l) {
        String a = f != null ? f.trim() : "";
        String b = l != null ? l.trim() : "";
        return (a + " " + b).trim();
    }

    private String safeText(String s) { return s != null ? s.trim() : ""; }
    private String nonBlankOrDefault(String s, String def) { return StringUtils.hasText(s) ? s.trim() : def; }
    private String asString(Object o) { return o != null ? o.toString() : null; }

    private List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQ = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQ) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { sb.append('"'); i++; }
                    else inQ = false;
                } else sb.append(ch);
            } else {
                if (ch == '"') inQ = true;
                else if (ch == ',') { out.add(sb.toString().trim()); sb.setLength(0); }
                else sb.append(ch);
            }
        }
        out.add(sb.toString().trim());
        return out;
    }

    private String storeFile(byte[] bytes, String fileName) {
        try {
            Path dir = Paths.get(uploadDirRoot, "daily");
            Files.createDirectories(dir);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path target = dir.resolve(ts + "_" + fileName);
            Files.write(target, bytes);
            return target.toString();
        } catch (IOException ex) { return null; }
    }

    private String sha256(byte[] data) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)); }
        catch (Exception e) { return ""; }
    }

    private String sanitizeFileName(String name) {
        if (name == null) return "daily_update.xlsx";
        String cleaned = name.replace("\\", "/");
        int idx = cleaned.lastIndexOf('/');
        return idx >= 0 ? cleaned.substring(idx + 1) : cleaned;
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "[]"; }
    }

    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<Map<String, Object>> parseJsonListMap(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private Map<String, Object> parseJsonObjMap(String json) {
        if (!StringUtils.hasText(json)) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }

    private List<Map<String, String>> computeMasterDiffs(
            Customer matched, CustomerRecoverySummary existingSum,
            String statusStr, BigDecimal masterColl, LocalDate masterCollDate,
            String dispoIn, String tcName, String traceReqIn, String traceAttIn, String tracedIn, String bucketUpper
    ) {
        List<Map<String, String>> diffs = new ArrayList<>();
        if (existingSum == null) {
            if (StringUtils.hasText(statusStr) || masterColl != null || StringUtils.hasText(dispoIn)) {
                diffs.add(diffItem("Summary Record", "None", "Initial status: " + nonBlankOrDefault(statusStr, nonBlankOrDefault(dispoIn, "Present"))));
            }
            return diffs;
        }
        compareTextDiff(diffs, "Payment Status", existingSum.getPaymentStatus(), statusStr);
        compareDecDiff(diffs, "Collection Amount", existingSum.getLatestCollectionAmount(), masterColl);
        compareDateDiff(diffs, "Collection Date", existingSum.getLatestCollectionDate(), masterCollDate);
        compareTextDiff(diffs, "Disposition", existingSum.getDispoStatus(), dispoIn);
        compareTextDiff(diffs, "Caller Name", existingSum.getLastCallerName(), tcName);
        compareTextDiff(diffs, "Tracing Required", existingSum.getTracingRequired(), traceReqIn);
        compareTextDiff(diffs, "Tracing Attempted", existingSum.getTracingAttempted(), traceAttIn);
        compareTextDiff(diffs, "Traced Status", existingSum.getTracedStatus(), tracedIn);
        if (StringUtils.hasText(bucketUpper) && !bucketUpper.equalsIgnoreCase(safeText(matched.getCdBucket1()))) {
            diffs.add(diffItem("CD Bucket", matched.getCdBucket1(), bucketUpper));
        }
        return diffs;
    }

    private void compareTextDiff(List<Map<String, String>> diffs, String field, String oldVal, String newVal) {
        if (!StringUtils.hasText(newVal)) return;
        String o = oldVal != null ? oldVal.trim() : "";
        String n = newVal.trim();
        if (!o.equalsIgnoreCase(n)) {
            diffs.add(diffItem(field, StringUtils.hasText(o) ? o : "—", n));
        }
    }

    private void compareDecDiff(List<Map<String, String>> diffs, String field, BigDecimal oldVal, BigDecimal newVal) {
        if (newVal == null) return;
        if (oldVal == null || oldVal.compareTo(newVal) != 0) {
            diffs.add(diffItem(field, oldVal != null ? oldVal.stripTrailingZeros().toPlainString() : "—",
                    newVal.stripTrailingZeros().toPlainString()));
        }
    }

    private void compareDateDiff(List<Map<String, String>> diffs, String field, LocalDate oldVal, LocalDate newVal) {
        if (newVal == null) return;
        if (!newVal.equals(oldVal)) {
            diffs.add(diffItem(field, oldVal != null ? oldVal.toString() : "—", newVal.toString()));
        }
    }

    private Map<String, String> diffItem(String field, String prev, String curr) {
        Map<String, String> d = new LinkedHashMap<>();
        d.put("field", field);
        d.put("previousValue", prev != null ? prev : "—");
        d.put("newValue", curr != null ? curr : "—");
        return d;
    }

    private void recordModDiffs(List<Map<String, Object>> modifications, String sheet, int rowNumber,
                                String identifier, String customerName, List<Map<String, String>> diffs) {
        for (Map<String, String> d : diffs) {
            if (modifications.size() >= 300) break;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("sheet", sheet);
            item.put("rowNumber", rowNumber);
            item.put("identifier", identifier != null ? identifier : "—");
            item.put("customerName", customerName != null ? customerName : "—");
            item.put("field", d.get("field"));
            item.put("previousValue", d.get("previousValue"));
            item.put("newValue", d.get("newValue"));
            modifications.add(item);
        }
    }

    private List<Map<String, Object>> detectOcbcReportChanges(
            List<Map<String, Object>> blocks,
            List<Map<String, Object>> modifications,
            StagingCounters counters
    ) {
        List<Map<String, Object>> reportChanges = new ArrayList<>();
        for (Map<String, Object> block : blocks) {
            LocalDate repDate = parseLocalDate(asString(block.get("reportDate")));
            if (repDate == null) continue;
            String state = asString(block.get("state"));
            List<Map<?, ?>> incomingRows = extractRowsList(block.get("rows"));
            OcbcPerformanceReport existing = ocbcReportRepository.findByReportDateAndIsCurrentTrueOrderByUploadedAtDesc(repDate).stream()
                    .filter(r -> (state == null && r.getState() == null) || (state != null && state.equalsIgnoreCase(r.getState())))
                    .findFirst().orElse(null);

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("reportDate", repDate.toString());
            entry.put("state", state);
            if (existing == null) {
                entry.put("status", "NEW");
                entry.put("diffCount", 0);
            } else {
                List<Map<String, String>> diffs = diffOcbcReportRows(existing.getRows(), incomingRows);
                if (diffs.isEmpty()) {
                    entry.put("status", "UNCHANGED");
                    entry.put("diffCount", 0);
                    counters.unchanged++;
                } else {
                    entry.put("status", "MODIFIED");
                    entry.put("existingVersion", existing.getVersionNumber());
                    entry.put("diffCount", diffs.size());
                    entry.put("diffs", diffs);
                    counters.modified += diffs.size();
                    recordModDiffs(modifications, "OCBC Daily Performance", 0, repDate.toString(),
                            state != null ? state : "All States", diffs);
                }
            }
            reportChanges.add(entry);
        }
        return reportChanges;
    }

    private List<Map<?, ?>> extractRowsList(Object raw) {
        if (!(raw instanceof List<?> list)) return List.of();
        List<Map<?, ?>> res = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> m) res.add(m);
        }
        return res;
    }

    private List<Map<String, String>> diffOcbcReportRows(List<OcbcPerformanceRow> existingRows, List<Map<?, ?>> incomingRows) {
        List<Map<String, String>> diffs = new ArrayList<>();
        Map<String, OcbcPerformanceRow> existingByCaller = new LinkedHashMap<>();
        for (OcbcPerformanceRow er : existingRows) {
            existingByCaller.put(safeText(er.getCallerName()).toLowerCase(Locale.ROOT) + "|" + safeText(er.getRowType()), er);
        }
        if (existingByCaller.size() != incomingRows.size()) {
            diffs.add(diffItem("Caller Row Count", String.valueOf(existingByCaller.size()), String.valueOf(incomingRows.size())));
        }
        for (Map<?, ?> ir : incomingRows) {
            String cname = asString(ir.get("callerName"));
            String rtype = nonBlankOrDefault(asString(ir.get("rowType")), "CALLER");
            OcbcPerformanceRow er = existingByCaller.get(safeText(cname).toLowerCase(Locale.ROOT) + "|" + rtype);
            if (er == null) {
                diffs.add(diffItem("Caller Added (" + cname + ")", "None", "Added"));
                continue;
            }
            compareIntField(diffs, cname + " Alloc #", er.getAllocationCount(), parseIntOrNull(asString(ir.get("allocationCount"))));
            compareDecAlways(diffs, cname + " Alloc Val", er.getAllocationValue(), parseDecOrNull(asString(ir.get("allocationValue"))));
            compareDecAlways(diffs, cname + " Target", er.getMonthTarget(), parseDecOrNull(asString(ir.get("monthTarget"))));
            compareIntField(diffs, cname + " MTD #", er.getMtdCollectionCount(), parseIntOrNull(asString(ir.get("mtdCollectionCount"))));
            compareDecAlways(diffs, cname + " MTD Val", er.getMtdCollectionValue(), parseDecOrNull(asString(ir.get("mtdCollectionValue"))));
            compareIntField(diffs, cname + " Today #", er.getTodayCollectionCount(), parseIntOrNull(asString(ir.get("todayCollectionCount"))));
            compareDecAlways(diffs, cname + " Today Val", er.getTodayCollectionValue(), parseDecOrNull(asString(ir.get("todayCollectionValue"))));
            compareDecAlways(diffs, cname + " PTP Stock Val", er.getPtpStockValue(), parseDecOrNull(asString(ir.get("ptpStockValue"))));
            compareDecAlways(diffs, cname + " ROR %", er.getRorPercent(), parseDecOrNull(asString(ir.get("rorPercent"))));
        }
        return diffs;
    }

    private List<Map<String, Object>> detectTrackerChanges(
            List<Map<String, Object>> trackerRows,
            List<Map<String, Object>> modifications,
            StagingCounters counters
    ) {
        List<Map<String, Object>> changes = new ArrayList<>();
        for (Map<String, Object> tm : trackerRows) {
            if ("TOTAL".equalsIgnoreCase(asString(tm.get("rowType")))) continue;
            LocalDate tDate = parseLocalDate(asString(tm.get("trackerDate")));
            if (tDate == null) continue;
            DailyCollectionTrackerEntry existing = trackerRepository.findByTrackerDateAndIsCurrentTrueOrderByVersionNumberDesc(tDate)
                    .stream().findFirst().orElse(null);

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("trackerDate", tDate.toString());
            if (existing == null) {
                entry.put("status", "NEW");
                entry.put("diffCount", 0);
            } else {
                List<Map<String, String>> diffs = diffTrackerRow(
                        existing,
                        parseIntOrNull(asString(tm.get("targetCount"))),
                        parseDecOrNull(asString(tm.get("targetValue"))),
                        toJson(tm.get("sourceCallerCounts")),
                        toJson(tm.get("sourceCallerValues")),
                        parseIntOrNull(asString(tm.get("totalCollectionCount"))),
                        parseDecOrNull(asString(tm.get("totalCollectionValue")))
                );
                if (diffs.isEmpty()) {
                    entry.put("status", "UNCHANGED");
                    entry.put("diffCount", 0);
                    counters.unchanged++;
                } else {
                    entry.put("status", "MODIFIED");
                    entry.put("existingVersion", existing.getVersionNumber());
                    entry.put("diffCount", diffs.size());
                    entry.put("diffs", diffs);
                    counters.modified += diffs.size();
                    recordModDiffs(modifications, "Daily Collection Tracker", 0, tDate.toString(), "MIS Tracker", diffs);
                }
            }
            changes.add(entry);
        }
        return changes;
    }

    private List<Map<String, String>> diffTrackerRow(
            DailyCollectionTrackerEntry existing,
            Integer tCount, BigDecimal tVal, String callerCountsJson, String callerValuesJson,
            Integer totCnt, BigDecimal totVal
    ) {
        List<Map<String, String>> diffs = new ArrayList<>();
        compareIntField(diffs, "Target #", existing.getTargetCount(), tCount);
        compareDecAlways(diffs, "Target Value", existing.getTargetValue(), tVal);
        compareIntField(diffs, "Total Collection #", existing.getTotalCollectionCount(), totCnt);
        compareDecAlways(diffs, "Total Collection Value", existing.getTotalCollectionValue(), totVal);

        Map<String, Object> oldCnts = parseJsonObjMap(existing.getSourceCallerCountsJson());
        Map<String, Object> newCnts = parseJsonObjMap(callerCountsJson);
        if (!oldCnts.equals(newCnts)) {
            diffs.add(diffItem("Caller Daily Counts", existing.getSourceCallerCountsJson(), callerCountsJson));
        }
        Map<String, Object> oldVals = parseJsonObjMap(existing.getSourceCallerValuesJson());
        Map<String, Object> newVals = parseJsonObjMap(callerValuesJson);
        if (!oldVals.equals(newVals)) {
            diffs.add(diffItem("Caller Daily Values", existing.getSourceCallerValuesJson(), callerValuesJson));
        }
        return diffs;
    }

    private void compareIntField(List<Map<String, String>> diffs, String field, Integer oldVal, Integer newVal) {
        if (oldVal == null && newVal == null) return;
        if (!java.util.Objects.equals(oldVal, newVal)) {
            diffs.add(diffItem(field, oldVal != null ? oldVal.toString() : "—", newVal != null ? newVal.toString() : "—"));
        }
    }

    private void compareDecAlways(List<Map<String, String>> diffs, String field, BigDecimal oldVal, BigDecimal newVal) {
        if (oldVal == null && newVal == null) return;
        if (oldVal == null || newVal == null || oldVal.compareTo(newVal) != 0) {
            diffs.add(diffItem(field,
                    oldVal != null ? oldVal.stripTrailingZeros().toPlainString() : "—",
                    newVal != null ? newVal.stripTrailingZeros().toPlainString() : "—"));
        }
    }

    private enum MatchStatus { MATCHED, UNMATCHED, AMBIGUOUS }
    private record MatchResult(MatchStatus status, Long dbId, String displayName, String reason) {}
    private record SheetGrid(String name, List<List<String>> rows, List<CellRangeAddress> mergedRegions) {}

    private static final class StagingCounters {
        int totalRows, updatedCustomers, newRecordsCreated, paymentUpdates, newPtps, newActivities, newBptps,
                duplicateSkipped, unmatchedCustomers, invalidRows, manualReview, unchanged, modified, newCount;
    }

    private record ResolvedDateAmount(LocalDate date, BigDecimal amount, boolean swapped) {}

    private static final class CallerAggregate {
        final String callerName;
        int allocationCount = 0;
        BigDecimal allocationValue = BigDecimal.ZERO;
        int masterPaidCount = 0;
        int masterCollRecordCount = 0;
        BigDecimal masterCollValue = BigDecimal.ZERO;
        int ptpCount = 0;
        int ptpSwappedCount = 0;
        BigDecimal ptpValue = BigDecimal.ZERO;
        final List<String> masterCollSamples = new ArrayList<>();
        final List<String> ptpSamples = new ArrayList<>();

        CallerAggregate(String callerName) { this.callerName = callerName; }

        void addMasterCollection(BigDecimal amt, String realId, String firstName, LocalDate dt) {
            this.masterCollRecordCount++;
            this.masterCollValue = this.masterCollValue.add(amt);
            if (masterCollSamples.size() < 5) {
                String label = StringUtils.hasText(firstName) ? firstName.trim() : (realId != null ? realId : "Row");
                masterCollSamples.add(label + " (" + amt.setScale(2, RoundingMode.HALF_UP)
                        + (dt != null ? " on " + dt : "") + ")");
            }
        }

        void addPtp(BigDecimal amt, String realId, String firstName, LocalDate dt, boolean swapped) {
            this.ptpCount++;
            if (swapped) this.ptpSwappedCount++;
            this.ptpValue = this.ptpValue.add(amt);
            if (ptpSamples.size() < 5) {
                String label = StringUtils.hasText(firstName) ? firstName.trim() : (realId != null ? realId : "Row");
                ptpSamples.add(label + " (" + amt.setScale(2, RoundingMode.HALF_UP)
                        + (dt != null ? " on " + dt : "") + ")");
            }
        }

        void addPayment(BigDecimal amt) {
            this.masterPaidCount++;
            this.masterCollValue = this.masterCollValue.add(amt);
        }

        String masterCollSummary() {
            if (masterCollRecordCount == 0) return "0 Master collection records";
            String base = masterCollRecordCount + " Master Coll$ record(s): " + String.join(", ", masterCollSamples);
            if (masterCollRecordCount > masterCollSamples.size()) {
                base += ", ... (+" + (masterCollRecordCount - masterCollSamples.size()) + " more)";
            }
            return base;
        }

        String ptpSummary() {
            if (ptpCount == 0) return "0 PTP records";
            String base = ptpCount + " PTP record(s)" + (ptpSwappedCount > 0 ? " [" + ptpSwappedCount + " swapped DATE/AMOUNT]" : "")
                    + ": " + String.join(", ", ptpSamples);
            if (ptpCount > ptpSamples.size()) {
                base += ", ... (+" + (ptpCount - ptpSamples.size()) + " more)";
            }
            return base;
        }
    }
}
