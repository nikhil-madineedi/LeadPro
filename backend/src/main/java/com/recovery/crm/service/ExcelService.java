package com.recovery.crm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recovery.crm.config.DuplicateImportException;
import com.recovery.crm.dto.CustomerSummaryDto;
import com.recovery.crm.dto.ExcelUploadResponseDto;
import com.recovery.crm.dto.ImportHistoryDto;
import com.recovery.crm.dto.RowErrorDto;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerAssignment;
import com.recovery.crm.entity.CustomerRecoverySummary;
import com.recovery.crm.entity.CustomerSourceData;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.ImportHistory;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSourceDataRepository;
import com.recovery.crm.repository.CustomerSpecifications;
import com.recovery.crm.repository.ImportHistoryRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import com.recovery.crm.security.AccessControlService;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExcelService {

    private static final Logger log = LoggerFactory.getLogger(ExcelService.class);
    private static final int BATCH_SIZE = 500;
    private static final int MAX_STORED_ERRORS = 500;
    private static final int PREVIEW_ROW_LIMIT = 15;
    private static final DateTimeFormatter ISO_DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final Set<String> ALLOWED_BUCKETS = Set.of("N1", "N2", "N3");

    private static final List<String> CANONICAL_HEADERS = Arrays.asList(
            "realid", "bank", "reporting_month", "customer_id", "first_name", "last_name", "occupation",
            "state", "city", "pincode", "app_latest_city", "blue_dart_address", "address",
            "primary_phone_no", "email", "alternate_phone_no_1", "alternate_phone_no_2",
            "alternate_phone_no_3", "alternate_phone_no_4", "alternate_phone_no_5",
            "month_tad", "month_start_enr", "month_mad", "credt_limit", "os_principal_monthend",
            "current_emi_lien_bal", "last_paid_amt", "final_stab_amt", "final_rb1_amt",
            "final_rb2_amt", "final_rb3_amt", "final_rb4_amt", "final_rb5_amt",
            "current_bill_date", "last_payment_date", "bill_date", "dpd_monthend",
            "reacteligible", "reactkey", "emieligible", "emibasis", "emiofferexpirydate", "reactexpirydate",
            "cd_bucket", "block_code_man", "block_code_sys", "block_code_card",
            "Agency December", "cd_bucket", "Retain", "Last Month Allocation",
            "Last Month Caller Name", "This Month", "app_login_latest"
    );

    private final CustomerRepository customerRepository;
    private final CustomerRecoverySummaryRepository summaryRepository;
    private final CustomerSourceDataRepository sourceDataRepository;
    private final CustomerAssignmentRepository assignmentRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final RegionRepository regionRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final CustomerMapper customerMapper;
    private final ObjectMapper objectMapper;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDirRoot;

    public ExcelService(CustomerRepository customerRepository,
                        CustomerRecoverySummaryRepository summaryRepository,
                        CustomerSourceDataRepository sourceDataRepository,
                        CustomerAssignmentRepository assignmentRepository,
                        ImportHistoryRepository importHistoryRepository,
                        RegionRepository regionRepository,
                        UserRegionAssignmentRepository userRegionAssignmentRepository,
                        CustomerMapper customerMapper,
                        ObjectMapper objectMapper,
                        AccessControlService accessControlService,
                        AuditService auditService) {
        this.customerRepository = customerRepository;
        this.summaryRepository = summaryRepository;
        this.sourceDataRepository = sourceDataRepository;
        this.assignmentRepository = assignmentRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.regionRepository = regionRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.customerMapper = customerMapper;
        this.objectMapper = objectMapper;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
    }

    @Transactional
    public ExcelUploadResponseDto importFile(MultipartFile file, boolean force) {
        validateFile(file);
        String fileName = sanitizeFileName(file.getOriginalFilename());
        try {
            return importBytes(file.getBytes(), fileName, force);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read uploaded file bytes.");
        }
    }

    @Transactional
    public ExcelUploadResponseDto importBytes(byte[] fileBytes, String rawFileName, boolean force) {
        accessControlService.assertHead();
        String fileName = sanitizeFileName(rawFileName);
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        Employee uploader = accessControlService.getCurrentEmployee();

        String fileHash = computeSha256(fileBytes);
        if (!force) {
            ImportHistory existingByHash = importHistoryRepository
                    .findFirstByFileHashAndImportStatusNotOrderByUploadDateDesc(fileHash, "FAILED")
                    .orElse(null);
            if (existingByHash != null) {
                throw new DuplicateImportException(
                        "This exact file ('" + existingByHash.getOriginalFileName() + "') was already imported on "
                                + existingByHash.getUploadDate() + ". Confirm to import again.",
                        existingByHash.getId(),
                        existingByHash.getOriginalFileName(),
                        existingByHash.getUploadDate()
                );
            }
            ImportHistory existingByName = importHistoryRepository
                    .findFirstByOriginalFileNameIgnoreCaseAndImportStatusNotOrderByUploadDateDesc(fileName, "FAILED")
                    .orElse(null);
            if (existingByName != null) {
                throw new DuplicateImportException(
                        "A monthly file named '" + fileName + "' was already imported on "
                                + existingByName.getUploadDate() + ". Confirm to import again.",
                        existingByName.getId(),
                        existingByName.getOriginalFileName(),
                        existingByName.getUploadDate()
                );
            }
        }

        ParsedSheet parsed;
        try (InputStream is = new ByteArrayInputStream(fileBytes)) {
            if (lowerName.endsWith(".csv")) {
                parsed = parseCsv(is);
            } else {
                parsed = parseExcel(is);
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to read uploaded file '{}': {}", fileName, ex.getMessage());
            throw new IllegalArgumentException("Unable to read the uploaded file. Please verify it is a valid .xlsx or .csv file.");
        }

        if (parsed.headers().isEmpty()) {
            throw new IllegalArgumentException("The uploaded file has no header row.");
        }

        List<String> originalHeaders = parsed.headers();
        List<ColumnBinding> bindings = buildColumnBindings(originalHeaders);
        List<String> displayHeaders = bindings.stream().map(ColumnBinding::displayLabel).toList();

        String storedPath = storeUploadedFile(fileBytes, fileName);

        ImportHistory history = new ImportHistory();
        history.setOriginalFileName(fileName);
        history.setStoredFilePath(storedPath);
        history.setUploadedByUser(uploader);
        history.setFileHash(fileHash);
        history.setFileSizeBytes((long) fileBytes.length);
        history.setUploadDate(LocalDateTime.now());
        history.setUploadedBy(uploader.getFullName());
        history.setTotalColumns(originalHeaders.size());
        history.setTotalRecords(0);
        history.setN1Count(0);
        history.setN2Count(0);
        history.setN3Count(0);
        history.setSuccessfulRecords(0);
        history.setExcludedRecords(0);
        history.setFailedRecords(0);
        history.setAutoAssignedRecords(0);
        history.setFlaggedRecords(0);
        history.setDuplicateSkippedRecords(0);
        history.setImportStatus("PROCESSING");
        history.setOriginalHeadersJson(toJsonQuietly(originalHeaders));
        history = importHistoryRepository.save(history);

        String headersJson = history.getOriginalHeadersJson();
        Map<String, Region> regionCache = new HashMap<>();
        regionRepository.findAll().forEach(r -> regionCache.put(r.getName().trim().toLowerCase(Locale.ROOT), r));

        boolean hasTcNameColumn = bindings.stream().anyMatch(b -> "tc_name".equals(b.targetField()));
        Set<String> existingDbCustomerIds = new HashSet<>(customerRepository.findAllLowerCustomerIds());
        Set<String> existingDbRealIds = new HashSet<>(customerRepository.findAllLowerRealIds());
        Set<String> seenInFileKeys = new HashSet<>();

        List<RowErrorDto> errors = new ArrayList<>();
        List<Customer> acceptedCustomers = new ArrayList<>();
        List<CustomerSummaryDto> previewRows = new ArrayList<>(PREVIEW_ROW_LIMIT);
        Map<Long, Set<String>> importRegionDistinctTcs = new LinkedHashMap<>();

        int totalRowsProcessed = 0;
        int n1Count = 0;
        int n2Count = 0;
        int n3Count = 0;
        int excludedCount = 0;
        int failedCount = 0;
        int duplicateSkippedCount = 0;

        for (ParsedRow rawRow : parsed.rows()) {
            if (isCompletelyBlank(rawRow.values())) {
                continue;
            }
            totalRowsProcessed++;

            List<RowErrorDto> rowErrors = new ArrayList<>();
            Customer customer = mapRowToCustomer(rawRow, bindings, history.getId(), rowErrors);

            if (!rowErrors.isEmpty()) {
                failedCount++;
                for (RowErrorDto err : rowErrors) {
                    if (errors.size() < MAX_STORED_ERRORS) {
                        errors.add(err);
                    }
                }
                continue;
            }

            // Filter strictly using the FIRST cd_bucket column (cdBucket1)
            String bucket1 = customer.getCdBucket1() != null
                    ? customer.getCdBucket1().trim().toUpperCase(Locale.ROOT)
                    : "";

            if (!ALLOWED_BUCKETS.contains(bucket1)) {
                excludedCount++;
                continue;
            }

            // Prevent duplicate customer records across imports and identical rows in the same file
            String cidNorm = normalizeKey(customer.getCustomerId());
            String ridNorm = normalizeKey(customer.getRealid());
            boolean duplicateInDb = (cidNorm != null && existingDbCustomerIds.contains(cidNorm))
                    || (cidNorm == null && ridNorm != null && existingDbRealIds.contains(ridNorm));
            String compositeKey = (cidNorm != null ? cidNorm : "") + "::" + (ridNorm != null ? ridNorm : "");
            boolean duplicateInFile = (cidNorm != null || ridNorm != null) && !seenInFileKeys.add(compositeKey);
            if (duplicateInDb || duplicateInFile) {
                duplicateSkippedCount++;
                continue;
            }

            customer.setCdBucket1(bucket1);
            Region resolvedRegion = resolveRegionForImportRow(customer, regionCache);
            customer.setRegion(resolvedRegion);
            switch (bucket1) {
                case "N1" -> n1Count++;
                case "N2" -> n2Count++;
                case "N3" -> n3Count++;
            }

            if (hasTcNameColumn && resolvedRegion != null && StringUtils.hasText(customer.getTcName())) {
                importRegionDistinctTcs
                        .computeIfAbsent(resolvedRegion.getId(), k -> new LinkedHashSet<>())
                        .add(normalizePersonName(customer.getTcName()));
            }

            acceptedCustomers.add(customer);
        }

        TcAssignmentOutcome tcOutcome = applyTcAutoAssignment(
                acceptedCustomers, hasTcNameColumn, importRegionDistinctTcs, history.getId()
        );

        for (int start = 0; start < acceptedCustomers.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, acceptedCustomers.size());
            saveBatchWithSummaries(acceptedCustomers.subList(start, end), previewRows, history, headersJson, uploader);
        }

        int successCount = n1Count + n2Count + n3Count;

        String status;
        if (totalRowsProcessed == 0) {
            status = "FAILED";
        } else if (failedCount == 0) {
            status = "COMPLETED";
        } else if (successCount == 0 && excludedCount == 0 && duplicateSkippedCount == 0) {
            status = "FAILED";
        } else {
            status = "COMPLETED_WITH_ERRORS";
        }

        history.setTotalRecords(totalRowsProcessed);
        history.setN1Count(n1Count);
        history.setN2Count(n2Count);
        history.setN3Count(n3Count);
        history.setSuccessfulRecords(successCount);
        history.setExcludedRecords(excludedCount);
        history.setFailedRecords(failedCount);
        history.setAutoAssignedRecords(tcOutcome.autoAssignedCount());
        history.setFlaggedRecords(tcOutcome.flaggedCount());
        history.setDuplicateSkippedRecords(duplicateSkippedCount);
        history.setImportStatus(status);
        history.setErrorSummaryJson(toJsonQuietly(errors));
        history = importHistoryRepository.save(history);

        auditService.record(
                uploader,
                "EXCEL_IMPORT",
                "ImportHistory",
                history.getId(),
                String.format("Imported '%s': total=%d, N1=%d, N2=%d, N3=%d, autoAssigned=%d, flagged=%d, duplicatesSkipped=%d, excluded=%d, failed=%d",
                        fileName, totalRowsProcessed, n1Count, n2Count, n3Count,
                        tcOutcome.autoAssignedCount(), tcOutcome.flaggedCount(), duplicateSkippedCount, excludedCount, failedCount)
        );

        log.info("Imported '{}' (id={}): total={}, selected={} (N1={}, N2={}, N3={}), autoAssigned={}, flagged={}, dupSkipped={}, excluded={}, failed={}",
                fileName, history.getId(), totalRowsProcessed, successCount, n1Count, n2Count, n3Count,
                tcOutcome.autoAssignedCount(), tcOutcome.flaggedCount(), duplicateSkippedCount, excludedCount, failedCount);

        ExcelUploadResponseDto response = new ExcelUploadResponseDto();
        response.setImportId(history.getId());
        response.setFileName(history.getOriginalFileName());
        response.setUploadDate(history.getUploadDate());
        response.setTotalRecords(totalRowsProcessed);
        response.setN1Count(n1Count);
        response.setN2Count(n2Count);
        response.setN3Count(n3Count);
        response.setSuccessfulRecords(successCount);
        response.setExcludedRecords(excludedCount);
        response.setFailedRecords(failedCount);
        response.setAutoAssignedCount(tcOutcome.autoAssignedCount());
        response.setFlaggedCount(tcOutcome.flaggedCount());
        response.setDuplicateSkippedCount(duplicateSkippedCount);
        response.setTotalColumns(originalHeaders.size());
        response.setImportStatus(status);
        response.setDetectedHeaders(originalHeaders);
        response.setDisplayHeaders(displayHeaders);
        response.setErrors(errors);
        response.setPreviewRows(previewRows);
        response.setRegionTcMappings(tcOutcome.regionTcMappings());
        response.setAssignmentIssues(tcOutcome.assignmentIssues());
        return response;
    }

    private void saveBatchWithSummaries(List<Customer> batch,
                                        List<CustomerSummaryDto> previewRows,
                                        ImportHistory history,
                                        String headersJson,
                                        Employee uploader) {
        List<Customer> saved = customerRepository.saveAll(batch);
        List<CustomerRecoverySummary> summaries = new ArrayList<>(saved.size());
        List<CustomerSourceData> sourceRows = new ArrayList<>(saved.size());
        List<CustomerAssignment> assignments = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Customer c : saved) {
            CustomerRecoverySummary s = new CustomerRecoverySummary();
            s.setCustomer(c);
            s.setRegion(c.getRegion());
            s.setLatestRecoveryStatus("Pending Contact");
            if (StringUtils.hasText(c.getTcName())) {
                s.setLastCallerName(c.getTcName().trim());
            } else if (StringUtils.hasText(c.getLastMonthCallerName())) {
                s.setLastCallerName(c.getLastMonthCallerName().trim());
            }

            if (c.getAutoAssignEmployee() != null) {
                Employee targetRh = c.getAutoAssignEmployee();
                s.setAssignedRegionalHead(targetRh);
                s.setAssignedRegionalHeadName(targetRh.getFullName());
                s.setAssignmentFlag("AUTO_ASSIGNED_RH");
                s.setAssignmentFlagReason(null);

                CustomerAssignment ca = new CustomerAssignment();
                ca.setCustomer(c);
                ca.setRegion(c.getRegion() != null ? c.getRegion() : targetRh.getRegion());
                ca.setEmployee(targetRh);
                ca.setAssignedById(uploader.getId());
                ca.setAssignedByName(uploader.getFullName());
                ca.setAssignedAt(now);
                ca.setAssignmentStatus("ACTIVE");
                ca.setActive(true);
                ca.setRemarks("Auto-assigned to Regional Head for region: "
                        + (c.getRegion() != null ? c.getRegion().getName() : "N/A"));
                assignments.add(ca);
            } else {
                s.setAssignedRegionalHead(null);
                s.setAssignedRegionalHeadName(null);
                s.setAssignmentFlag(c.getAutoAssignFlag() != null ? c.getAutoAssignFlag() : "FLAGGED_UNASSIGNED");
                s.setAssignmentFlagReason(c.getAutoAssignReason());
            }
            summaries.add(s);

            CustomerSourceData src = new CustomerSourceData();
            src.setCustomer(c);
            src.setImportHistory(history);
            src.setHeadersJson(headersJson);
            src.setRowValuesJson(c.getRawRowJson() != null ? c.getRawRowJson() : "[]");
            sourceRows.add(src);

            if (previewRows.size() < PREVIEW_ROW_LIMIT) {
                previewRows.add(customerMapper.toSummaryDto(c, s));
            }
        }
        summaryRepository.saveAll(summaries);
        sourceDataRepository.saveAll(sourceRows);
        if (!assignments.isEmpty()) {
            assignmentRepository.saveAll(assignments);
        }
    }

    private TcAssignmentOutcome applyTcAutoAssignment(List<Customer> customers,
                                                      boolean hasTcNameColumn,
                                                      Map<Long, Set<String>> importRegionDistinctTcs,
                                                      Long importId) {
        List<Map<String, Object>> mappingRows = new ArrayList<>();
        List<Map<String, Object>> issueRows = new ArrayList<>();

        // Automatically assign each customer to the Regional Head mapped to their resolved Region (no hardcoding)
        Map<Long, List<Employee>> regionToActiveHeads = new HashMap<>();
        for (Region reg : regionRepository.findAll()) {
            List<Employee> heads = userRegionAssignmentRepository.findByRegionIdAndActiveTrue(reg.getId()).stream()
                    .map(UserRegionAssignment::getUser)
                    .filter(u -> u != null && u.isActive() && u.getRole() == Employee.Role.REGIONAL_HEAD)
                    .toList();
            regionToActiveHeads.put(reg.getId(), heads);
        }

        Set<Long> recordedMappingsForRegions = new LinkedHashSet<>();
        int autoAssignedCount = 0;
        int flaggedCount = 0;

        for (Customer c : customers) {
            Region region = c.getRegion();
            if (region == null) {
                flagCustomerForCorrection(c, "FLAGGED_MISSING_REGION",
                        "Customer location/region could not be identified from Excel; flagged for manual review.", issueRows);
                flaggedCount++;
                continue;
            }

            List<Employee> heads = regionToActiveHeads.getOrDefault(region.getId(), List.of());
            if (heads.isEmpty()) {
                flagCustomerForCorrection(c, "FLAGGED_NO_REGIONAL_HEAD",
                        "No active Regional Head mapped to region '" + region.getName() + "'. Map a Regional Head and sync.",
                        issueRows);
                flaggedCount++;
                continue;
            }
            if (heads.size() > 1) {
                flagCustomerForCorrection(c, "FLAGGED_AMBIGUOUS_REGIONAL_HEAD",
                        "Multiple Regional Heads are mapped to region '" + region.getName() + "'. Resolve mapping ambiguity.",
                        issueRows);
                flaggedCount++;
                continue;
            }

            Employee matchedRh = heads.get(0);
            if (recordedMappingsForRegions.add(region.getId())) {
                Map<String, Object> mRow = new LinkedHashMap<>();
                mRow.put("regionId", region.getId());
                mRow.put("regionName", region.getName());
                mRow.put("regionalHeadId", matchedRh.getId());
                mRow.put("regionalHeadName", matchedRh.getFullName());
                mRow.put("employeeId", matchedRh.getId());
                mRow.put("employeeName", matchedRh.getFullName());
                mRow.put("tcName", c.getTcName());
                mappingRows.add(mRow);
            }

            c.setAutoAssignEmployee(matchedRh);
            c.setAutoAssignFlag("AUTO_ASSIGNED_RH");
            c.setAutoAssignReason(null);
            autoAssignedCount++;
        }

        return new TcAssignmentOutcome(autoAssignedCount, flaggedCount, mappingRows, issueRows);
    }

    private void flagCustomerForCorrection(Customer c,
                                           String flagCode,
                                           String reason,
                                           List<Map<String, Object>> issueRows) {
        c.setAutoAssignEmployee(null);
        c.setAutoAssignFlag(flagCode);
        c.setAutoAssignReason(reason);

        if (issueRows.size() < 200) {
            Map<String, Object> issue = new LinkedHashMap<>();
            issue.put("rowNumber", c.getRowNumber());
            issue.put("customerId", c.getCustomerId());
            issue.put("customerName", ((c.getFirstName() != null ? c.getFirstName() : "") + " "
                    + (c.getLastName() != null ? c.getLastName() : "")).trim());
            issue.put("regionName", c.getRegion() != null ? c.getRegion().getName() : null);
            issue.put("tcName", c.getTcName());
            issue.put("flag", flagCode);
            issue.put("reason", reason);
            issueRows.add(issue);
        }
    }

    private Region resolveRegionForImportRow(Customer customer, Map<String, Region> cache) {
        if (StringUtils.hasText(customer.getImportedRegionHint())) {
            return resolveOrCreateRegion(customer.getImportedRegionHint(), cache, "region");
        }
        if (StringUtils.hasText(customer.getCity())) {
            String cityKey = customer.getCity().trim().toLowerCase(Locale.ROOT);
            if (cache.containsKey(cityKey)) {
                return cache.get(cityKey);
            }
        }
        return resolveOrCreateRegion(customer.getState(), cache, "state");
    }

    private Region resolveOrCreateRegion(String name, Map<String, Region> cache, String sourceKind) {
        if (!StringUtils.hasText(name)) {
            return null;
        }
        String clean = name.trim();
        String key = clean.toLowerCase(Locale.ROOT);
        if (cache.containsKey(key)) {
            return cache.get(key);
        }
        Region region = regionRepository.findByNameIgnoreCase(clean).orElseGet(() -> {
            Region r = new Region();
            r.setName(clean);
            r.setDescription("Auto-created from bank import " + sourceKind + ": " + clean);
            r.setStatus(Region.Status.ACTIVE);
            return regionRepository.save(r);
        });
        cache.put(key, region);
        return region;
    }

    private String normalizePersonName(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private String normalizeKey(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    private String storeUploadedFile(byte[] bytes, String fileName) {
        try {
            Path uploadDir = Paths.get(uploadDirRoot);
            Files.createDirectories(uploadDir);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path target = uploadDir.resolve(timestamp + "_" + fileName);
            Files.write(target, bytes);
            return target.toString();
        } catch (IOException ex) {
            log.warn("Could not archive uploaded file '{}': {}", fileName, ex.getMessage());
            return null;
        }
    }

    public Map<String, Object> previewValidationCounts(byte[] fileBytes, String fileName) {
        String lower = sanitizeFileName(fileName).toLowerCase(Locale.ROOT);
        ParsedSheet parsed;
        try (InputStream is = new ByteArrayInputStream(fileBytes)) {
            parsed = lower.endsWith(".csv") ? parseCsv(is) : parseExcel(is);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to inspect attachment: " + fileName);
        }
        int firstCdCol = -1;
        int secondCdCol = -1;
        for (int i = 0; i < parsed.headers().size(); i++) {
            String norm = normalizeHeader(parsed.headers().get(i));
            if ("cd_bucket".equals(norm) || "cdbucket".equals(norm)) {
                if (firstCdCol == -1) firstCdCol = i;
                else if (secondCdCol == -1) secondCdCol = i;
            }
        }
        int total = 0, n1 = 0, n2 = 0, n3 = 0, excluded = 0;
        for (ParsedRow row : parsed.rows()) {
            if (isCompletelyBlank(row.values())) continue;
            total++;
            String b1 = (firstCdCol >= 0 && firstCdCol < row.values().size() && row.values().get(firstCdCol) != null)
                    ? row.values().get(firstCdCol).trim().toUpperCase(Locale.ROOT)
                    : "";
            switch (b1) {
                case "N1" -> n1++;
                case "N2" -> n2++;
                case "N3" -> n3++;
                default -> excluded++;
            }
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRows", total);
        summary.put("n1", n1);
        summary.put("n2", n2);
        summary.put("n3", n3);
        summary.put("selected", n1 + n2 + n3);
        summary.put("excluded", excluded);
        summary.put("firstCdBucketCol", firstCdCol);
        summary.put("secondCdBucketCol", secondCdCol);
        return summary;
    }

    @Transactional(readOnly = true)
    public List<ImportHistoryDto> getImportHistory() {
        return importHistoryRepository.findAllByOrderByUploadDateDesc().stream()
                .map(customerMapper::toImportHistoryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportCustomersToExcel(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            List<Long> ids,
            String sortBy,
            String sortDir
    ) {
        Sort sort = CustomerService.buildSafeSort(sortBy, sortDir);
        List<Long> scopedIds = accessControlService.getScopedEmployeeIds();
        Specification<Customer> spec = CustomerSpecifications.withFilters(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                employeeId, recoveryStatus, followUpDate, scopedIds, ids
        );
        List<Customer> customers = customerRepository.findAll(spec, sort);
        return buildBankOriginalWorkbook(customers);
    }

    public byte[] buildBankOriginalWorkbook(List<Customer> customers) {
        Set<Long> importIds = customers.stream()
                .map(Customer::getImportId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<String> exportHeaders = null;
        boolean useRawImportLayout = false;

        if (importIds.size() == 1) {
            Long singleImportId = importIds.iterator().next();
            ImportHistory history = importHistoryRepository.findById(singleImportId).orElse(null);
            if (history != null) {
                List<String> orig = customerMapper.parseStringList(history.getOriginalHeadersJson());
                if (!orig.isEmpty()) {
                    exportHeaders = orig;
                    useRawImportLayout = true;
                }
            }
        }

        if (exportHeaders == null) {
            exportHeaders = buildUnifiedExportHeaders(customers);
        }

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(200);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            workbook.setCompressTempFiles(true);
            Sheet sheet = workbook.createSheet("Customers");

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < exportHeaders.size(); col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(exportHeaders.get(col));
                cell.setCellStyle(headerStyle);
            }

            for (int r = 0; r < customers.size(); r++) {
                Customer customer = customers.get(r);
                Row row = sheet.createRow(r + 1);

                if (useRawImportLayout) {
                    List<String> rawValues = customerMapper.parseStringList(customer.getRawRowJson());
                    for (int col = 0; col < exportHeaders.size(); col++) {
                        String val = col < rawValues.size() ? rawValues.get(col) : null;
                        writeExportCell(row, col, exportHeaders.get(col), val);
                    }
                } else {
                    writeCanonicalRow(row, customer, exportHeaders);
                }
            }

            workbook.write(out);
            workbook.dispose();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate Excel export.", ex);
        }
    }

    private void writeExportCell(Row row, int colIdx, String headerName, String value) {
        Cell cell = row.createCell(colIdx);
        if (!StringUtils.hasText(value)) {
            cell.setBlank();
            return;
        }
        String norm = normalizeHeader(headerName);
        if (isNumericExportColumn(norm)) {
            try {
                cell.setCellValue(Double.parseDouble(value.replace(",", "")));
                return;
            } catch (NumberFormatException ignored) {
                // Fallback to text if non-numeric
            }
        }
        cell.setCellValue(value);
    }

    private void writeCanonicalRow(Row row, Customer c, List<String> headers) {
        Map<String, String> extras = customerMapper.parseExtraFields(c.getExtraFieldsJson());
        int cdBucketCount = 0;
        for (int col = 0; col < headers.size(); col++) {
            String h = headers.get(col);
            String norm = normalizeHeader(h);
            String val;
            if ("cd_bucket".equals(norm)) {
                cdBucketCount++;
                val = (cdBucketCount == 1) ? c.getCdBucket1() : c.getCdBucket2();
            } else {
                val = getStandardFieldAsString(c, norm);
                if (val == null && extras.containsKey(h)) {
                    val = extras.get(h);
                }
            }
            writeExportCell(row, col, h, val);
        }
    }

    private List<String> buildUnifiedExportHeaders(List<Customer> customers) {
        List<String> headers = new ArrayList<>(CANONICAL_HEADERS);
        Set<String> extraKeys = new LinkedHashSet<>();
        for (Customer c : customers) {
            Map<String, String> extras = customerMapper.parseExtraFields(c.getExtraFieldsJson());
            extraKeys.addAll(extras.keySet());
        }
        headers.addAll(extraKeys);
        return headers;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a non-empty .xlsx or .csv file to upload.");
        }
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Uploaded file name is missing.");
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".xlsx") && !lower.endsWith(".csv")) {
            throw new IllegalArgumentException("Invalid file type. Only .xlsx and .csv files are supported.");
        }
    }

    private String sanitizeFileName(String original) {
        if (original == null) {
            return "upload.xlsx";
        }
        String cleaned = original.replace("\\", "/");
        int slashIdx = cleaned.lastIndexOf('/');
        return slashIdx >= 0 ? cleaned.substring(slashIdx + 1) : cleaned;
    }

    private String computeSha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (Exception e) {
            return "";
        }
    }

    private ParsedSheet parseExcel(InputStream inputStream) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException("The Excel workbook contains no sheets.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
                if ("master".equalsIgnoreCase(workbook.getSheetName(s).trim())) {
                    sheet = workbook.getSheetAt(s);
                    break;
                }
            }
            int firstRowNum = sheet.getFirstRowNum();
            int lastRowNum = sheet.getLastRowNum();
            if (lastRowNum < firstRowNum) {
                throw new IllegalArgumentException("The Excel sheet is empty.");
            }

            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(firstRowNum);
            if (headerRow == null) {
                throw new IllegalArgumentException("Header row is missing in the Excel sheet.");
            }

            int colCount = headerRow.getLastCellNum();
            if (colCount <= 0) {
                throw new IllegalArgumentException("No columns detected in the Excel header row.");
            }

            List<String> headers = new ArrayList<>(colCount);
            for (int c = 0; c < colCount; c++) {
                Cell cell = headerRow.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                String headerVal = extractCellValue(cell, formatter, false);
                headers.add(StringUtils.hasText(headerVal) ? headerVal.trim() : "Column_" + (c + 1));
            }

            while (!headers.isEmpty() && headers.get(headers.size() - 1).startsWith("Column_")) {
                Cell tail = headerRow.getCell(headers.size() - 1, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                if (tail == null) {
                    headers.remove(headers.size() - 1);
                } else {
                    break;
                }
            }

            int effectiveColCount = headers.size();
            List<ParsedRow> rows = new ArrayList<>();
            for (int r = firstRowNum + 1; r <= lastRowNum; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                List<String> values = new ArrayList<>(effectiveColCount);
                for (int c = 0; c < effectiveColCount; c++) {
                    Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    values.add(extractCellValue(cell, formatter, true));
                }
                rows.add(new ParsedRow(r + 1, values));
            }

            return new ParsedSheet(headers, rows);
        }
    }

    private String extractCellValue(Cell cell, DataFormatter formatter, boolean normalizeDate) {
        if (cell == null) {
            return null;
        }
        CellType effectiveType = cell.getCellType();
        if (effectiveType == CellType.FORMULA) {
            effectiveType = cell.getCachedFormulaResultType();
        }

        if (effectiveType == CellType.BLANK || effectiveType == CellType.ERROR) {
            return null;
        }
        if (effectiveType == CellType.BOOLEAN) {
            return String.valueOf(cell.getBooleanCellValue());
        }
        if (effectiveType == CellType.NUMERIC) {
            if (normalizeDate && DateUtil.isCellDateFormatted(cell)) {
                LocalDate date = cell.getLocalDateTimeCellValue().toLocalDate();
                return date.format(ISO_DATE_FMT);
            }
            BigDecimal bd = BigDecimal.valueOf(cell.getNumericCellValue());
            return bd.stripTrailingZeros().toPlainString();
        }
        String text = formatter.formatCellValue(cell);
        return text != null ? text.trim() : null;
    }

    private ParsedSheet parseCsv(InputStream inputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            List<String> logicalLines = new ArrayList<>();
            String line;
            StringBuilder current = new StringBuilder();
            boolean inQuotes = false;

            while ((line = reader.readLine()) != null) {
                if (logicalLines.isEmpty() && current.isEmpty() && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (!current.isEmpty()) {
                    current.append("\n");
                }
                current.append(line);
                for (int i = 0; i < line.length(); i++) {
                    if (line.charAt(i) == '"') {
                        inQuotes = !inQuotes;
                    }
                }
                if (!inQuotes) {
                    logicalLines.add(current.toString());
                    current.setLength(0);
                }
            }
            if (!current.isEmpty()) {
                logicalLines.add(current.toString());
            }

            if (logicalLines.isEmpty()) {
                throw new IllegalArgumentException("The CSV file is empty.");
            }

            List<String> headers = parseCsvLine(logicalLines.get(0));
            for (int i = 0; i < headers.size(); i++) {
                if (!StringUtils.hasText(headers.get(i))) {
                    headers.set(i, "Column_" + (i + 1));
                } else {
                    headers.set(i, headers.get(i).trim());
                }
            }

            List<ParsedRow> rows = new ArrayList<>();
            for (int r = 1; r < logicalLines.size(); r++) {
                List<String> rawValues = parseCsvLine(logicalLines.get(r));
                List<String> padded = new ArrayList<>(headers.size());
                for (int c = 0; c < headers.size(); c++) {
                    String val = c < rawValues.size() ? rawValues.get(c) : null;
                    padded.add(StringUtils.hasText(val) ? val.trim() : null);
                }
                rows.add(new ParsedRow(r + 1, padded));
            }
            return new ParsedSheet(headers, rows);
        }
    }

    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(sb.toString());
                    sb.setLength(0);
                } else {
                    sb.append(ch);
                }
            }
        }
        fields.add(sb.toString());
        return fields;
    }

    private boolean isCompletelyBlank(List<String> values) {
        for (String v : values) {
            if (StringUtils.hasText(v)) {
                return false;
            }
        }
        return true;
    }

    private List<ColumnBinding> buildColumnBindings(List<String> originalHeaders) {
        List<ColumnBinding> bindings = new ArrayList<>(originalHeaders.size());
        int cdBucketCounter = 0;
        Map<String, Integer> extraKeyCounts = new HashMap<>();

        for (int i = 0; i < originalHeaders.size(); i++) {
            String original = originalHeaders.get(i);
            String norm = normalizeHeader(original);

            if ("cd_bucket".equals(norm) || "cdbucket".equals(norm)) {
                cdBucketCounter++;
                if (cdBucketCounter == 1) {
                    bindings.add(new ColumnBinding(i, original, "cd_bucket_1", "cd_bucket (First CD Bucket)"));
                } else if (cdBucketCounter == 2) {
                    bindings.add(new ColumnBinding(i, original, "cd_bucket_2", "cd_bucket (Second CD Bucket)"));
                } else {
                    String extraKey = original + " (#" + cdBucketCounter + ")";
                    bindings.add(new ColumnBinding(i, original, "extra:" + extraKey, extraKey));
                }
                continue;
            }

            String targetField = resolveCanonicalFieldKey(norm);
            if (targetField != null) {
                bindings.add(new ColumnBinding(i, original, targetField, original));
            } else {
                int count = extraKeyCounts.merge(original, 1, Integer::sum);
                String extraKey = count == 1 ? original : original + " (#" + count + ")";
                bindings.add(new ColumnBinding(i, original, "extra:" + extraKey, extraKey));
            }
        }
        return bindings;
    }

    private Customer mapRowToCustomer(ParsedRow rawRow,
                                      List<ColumnBinding> bindings,
                                      Long importId,
                                      List<RowErrorDto> rowErrors) {
        Customer c = new Customer();
        c.setImportId(importId);
        c.setRowNumber(rawRow.rowNumber());

        Map<String, String> extraFields = new LinkedHashMap<>();
        List<String> values = rawRow.values();

        for (ColumnBinding binding : bindings) {
            String val = binding.index() < values.size() ? values.get(binding.index()) : null;
            val = cleanNullPlaceholder(val);
            String target = binding.targetField();

            if (target.startsWith("extra:")) {
                if (val != null) {
                    extraFields.put(target.substring("extra:".length()), val);
                }
                continue;
            }

            applyField(c, target, val, rawRow.rowNumber(), binding.originalHeader(), rowErrors);
        }

        if (!StringUtils.hasText(c.getCustomerId())
                && !StringUtils.hasText(c.getRealid())
                && !StringUtils.hasText(c.getFirstName())
                && !StringUtils.hasText(c.getPrimaryPhoneNo())) {
            rowErrors.add(new RowErrorDto(
                    rawRow.rowNumber(),
                    "customer_id",
                    "Row is missing customer_id, realid, first_name, and primary_phone_no."
            ));
        }

        if (!extraFields.isEmpty()) {
            c.setExtraFieldsJson(toJsonQuietly(extraFields));
        }
        c.setRawRowJson(toJsonQuietly(values));
        return c;
    }

    private void applyField(Customer c, String target, String val, int rowNumber,
                            String colHeader, List<RowErrorDto> rowErrors) {
        switch (target) {
            case "realid" -> c.setRealid(val);
            case "bank" -> c.setBank(val);
            case "reporting_month" -> c.setReportingMonth(val);
            case "customer_id" -> c.setCustomerId(val);
            case "first_name" -> c.setFirstName(val);
            case "last_name" -> c.setLastName(val);
            case "occupation" -> c.setOccupation(val);
            case "state" -> c.setState(val);
            case "city" -> c.setCity(val);
            case "pincode" -> c.setPincode(val);
            case "app_latest_city" -> c.setAppLatestCity(val);
            case "blue_dart_address" -> c.setBlueDartAddress(val);
            case "address" -> c.setAddress(val);
            case "primary_phone_no" -> c.setPrimaryPhoneNo(val);
            case "email" -> c.setEmail(val);
            case "alternate_phone_no_1" -> c.setAlternatePhoneNo1(val);
            case "alternate_phone_no_2" -> c.setAlternatePhoneNo2(val);
            case "alternate_phone_no_3" -> c.setAlternatePhoneNo3(val);
            case "alternate_phone_no_4" -> c.setAlternatePhoneNo4(val);
            case "alternate_phone_no_5" -> c.setAlternatePhoneNo5(val);
            case "month_tad" -> c.setMonthTad(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "month_start_enr" -> c.setMonthStartEnr(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "month_mad" -> c.setMonthMad(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "credt_limit" -> c.setCredtLimit(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "os_principal_monthend" -> c.setOsPrincipalMonthend(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "current_emi_lien_bal" -> c.setCurrentEmiLienBal(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "last_paid_amt" -> c.setLastPaidAmt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_stab_amt" -> c.setFinalStabAmt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_rb1_amt" -> c.setFinalRb1Amt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_rb2_amt" -> c.setFinalRb2Amt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_rb3_amt" -> c.setFinalRb3Amt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_rb4_amt" -> c.setFinalRb4Amt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "final_rb5_amt" -> c.setFinalRb5Amt(parseDecimal(val, rowNumber, colHeader, rowErrors));
            case "current_bill_date" -> c.setCurrentBillDate(val);
            case "last_payment_date" -> c.setLastPaymentDate(val);
            case "bill_date" -> c.setBillDate(val);
            case "dpd_monthend" -> c.setDpdMonthend(parseInteger(val, rowNumber, colHeader, rowErrors));
            case "reacteligible" -> c.setReacteligible(val);
            case "reactkey" -> c.setReactkey(val);
            case "emieligible" -> c.setEmieligible(val);
            case "emibasis" -> c.setEmibasis(val);
            case "emiofferexpirydate" -> c.setEmiofferexpirydate(val);
            case "reactexpirydate" -> c.setReactexpirydate(val);
            case "cd_bucket_1" -> c.setCdBucket1(val);
            case "block_code_man" -> c.setBlockCodeMan(val);
            case "block_code_sys" -> c.setBlockCodeSys(val);
            case "block_code_card" -> c.setBlockCodeCard(val);
            case "agency_december" -> c.setAgencyDecember(val);
            case "cd_bucket_2" -> c.setCdBucket2(val);
            case "retain" -> c.setRetain(val);
            case "last_month_allocation" -> c.setLastMonthAllocation(val);
            case "last_month_caller_name" -> c.setLastMonthCallerName(val);
            case "tc_name" -> c.setTcName(val);
            case "region_hint" -> c.setImportedRegionHint(val);
            case "this_month" -> c.setThisMonth(val);
            case "app_login_latest" -> c.setAppLoginLatest(val);
            default -> { }
        }
    }

    private BigDecimal parseDecimal(String val, int rowNumber, String colHeader, List<RowErrorDto> rowErrors) {
        if (!StringUtils.hasText(val)) {
            return null;
        }
        String cleaned = val.replaceAll("[₹$,\\s]", "");
        if (!StringUtils.hasText(cleaned) || "-".equals(cleaned)) {
            return null;
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            rowErrors.add(new RowErrorDto(rowNumber, colHeader, "Invalid decimal amount: '" + val + "'"));
            return null;
        }
    }

    private Integer parseInteger(String val, int rowNumber, String colHeader, List<RowErrorDto> rowErrors) {
        if (!StringUtils.hasText(val)) {
            return null;
        }
        String cleaned = val.replaceAll("[,\\s]", "");
        if (!StringUtils.hasText(cleaned) || "-".equals(cleaned)) {
            return null;
        }
        try {
            return new BigDecimal(cleaned).intValueExact();
        } catch (Exception ex) {
            rowErrors.add(new RowErrorDto(rowNumber, colHeader, "Invalid integer value: '" + val + "'"));
            return null;
        }
    }

    private String cleanNullPlaceholder(String val) {
        if (!StringUtils.hasText(val)) {
            return null;
        }
        String trimmed = val.trim();
        if ("NULL".equalsIgnoreCase(trimmed) || "N/A".equalsIgnoreCase(trimmed)
                || "NA".equalsIgnoreCase(trimmed) || "NONE".equalsIgnoreCase(trimmed)
                || "#N/A".equalsIgnoreCase(trimmed) || "#DIV/0!".equalsIgnoreCase(trimmed)
                || "#VALUE!".equalsIgnoreCase(trimmed) || "#REF!".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private String normalizeHeader(String header) {
        if (header == null) {
            return "";
        }
        return header.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\s\\-]+", "_");
    }

    private String resolveCanonicalFieldKey(String norm) {
        return switch (norm) {
            case "realid", "real_id" -> "realid";
            case "bank" -> "bank";
            case "reporting_month" -> "reporting_month";
            case "customer_id" -> "customer_id";
            case "first_name" -> "first_name";
            case "last_name" -> "last_name";
            case "occupation" -> "occupation";
            case "state" -> "state";
            case "city" -> "city";
            case "pincode", "pin_code" -> "pincode";
            case "app_latest_city" -> "app_latest_city";
            case "blue_dart_address" -> "blue_dart_address";
            case "address" -> "address";
            case "primary_phone_no", "primary_phone" -> "primary_phone_no";
            case "email" -> "email";
            case "alternate_phone_no_1" -> "alternate_phone_no_1";
            case "alternate_phone_no_2" -> "alternate_phone_no_2";
            case "alternate_phone_no_3" -> "alternate_phone_no_3";
            case "alternate_phone_no_4" -> "alternate_phone_no_4";
            case "alternate_phone_no_5" -> "alternate_phone_no_5";
            case "month_tad" -> "month_tad";
            case "month_start_enr" -> "month_start_enr";
            case "month_mad" -> "month_mad";
            case "credt_limit", "credit_limit" -> "credt_limit";
            case "os_principal_monthend" -> "os_principal_monthend";
            case "current_emi_lien_bal" -> "current_emi_lien_bal";
            case "last_paid_amt" -> "last_paid_amt";
            case "final_stab_amt" -> "final_stab_amt";
            case "final_rb1_amt" -> "final_rb1_amt";
            case "final_rb2_amt" -> "final_rb2_amt";
            case "final_rb3_amt" -> "final_rb3_amt";
            case "final_rb4_amt" -> "final_rb4_amt";
            case "final_rb5_amt" -> "final_rb5_amt";
            case "current_bill_date" -> "current_bill_date";
            case "last_payment_date" -> "last_payment_date";
            case "bill_date" -> "bill_date";
            case "dpd_monthend" -> "dpd_monthend";
            case "reacteligible", "react_eligible" -> "reacteligible";
            case "reactkey", "react_key" -> "reactkey";
            case "emieligible", "emi_eligible" -> "emieligible";
            case "emibasis", "emi_basis" -> "emibasis";
            case "emiofferexpirydate", "emi_offer_expiry_date" -> "emiofferexpirydate";
            case "reactexpirydate", "react_expiry_date" -> "reactexpirydate";
            case "first_cd_bucket", "bank_cd_bucket" -> "cd_bucket_1";
            case "block_code_man" -> "block_code_man";
            case "block_code_sys" -> "block_code_sys";
            case "block_code_card" -> "block_code_card";
            case "agency_december" -> "agency_december";
            case "second_cd_bucket", "agency_cd_bucket" -> "cd_bucket_2";
            case "retain" -> "retain";
            case "last_month_allocation" -> "last_month_allocation";
            case "last_month_caller_name" -> "last_month_caller_name";
            case "tc_name", "tcname", "telecaller_name", "telecaller", "tc", "caller_name", "caller" -> "tc_name";
            case "region", "region_name", "zone", "location", "customer_location" -> "region_hint";
            case "this_month" -> "this_month";
            case "app_login_latest" -> "app_login_latest";
            default -> null;
        };
    }

    private String getStandardFieldAsString(Customer c, String norm) {
        return switch (norm) {
            case "realid", "real_id" -> c.getRealid();
            case "bank" -> c.getBank();
            case "reporting_month" -> c.getReportingMonth();
            case "customer_id" -> c.getCustomerId();
            case "first_name" -> c.getFirstName();
            case "last_name" -> c.getLastName();
            case "occupation" -> c.getOccupation();
            case "state" -> c.getState();
            case "city" -> c.getCity();
            case "pincode" -> c.getPincode();
            case "app_latest_city" -> c.getAppLatestCity();
            case "blue_dart_address" -> c.getBlueDartAddress();
            case "address" -> c.getAddress();
            case "primary_phone_no" -> c.getPrimaryPhoneNo();
            case "email" -> c.getEmail();
            case "alternate_phone_no_1" -> c.getAlternatePhoneNo1();
            case "alternate_phone_no_2" -> c.getAlternatePhoneNo2();
            case "alternate_phone_no_3" -> c.getAlternatePhoneNo3();
            case "alternate_phone_no_4" -> c.getAlternatePhoneNo4();
            case "alternate_phone_no_5" -> c.getAlternatePhoneNo5();
            case "month_tad" -> decimalToString(c.getMonthTad());
            case "month_start_enr" -> decimalToString(c.getMonthStartEnr());
            case "month_mad" -> decimalToString(c.getMonthMad());
            case "credt_limit", "credit_limit" -> decimalToString(c.getCredtLimit());
            case "os_principal_monthend" -> decimalToString(c.getOsPrincipalMonthend());
            case "current_emi_lien_bal" -> decimalToString(c.getCurrentEmiLienBal());
            case "last_paid_amt" -> decimalToString(c.getLastPaidAmt());
            case "final_stab_amt" -> decimalToString(c.getFinalStabAmt());
            case "final_rb1_amt" -> decimalToString(c.getFinalRb1Amt());
            case "final_rb2_amt" -> decimalToString(c.getFinalRb2Amt());
            case "final_rb3_amt" -> decimalToString(c.getFinalRb3Amt());
            case "final_rb4_amt" -> decimalToString(c.getFinalRb4Amt());
            case "final_rb5_amt" -> decimalToString(c.getFinalRb5Amt());
            case "current_bill_date" -> c.getCurrentBillDate();
            case "last_payment_date" -> c.getLastPaymentDate();
            case "bill_date" -> c.getBillDate();
            case "dpd_monthend" -> c.getDpdMonthend() != null ? String.valueOf(c.getDpdMonthend()) : null;
            case "reacteligible" -> c.getReacteligible();
            case "reactkey" -> c.getReactkey();
            case "emieligible" -> c.getEmieligible();
            case "emibasis" -> c.getEmibasis();
            case "emiofferexpirydate" -> c.getEmiofferexpirydate();
            case "reactexpirydate" -> c.getReactexpirydate();
            case "block_code_man" -> c.getBlockCodeMan();
            case "block_code_sys" -> c.getBlockCodeSys();
            case "block_code_card" -> c.getBlockCodeCard();
            case "agency_december" -> c.getAgencyDecember();
            case "retain" -> c.getRetain();
            case "last_month_allocation" -> c.getLastMonthAllocation();
            case "last_month_caller_name" -> c.getLastMonthCallerName();
            case "tc_name", "tcname", "telecaller_name", "telecaller", "tc" -> c.getTcName();
            case "region", "region_name", "zone" -> c.getRegion() != null ? c.getRegion().getName() : null;
            case "this_month" -> c.getThisMonth();
            case "app_login_latest" -> c.getAppLoginLatest();
            default -> null;
        };
    }

    private boolean isNumericExportColumn(String norm) {
        return switch (norm) {
            case "month_tad", "month_start_enr", "month_mad", "credt_limit", "credit_limit",
                 "os_principal_monthend", "current_emi_lien_bal", "last_paid_amt",
                 "final_stab_amt", "final_rb1_amt", "final_rb2_amt", "final_rb3_amt",
                 "final_rb4_amt", "final_rb5_amt", "dpd_monthend" -> true;
            default -> false;
        };
    }

    private String decimalToString(BigDecimal bd) {
        return bd != null ? bd.toPlainString() : null;
    }

    private String toJsonQuietly(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private record TcAssignmentOutcome(
            int autoAssignedCount,
            int flaggedCount,
            List<Map<String, Object>> regionTcMappings,
            List<Map<String, Object>> assignmentIssues
    ) {
    }

    private record ParsedSheet(List<String> headers, List<ParsedRow> rows) {
    }

    private record ParsedRow(int rowNumber, List<String> values) {
    }

    private record ColumnBinding(int index, String originalHeader, String targetField, String displayLabel) {
    }
}
