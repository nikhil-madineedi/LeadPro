package com.recovery.crm.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.entity.DailyCollectionTrackerEntry;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.OcbcPerformanceReport;
import com.recovery.crm.entity.OcbcPerformanceRow;
import com.recovery.crm.repository.DailyCollectionTrackerRepository;
import com.recovery.crm.repository.OcbcPerformanceReportRepository;
import com.recovery.crm.repository.OcbcPerformanceRowRepository;
import com.recovery.crm.security.AccessControlService;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OcbcReportService {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    );

    private final OcbcPerformanceReportRepository reportRepository;
    private final OcbcPerformanceRowRepository rowRepository;
    private final DailyCollectionTrackerRepository dailyTrackerRepository;
    private final AccessControlService accessControlService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDirRoot;

    public OcbcReportService(OcbcPerformanceReportRepository reportRepository,
                             OcbcPerformanceRowRepository rowRepository,
                             DailyCollectionTrackerRepository dailyTrackerRepository,
                             AccessControlService accessControlService,
                             AuditService auditService,
                             ObjectMapper objectMapper) {
        this.reportRepository = reportRepository;
        this.rowRepository = rowRepository;
        this.dailyTrackerRepository = dailyTrackerRepository;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> uploadOcbcReport(MultipartFile file,
                                                LocalDate reportDateOverride,
                                                String stateOverride,
                                                String bankReportNameOverride) {
        accessControlService.assertHead();
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty .xlsx or .csv OCBC NPA report file.");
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
            throw new IllegalArgumentException("Unable to read uploaded OCBC report.");
        }

        GridData grid;
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            grid = lower.endsWith(".csv") ? parseCsvToGrid(is) : parseExcelToGrid(is);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to read OCBC NPA file: " + ex.getMessage());
        }

        if (grid.rows().isEmpty()) {
            throw new IllegalArgumentException("The uploaded OCBC NPA report sheet is empty.");
        }

        Employee head = accessControlService.getCurrentEmployee();
        String storedPath = storeFile(bytes, fileName);

        // 1. Scan top rows for header block & report metadata (Report Date, State, Bank/Report Name)
        int callerHeaderRow = detectHeaderRowIndex(grid.rows());
        List<List<String>> bannerRows = grid.rows().subList(0, callerHeaderRow);
        String detectedBank = findBannerValue(bannerRows, "bank", "report name", "ocbc");
        String detectedState = findBannerValue(bannerRows, "state", "region", "location");
        LocalDate detectedDate = parseDateFromBanner(bannerRows);

        String bankReportName = StringUtils.hasText(bankReportNameOverride) ? bankReportNameOverride.trim()
                : (StringUtils.hasText(detectedBank) ? detectedBank : "OCBC NPA");
        String state = StringUtils.hasText(stateOverride) ? stateOverride.trim() : detectedState;
        LocalDate reportDate = reportDateOverride != null ? reportDateOverride
                : (detectedDate != null ? detectedDate : LocalDate.now());

        // 2. Unwrap multi-level headers accurately using POI merged regions + paired Count/Value rules
        int headerStartRow = callerHeaderRow;
        int headerEndRow = callerHeaderRow;
        if (callerHeaderRow + 1 < grid.rows().size() && isSubHeaderRow(grid.rows().get(callerHeaderRow + 1))) {
            headerEndRow = callerHeaderRow + 1;
        }

        int maxCols = grid.maxCols();
        List<String> combinedHeaders = buildCombinedHeaders(grid, headerStartRow, headerEndRow, maxCols);
        List<ColumnMapping> mappings = mapOcbcColumns(combinedHeaders);

        List<OcbcPerformanceReport> prevForDate = reportRepository.findByReportDateOrderByVersionNumberDescUploadedAtDesc(reportDate).stream()
                .filter(r -> (state == null && r.getState() == null) || (state != null && state.equalsIgnoreCase(r.getState())))
                .toList();
        int nextVersion = prevForDate.stream().mapToInt(OcbcPerformanceReport::getVersionNumber).max().orElse(0) + 1;
        for (OcbcPerformanceReport prev : prevForDate) {
            if (prev.isCurrent()) {
                prev.setCurrent(false);
                prev.setSupersededAt(LocalDateTime.now());
                reportRepository.save(prev);
            }
        }

        // 3. Parse caller rows + TOTAL row verbatim (never compute/invent missing values!)
        OcbcPerformanceReport report = new OcbcPerformanceReport();
        report.setBankReportName(bankReportName);
        report.setReportDate(reportDate);
        report.setReportMonth(reportDate.toString().substring(0, 7));
        report.setCurrent(true);
        report.setVersionNumber(nextVersion);
        report.setState(state);
        report.setOriginalFileName(fileName);
        report.setStoredFilePath(storedPath);
        report.setUploadedBy(head.getFullName());
        report.setRawHeadersJson(toJson(combinedHeaders));
        report.setDetectedMappingJson(toJson(mappings.stream().map(ColumnMapping::summaryMap).toList()));

        List<OcbcPerformanceRow> entityRows = new ArrayList<>();
        int dataStart = headerEndRow + 1;
        int order = 0;

        for (int r = dataStart; r < grid.rows().size(); r++) {
            List<String> vals = grid.rows().get(r);
            if (isBlankRow(vals)) continue;

            OcbcPerformanceRow row = new OcbcPerformanceRow();
            row.setReport(report);
            row.setRowOrder(order++);
            row.setStateOrRegion(state);

            Map<String, String> extraMetrics = new LinkedHashMap<>();
            for (ColumnMapping m : mappings) {
                String rawVal = m.index() < vals.size() ? cleanNull(vals.get(m.index())) : null;
                applyOcbcField(row, m.canonicalKey(), m.headerLabel(), rawVal, extraMetrics);
            }

            if (!StringUtils.hasText(row.getCallerName()) && extraMetrics.isEmpty() && !hasAnyMetric(row)) {
                continue;
            }

            String callerUpper = row.getCallerName() != null ? row.getCallerName().trim().toUpperCase(Locale.ROOT) : "";
            if (callerUpper.equals("TOTAL") || callerUpper.equals("GRAND TOTAL")
                    || callerUpper.contains("TOTAL") && callerUpper.length() <= 20) {
                row.setRowType(callerUpper.contains("SUB") ? "SUBTOTAL" : "TOTAL");
                if (!StringUtils.hasText(row.getCallerName())) {
                    row.setCallerName("TOTAL");
                }
            } else {
                row.setRowType("CALLER");
            }

            if (!extraMetrics.isEmpty()) {
                row.setExtraMetricsJson(toJson(extraMetrics));
            }
            entityRows.add(row);
        }

        report.setRows(entityRows);
        report = reportRepository.save(report);

        auditService.record(head, "UPLOAD_OCBC_REPORT", "OcbcPerformanceReport", report.getId(),
                String.format("Uploaded OCBC report '%s' (%s, %s): %d rows",
                        fileName, reportDate, state != null ? state : "All", entityRows.size()));

        return toReportDto(report, true);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReports(LocalDate reportDate, String state) {
        return reportRepository.findByIsCurrentTrueOrderByReportDateAscUploadedAtDesc().stream()
                .filter(r -> reportDate == null || reportDate.equals(r.getReportDate()))
                .filter(r -> !StringUtils.hasText(state) || (r.getState() != null && r.getState().equalsIgnoreCase(state.trim())))
                .map(r -> toReportDto(r, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getVersionsForDate(LocalDate reportDate) {
        if (reportDate == null) return List.of();
        return reportRepository.findByReportDateOrderByVersionNumberDescUploadedAtDesc(reportDate).stream()
                .map(r -> toReportDto(r, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getReportById(Long id) {
        OcbcPerformanceReport r = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("OCBC report not found with ID: " + id));
        return toReportDto(r, true);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(LocalDate reportDate, String state) {
        return getSummary(reportDate, null, state);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(LocalDate reportDate, String month, String state) {
        List<OcbcPerformanceReport> all = reportRepository.findByIsCurrentTrueOrderByReportDateAscUploadedAtDesc();
        Set<String> availableMonthsSet = new LinkedHashSet<>();
        Set<String> availableStates = new LinkedHashSet<>();
        for (OcbcPerformanceReport r : all) {
            if (r.getReportDate() != null) {
                String mKey = StringUtils.hasText(r.getReportMonth()) ? r.getReportMonth()
                        : r.getReportDate().toString().substring(0, 7);
                availableMonthsSet.add(mKey);
            }
            if (StringUtils.hasText(r.getState())) availableStates.add(r.getState());
        }
        List<String> availableMonths = availableMonthsSet.stream().sorted().toList();

        List<OcbcPerformanceReport> byMonthAndState = all.stream()
                .filter(r -> !StringUtils.hasText(month) || (r.getReportDate() != null && month.trim().equals(
                        StringUtils.hasText(r.getReportMonth()) ? r.getReportMonth() : r.getReportDate().toString().substring(0, 7))))
                .filter(r -> !StringUtils.hasText(state) || (r.getState() != null && r.getState().equalsIgnoreCase(state.trim())))
                .toList();

        List<LocalDate> availableDates = new ArrayList<>();
        Set<LocalDate> seenDates = new LinkedHashSet<>();
        for (OcbcPerformanceReport r : byMonthAndState) {
            if (r.getReportDate() != null && seenDates.add(r.getReportDate())) {
                availableDates.add(r.getReportDate());
            }
        }

        LocalDate latestDate = availableDates.isEmpty() ? null : availableDates.get(availableDates.size() - 1);
        LocalDate targetDate = (reportDate != null && seenDates.contains(reportDate)) ? reportDate
                : (reportDate != null && !StringUtils.hasText(month) ? reportDate : latestDate);

        Map<LocalDate, List<Map<String, Object>>> versionsByDate = new LinkedHashMap<>();
        for (LocalDate d : availableDates) {
            List<Map<String, Object>> vList = reportRepository.findByReportDateOrderByVersionNumberDescUploadedAtDesc(d).stream()
                    .filter(r -> !StringUtils.hasText(state) || (r.getState() != null && r.getState().equalsIgnoreCase(state.trim())))
                    .map(r -> toReportDto(r, false))
                    .toList();
            versionsByDate.put(d, vList);
        }

        List<Map<String, Object>> dailyTables = new ArrayList<>();
        for (OcbcPerformanceReport rep : byMonthAndState) {
            Map<String, Object> tableDto = toReportDto(rep, true);
            tableDto.put("versions", versionsByDate.getOrDefault(rep.getReportDate(), List.of()));
            dailyTables.add(tableDto);
        }

        List<OcbcPerformanceReport> matched = byMonthAndState.stream()
                .filter(r -> targetDate == null || targetDate.equals(r.getReportDate()))
                .toList();

        List<Map<String, Object>> dateVersions = targetDate == null ? List.of()
                : versionsByDate.getOrDefault(targetDate,
                        reportRepository.findByReportDateOrderByVersionNumberDescUploadedAtDesc(targetDate).stream()
                                .filter(r -> !StringUtils.hasText(state) || (r.getState() != null && r.getState().equalsIgnoreCase(state.trim())))
                                .map(r -> toReportDto(r, false))
                                .toList());

        List<Map<String, Object>> callerRows = new ArrayList<>();
        List<Map<String, Object>> totalRows = new ArrayList<>();
        Map<String, Map<String, Object>> regionalMap = new LinkedHashMap<>();

        for (OcbcPerformanceReport rep : matched) {
            for (OcbcPerformanceRow row : rep.getRows()) {
                Map<String, Object> dto = toRowDto(row, rep);
                if ("TOTAL".equals(row.getRowType()) || "SUBTOTAL".equals(row.getRowType())) {
                    totalRows.add(dto);
                } else {
                    callerRows.add(dto);
                }

                String regKey = StringUtils.hasText(row.getStateOrRegion()) ? row.getStateOrRegion().trim()
                        : (StringUtils.hasText(rep.getState()) ? rep.getState().trim() : "Unspecified");
                if ("CALLER".equals(row.getRowType())) {
                    Map<String, Object> regAgg = regionalMap.computeIfAbsent(regKey, k -> initRegionalAgg(k));
                    addInt(regAgg, "callerCount", 1);
                    addInt(regAgg, "allocationCount", row.getAllocationCount());
                    addDec(regAgg, "monthTarget", row.getMonthTarget());
                    addInt(regAgg, "mtdCollectionCount", row.getMtdCollectionCount());
                    addDec(regAgg, "mtdCollectionValue", row.getMtdCollectionValue());
                    addInt(regAgg, "todayCollectionCount", row.getTodayCollectionCount());
                    addDec(regAgg, "todayCollectionValue", row.getTodayCollectionValue());
                    addInt(regAgg, "tomorrowPlanCount", row.getTomorrowPlanCount());
                    addInt(regAgg, "ptpStockCount", row.getPtpStockCount());
                    addDec(regAgg, "ptpStockValue", row.getPtpStockValue());
                    addInt(regAgg, "freshPtpCount", row.getFreshPtpCount());
                    addDec(regAgg, "freshPtpValue", row.getFreshPtpValue());
                }
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("selectedDate", targetDate);
        out.put("latestDate", latestDate);
        out.put("selectedMonth", StringUtils.hasText(month) ? month.trim() : null);
        out.put("selectedState", state);
        out.put("availableMonths", availableMonths);
        out.put("availableDates", availableDates);
        out.put("availableStates", new ArrayList<>(availableStates));
        out.put("dailyTables", dailyTables);
        out.put("reports", matched.stream().map(r -> toReportDto(r, false)).toList());
        out.put("versions", dateVersions);
        out.put("callerRows", callerRows);
        out.put("totalRows", totalRows);
        out.put("regionalSummary", new ArrayList<>(regionalMap.values()));
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> compareDates(LocalDate dateFrom, LocalDate dateTo, String state) {
        if (dateFrom == null || dateTo == null) {
            throw new IllegalArgumentException("Both dateFrom and dateTo are required to compare reporting dates.");
        }

        Map<String, OcbcPerformanceRow> fromCallers = collectCallersForDate(dateFrom, state);
        Map<String, OcbcPerformanceRow> toCallers = collectCallersForDate(dateTo, state);

        Set<String> allCallerKeys = new LinkedHashSet<>();
        allCallerKeys.addAll(fromCallers.keySet());
        allCallerKeys.addAll(toCallers.keySet());

        List<Map<String, Object>> comparisons = new ArrayList<>();
        for (String callerKey : allCallerKeys) {
            OcbcPerformanceRow rFrom = fromCallers.get(callerKey);
            OcbcPerformanceRow rTo = toCallers.get(callerKey);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("callerName", rTo != null ? rTo.getCallerName() : rFrom.getCallerName());
            item.put("rowType", rTo != null ? rTo.getRowType() : rFrom.getRowType());
            item.put("mtdValueFrom", rFrom != null ? rFrom.getMtdCollectionValue() : null);
            item.put("mtdValueTo", rTo != null ? rTo.getMtdCollectionValue() : null);
            item.put("mtdValueDelta", subtractNullable(rTo != null ? rTo.getMtdCollectionValue() : null,
                    rFrom != null ? rFrom.getMtdCollectionValue() : null));
            item.put("todayValueFrom", rFrom != null ? rFrom.getTodayCollectionValue() : null);
            item.put("todayValueTo", rTo != null ? rTo.getTodayCollectionValue() : null);
            item.put("ptpStockValueFrom", rFrom != null ? rFrom.getPtpStockValue() : null);
            item.put("ptpStockValueTo", rTo != null ? rTo.getPtpStockValue() : null);
            item.put("freshPtpValueFrom", rFrom != null ? rFrom.getFreshPtpValue() : null);
            item.put("freshPtpValueTo", rTo != null ? rTo.getFreshPtpValue() : null);
            item.put("rorPercentFrom", rFrom != null ? rFrom.getRorPercent() : null);
            item.put("rorPercentTo", rTo != null ? rTo.getRorPercent() : null);
            comparisons.add(item);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("dateFrom", dateFrom);
        out.put("dateTo", dateTo);
        out.put("state", state);
        out.put("rows", comparisons);
        return out;
    }

    @Transactional(readOnly = true)
    public byte[] exportReportExcel(Long reportId) {
        OcbcPerformanceReport rep = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("OCBC report not found with ID: " + reportId));

        try (SXSSFWorkbook wb = new SXSSFWorkbook(100); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("OCBC NPA");
            int[] colWidths = {18, 18, 11, 16, 15, 11, 16, 11, 16, 16, 20, 11, 16, 11};
            for (int i = 0; i < colWidths.length; i++) {
                sheet.setColumnWidth(i, colWidths[i] * 256);
            }

            Font whiteBoldFont = wb.createFont();
            whiteBoldFont.setBold(true);
            whiteBoldFont.setColor(IndexedColors.WHITE.getIndex());

            Font boldFont = wb.createFont();
            boldFont.setBold(true);

            CellStyle bannerStyle = wb.createCellStyle();
            bannerStyle.setFont(whiteBoldFont);
            bannerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            bannerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            bannerStyle.setAlignment(HorizontalAlignment.CENTER);
            bannerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorders(bannerStyle);

            CellStyle metaLabelStyle = wb.createCellStyle();
            metaLabelStyle.setFont(boldFont);
            metaLabelStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            metaLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            metaLabelStyle.setAlignment(HorizontalAlignment.CENTER);
            metaLabelStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorders(metaLabelStyle);

            CellStyle metaValStyle = wb.createCellStyle();
            metaValStyle.setFont(boldFont);
            metaValStyle.setAlignment(HorizontalAlignment.CENTER);
            metaValStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorders(metaValStyle);

            CellStyle grpHdrStyle = wb.createCellStyle();
            grpHdrStyle.setFont(whiteBoldFont);
            grpHdrStyle.setFillForegroundColor(IndexedColors.BLUE_GREY.getIndex());
            grpHdrStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            grpHdrStyle.setAlignment(HorizontalAlignment.CENTER);
            grpHdrStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            grpHdrStyle.setWrapText(true);
            applyThinBorders(grpHdrStyle);

            CellStyle textStyle = wb.createCellStyle();
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorders(textStyle);

            CellStyle centerStyle = wb.createCellStyle();
            centerStyle.setAlignment(HorizontalAlignment.CENTER);
            centerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorders(centerStyle);

            CellStyle intStyle = wb.createCellStyle();
            intStyle.setDataFormat(wb.createDataFormat().getFormat("#,##0"));
            intStyle.setAlignment(HorizontalAlignment.RIGHT);
            applyThinBorders(intStyle);

            CellStyle decStyle = wb.createCellStyle();
            decStyle.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
            decStyle.setAlignment(HorizontalAlignment.RIGHT);
            applyThinBorders(decStyle);

            CellStyle pctStyle = wb.createCellStyle();
            pctStyle.setDataFormat(wb.createDataFormat().getFormat("0.00%"));
            pctStyle.setAlignment(HorizontalAlignment.RIGHT);
            applyThinBorders(pctStyle);

            CellStyle totalTextStyle = wb.createCellStyle();
            totalTextStyle.setFont(boldFont);
            totalTextStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            totalTextStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            totalTextStyle.setAlignment(HorizontalAlignment.CENTER);
            applyThinBorders(totalTextStyle);

            CellStyle totalIntStyle = wb.createCellStyle();
            totalIntStyle.cloneStyleFrom(intStyle);
            totalIntStyle.setFont(boldFont);
            totalIntStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            totalIntStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle totalDecStyle = wb.createCellStyle();
            totalDecStyle.cloneStyleFrom(decStyle);
            totalDecStyle.setFont(boldFont);
            totalDecStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            totalDecStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle totalPctStyle = wb.createCellStyle();
            totalPctStyle.cloneStyleFrom(pctStyle);
            totalPctStyle.setFont(boldFont);
            totalPctStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            totalPctStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Row 0: OCBC NPA banner (A1:N1)
            Row r0 = sheet.createRow(0);
            r0.setHeightInPoints(24);
            for (int c = 0; c < 14; c++) {
                Cell cell = r0.createCell(c);
                if (c == 0) cell.setCellValue(StringUtils.hasText(rep.getBankReportName()) ? rep.getBankReportName() : "OCBC NPA");
                cell.setCellStyle(bannerStyle);
            }
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 13));

            // Row 1: Report Date & State bar
            Row r1 = sheet.createRow(1);
            r1.setHeightInPoints(20);
            for (int c = 0; c < 14; c++) r1.createCell(c).setCellStyle(metaValStyle);
            r1.getCell(0).setCellValue("Report Date");
            r1.getCell(0).setCellStyle(metaLabelStyle);
            r1.getCell(1).setCellStyle(metaLabelStyle);
            String formattedDate = rep.getReportDate() != null
                    ? rep.getReportDate().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)) : "";
            r1.getCell(2).setCellValue(formattedDate);
            r1.getCell(3).setCellValue("State");
            r1.getCell(3).setCellStyle(metaLabelStyle);
            r1.getCell(4).setCellStyle(metaLabelStyle);
            r1.getCell(5).setCellValue(StringUtils.hasText(rep.getState()) ? rep.getState() : "All States");
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 1));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 3, 4));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 5, 13));

            // Row 2 & 3: Exact grouped headers A3:N4
            Row r2 = sheet.createRow(2);
            r2.setHeightInPoints(22);
            Row r3 = sheet.createRow(3);
            r3.setHeightInPoints(22);
            for (int c = 0; c < 14; c++) {
                r2.createCell(c).setCellStyle(grpHdrStyle);
                r3.createCell(c).setCellStyle(grpHdrStyle);
            }
            r2.getCell(0).setCellValue("State");
            r2.getCell(1).setCellValue("Caller Name");
            r2.getCell(2).setCellValue("Allocation");
            r2.getCell(5).setCellValue("MTD Collections");
            r2.getCell(7).setCellValue("Today Collection");
            r2.getCell(9).setCellValue("Tomorrow Plan");
            r2.getCell(11).setCellValue("Validated PTP stock in hand");
            r2.getCell(13).setCellValue("ROR %");

            r3.getCell(2).setCellValue("Count");
            r3.getCell(3).setCellValue("Value");
            r3.getCell(4).setCellValue("Month Target");
            r3.getCell(5).setCellValue("Count");
            r3.getCell(6).setCellValue("Value");
            r3.getCell(7).setCellValue("Count");
            r3.getCell(8).setCellValue("Value");
            r3.getCell(9).setCellValue("Collection");
            r3.getCell(10).setCellValue("Fresh PTP Generation");
            r3.getCell(11).setCellValue("Count");
            r3.getCell(12).setCellValue("Value");

            sheet.addMergedRegion(new CellRangeAddress(2, 3, 0, 0));
            sheet.addMergedRegion(new CellRangeAddress(2, 3, 1, 1));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 2, 4));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 5, 6));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 7, 8));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 9, 10));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 11, 12));
            sheet.addMergedRegion(new CellRangeAddress(2, 3, 13, 13));

            int rIdx = 4;
            int callerBlockStart = -1;
            String callerBlockLead = null;
            for (OcbcPerformanceRow r : rep.getRows()) {
                boolean isTotal = "TOTAL".equalsIgnoreCase(r.getRowType()) || "SUBTOTAL".equalsIgnoreCase(r.getRowType());
                Row row = sheet.createRow(rIdx);
                for (int c = 0; c < 14; c++) {
                    row.createCell(c).setCellStyle(isTotal ? totalTextStyle : textStyle);
                }

                if (isTotal) {
                    if (callerBlockStart >= 0 && rIdx - 1 > callerBlockStart) {
                        sheet.addMergedRegion(new CellRangeAddress(callerBlockStart, rIdx - 1, 0, 0));
                    }
                    callerBlockStart = -1;
                    callerBlockLead = null;

                    row.getCell(0).setCellValue(StringUtils.hasText(r.getCallerName()) ? r.getCallerName() : "Total");
                    sheet.addMergedRegion(new CellRangeAddress(rIdx, rIdx, 0, 1));
                } else {
                    String colALabel = StringUtils.hasText(r.getTeamLeadName()) ? r.getTeamLeadName()
                            : (StringUtils.hasText(r.getStateOrRegion()) ? r.getStateOrRegion()
                            : (StringUtils.hasText(rep.getState()) ? rep.getState() : ""));
                    if (callerBlockStart < 0) {
                        callerBlockStart = rIdx;
                        callerBlockLead = colALabel;
                    } else if (!colALabel.equalsIgnoreCase(callerBlockLead != null ? callerBlockLead : "")) {
                        if (rIdx - 1 > callerBlockStart) {
                            sheet.addMergedRegion(new CellRangeAddress(callerBlockStart, rIdx - 1, 0, 0));
                        }
                        callerBlockStart = rIdx;
                        callerBlockLead = colALabel;
                    }
                    row.getCell(0).setCellValue(colALabel);
                    row.getCell(0).setCellStyle(centerStyle);
                    row.getCell(1).setCellValue(r.getCallerName() != null ? r.getCallerName() : "");
                }

                writeStyledInt(row.getCell(2), r.getAllocationCount(), isTotal ? totalIntStyle : intStyle);
                writeStyledDec(row.getCell(3), r.getAllocationValue(), isTotal ? totalDecStyle : decStyle);
                writeStyledDec(row.getCell(4), r.getMonthTarget(), isTotal ? totalDecStyle : decStyle);
                writeStyledInt(row.getCell(5), r.getMtdCollectionCount(), isTotal ? totalIntStyle : intStyle);
                writeStyledDec(row.getCell(6), r.getMtdCollectionValue(), isTotal ? totalDecStyle : decStyle);
                writeStyledInt(row.getCell(7), r.getTodayCollectionCount(), isTotal ? totalIntStyle : intStyle);
                writeStyledDec(row.getCell(8), r.getTodayCollectionValue(), isTotal ? totalDecStyle : decStyle);
                BigDecimal tomColl = r.getTomorrowPlanValue() != null ? r.getTomorrowPlanValue()
                        : (r.getTomorrowPlanCount() != null ? BigDecimal.valueOf(r.getTomorrowPlanCount()) : null);
                writeStyledDec(row.getCell(9), tomColl, isTotal ? totalDecStyle : decStyle);
                BigDecimal freshPtp = r.getFreshPtpValue() != null ? r.getFreshPtpValue()
                        : (r.getFreshPtpCount() != null ? BigDecimal.valueOf(r.getFreshPtpCount()) : null);
                writeStyledDec(row.getCell(10), freshPtp, isTotal ? totalDecStyle : decStyle);
                writeStyledInt(row.getCell(11), r.getPtpStockCount(), isTotal ? totalIntStyle : intStyle);
                writeStyledDec(row.getCell(12), r.getPtpStockValue(), isTotal ? totalDecStyle : decStyle);
                if (r.getRorPercent() != null) {
                    row.getCell(13).setCellValue(r.getRorPercent().doubleValue() / 100.0);
                    row.getCell(13).setCellStyle(isTotal ? totalPctStyle : pctStyle);
                } else {
                    row.getCell(13).setCellStyle(isTotal ? totalPctStyle : pctStyle);
                }
                rIdx++;
            }
            if (callerBlockStart >= 0 && rIdx - 1 > callerBlockStart) {
                sheet.addMergedRegion(new CellRangeAddress(callerBlockStart, rIdx - 1, 0, 0));
            }

            // Optional 2nd sheet for calculated cross-check & reconciliation audit
            Sheet auditSheet = wb.createSheet("Calculated Cross-Check");
            String[] aCols = {"Caller Name", "State", "Source MTD Value", "Calculated MTD #", "Calculated MTD Value",
                    "Calculated PTP Stock #", "Calculated PTP Stock Value", "Calculated ROR %", "Data Origin"};
            Row ahr = auditSheet.createRow(0);
            for (int c = 0; c < aCols.length; c++) {
                Cell cell = ahr.createCell(c);
                cell.setCellValue(aCols[c]);
                cell.setCellStyle(bannerStyle);
            }
            int aIdx = 1;
            for (OcbcPerformanceRow r : rep.getRows()) {
                Row aRow = auditSheet.createRow(aIdx++);
                aRow.createCell(0).setCellValue(r.getCallerName() != null ? r.getCallerName() : "");
                aRow.createCell(1).setCellValue(r.getStateOrRegion() != null ? r.getStateOrRegion() : "");
                writeDec(aRow, 2, r.getMtdCollectionValue());
                writeInt(aRow, 3, r.getCalculatedMtdCount());
                writeDec(aRow, 4, r.getCalculatedMtdValue());
                writeInt(aRow, 5, r.getCalculatedPtpStockCount());
                writeDec(aRow, 6, r.getCalculatedPtpStockValue());
                writeDec(aRow, 7, r.getCalculatedRorPercent());
                aRow.createCell(8).setCellValue(r.getDataOrigin() != null ? r.getDataOrigin() : "SOURCE_REPORT");
            }

            wb.write(out);
            wb.dispose();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to export OCBC NPA Excel.", ex);
        }
    }

    private void applyThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void writeStyledInt(Cell cell, Integer v, CellStyle style) {
        cell.setCellStyle(style);
        if (v != null) cell.setCellValue(v);
    }

    private void writeStyledDec(Cell cell, BigDecimal v, CellStyle style) {
        cell.setCellStyle(style);
        if (v != null) cell.setCellValue(v.doubleValue());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDailyTracker(LocalDate reportingDate, String callerName) {
        String month = reportingDate != null ? reportingDate.toString().substring(0, 7) : null;
        return getDailyTracker(month, reportingDate, callerName);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDailyTracker(String month, LocalDate reportingDate, String callerName) {
        List<DailyCollectionTrackerEntry> allCurrent = dailyTrackerRepository.findByIsCurrentTrueOrderByTrackerDateAscIdAsc();
        Set<String> monthSet = new LinkedHashSet<>();
        for (DailyCollectionTrackerEntry entry : allCurrent) {
            if ("TOTAL".equalsIgnoreCase(entry.getRowType()) || entry.getTrackerDate() == null) continue;
            String mKey = StringUtils.hasText(entry.getReportMonth()) ? entry.getReportMonth()
                    : entry.getTrackerDate().toString().substring(0, 7);
            monthSet.add(mKey);
        }
        List<String> availableMonths = monthSet.stream().sorted().toList();
        String targetMonth = StringUtils.hasText(month) ? month.trim()
                : (reportingDate != null ? reportingDate.toString().substring(0, 7)
                : (availableMonths.isEmpty() ? null : availableMonths.get(availableMonths.size() - 1)));

        List<DailyCollectionTrackerEntry> matched = allCurrent.stream()
                .filter(e -> e.getTrackerDate() != null && !"TOTAL".equalsIgnoreCase(e.getRowType()))
                .filter(e -> targetMonth == null || targetMonth.equals(
                        StringUtils.hasText(e.getReportMonth()) ? e.getReportMonth() : e.getTrackerDate().toString().substring(0, 7)))
                .toList();

        Set<String> callerSet = new LinkedHashSet<>();
        List<Map<String, Object>> entryDtos = new ArrayList<>();
        Map<String, Integer> callerTotalsCount = new LinkedHashMap<>();
        Map<String, BigDecimal> callerTotalsValue = new LinkedHashMap<>();
        Map<String, Integer> callerCalcCount = new LinkedHashMap<>();
        Map<String, BigDecimal> callerCalcValue = new LinkedHashMap<>();

        int monthlyTargetCount = 0;
        boolean hasTargetCnt = false;
        BigDecimal monthlyTargetValue = BigDecimal.ZERO;
        boolean hasTargetVal = false;
        Integer finalCumTargetCount = null;
        BigDecimal finalCumTargetValue = null;
        Integer finalCalcCumTargetCount = null;
        BigDecimal finalCalcCumTargetValue = null;
        int monthlyCollectedCount = 0;
        BigDecimal monthlyCollectedValue = BigDecimal.ZERO;
        int monthlyCalculatedCount = 0;
        BigDecimal monthlyCalculatedValue = BigDecimal.ZERO;

        for (DailyCollectionTrackerEntry entry : matched) {
            Map<String, Object> srcCounts = parseJsonObjMap(entry.getSourceCallerCountsJson());
            Map<String, Object> srcVals = parseJsonObjMap(entry.getSourceCallerValuesJson());
            Map<String, Object> calcCounts = parseJsonObjMap(entry.getCalculatedCallerCountsJson());
            Map<String, Object> calcVals = parseJsonObjMap(entry.getCalculatedCallerValuesJson());

            callerSet.addAll(srcCounts.keySet());
            callerSet.addAll(srcVals.keySet());
            callerSet.addAll(calcCounts.keySet());
            callerSet.addAll(calcVals.keySet());

            if (entry.getTargetCount() != null) {
                monthlyTargetCount += entry.getTargetCount();
                hasTargetCnt = true;
            }
            if (entry.getTargetValue() != null) {
                monthlyTargetValue = monthlyTargetValue.add(entry.getTargetValue());
                hasTargetVal = true;
            }
            if (entry.getCumulativeTargetCount() != null) finalCumTargetCount = entry.getCumulativeTargetCount();
            if (entry.getCumulativeTargetValue() != null) finalCumTargetValue = entry.getCumulativeTargetValue();
            if (entry.getCalculatedCumulativeTargetCount() != null) finalCalcCumTargetCount = entry.getCalculatedCumulativeTargetCount();
            if (entry.getCalculatedCumulativeTargetValue() != null) finalCalcCumTargetValue = entry.getCalculatedCumulativeTargetValue();
            if (entry.getTotalCollectionCount() != null) monthlyCollectedCount += entry.getTotalCollectionCount();
            if (entry.getTotalCollectionValue() != null) monthlyCollectedValue = monthlyCollectedValue.add(entry.getTotalCollectionValue());
            if (entry.getCalculatedTotalCount() != null) monthlyCalculatedCount += entry.getCalculatedTotalCount();
            if (entry.getCalculatedTotalValue() != null) monthlyCalculatedValue = monthlyCalculatedValue.add(entry.getCalculatedTotalValue());

            for (String caller : callerSet) {
                if (srcCounts.get(caller) != null) callerTotalsCount.merge(caller, toInt(srcCounts.get(caller)), Integer::sum);
                if (srcVals.get(caller) != null) callerTotalsValue.merge(caller, toBigDecimal(srcVals.get(caller)), BigDecimal::add);
                if (calcCounts.get(caller) != null) callerCalcCount.merge(caller, toInt(calcCounts.get(caller)), Integer::sum);
                if (calcVals.get(caller) != null) callerCalcValue.merge(caller, toBigDecimal(calcVals.get(caller)), BigDecimal::add);
            }

            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("id", entry.getId());
            dto.put("dailyBatchId", entry.getDailyBatchId());
            dto.put("reportingDate", entry.getReportingDate());
            dto.put("trackerDate", entry.getTrackerDate());
            dto.put("reportMonth", entry.getReportMonth());
            dto.put("versionNumber", entry.getVersionNumber());
            dto.put("rowType", "DAILY");
            dto.put("targetCount", entry.getTargetCount());
            dto.put("targetValue", entry.getTargetValue());
            dto.put("cumulativeTargetCount", entry.getCumulativeTargetCount());
            dto.put("cumulativeTargetValue", entry.getCumulativeTargetValue());
            dto.put("calculatedCumulativeTargetCount", entry.getCalculatedCumulativeTargetCount());
            dto.put("calculatedCumulativeTargetValue", entry.getCalculatedCumulativeTargetValue());
            dto.put("sourceCallerCounts", srcCounts);
            dto.put("sourceCallerValues", srcVals);
            dto.put("calculatedCallerCounts", calcCounts);
            dto.put("calculatedCallerValues", calcVals);
            dto.put("totalCollectionCount", entry.getTotalCollectionCount());
            dto.put("totalCollectionValue", entry.getTotalCollectionValue());
            dto.put("calculatedTotalCount", entry.getCalculatedTotalCount());
            dto.put("calculatedTotalValue", entry.getCalculatedTotalValue());
            entryDtos.add(dto);
        }

        List<String> callers = callerSet.stream()
                .filter(c -> !StringUtils.hasText(callerName) || c.toLowerCase(Locale.ROOT).contains(callerName.trim().toLowerCase(Locale.ROOT)))
                .toList();

        if (!entryDtos.isEmpty()) {
            Map<String, Object> totalDto = new LinkedHashMap<>();
            totalDto.put("id", "TOTAL");
            totalDto.put("trackerDate", null);
            totalDto.put("rowType", "TOTAL");
            totalDto.put("targetCount", hasTargetCnt ? monthlyTargetCount : null);
            totalDto.put("targetValue", hasTargetVal ? monthlyTargetValue : null);
            totalDto.put("cumulativeTargetCount", finalCumTargetCount);
            totalDto.put("cumulativeTargetValue", finalCumTargetValue);
            totalDto.put("calculatedCumulativeTargetCount", finalCalcCumTargetCount);
            totalDto.put("calculatedCumulativeTargetValue", finalCalcCumTargetValue);
            totalDto.put("sourceCallerCounts", callerTotalsCount);
            totalDto.put("sourceCallerValues", callerTotalsValue);
            totalDto.put("calculatedCallerCounts", callerCalcCount);
            totalDto.put("calculatedCallerValues", callerCalcValue);
            totalDto.put("totalCollectionCount", monthlyCollectedCount);
            totalDto.put("totalCollectionValue", monthlyCollectedValue);
            totalDto.put("calculatedTotalCount", monthlyCalculatedCount);
            totalDto.put("calculatedTotalValue", monthlyCalculatedValue);
            entryDtos.add(totalDto);
        }

        List<Map<String, Object>> callerSummaries = new ArrayList<>();
        for (String caller : callers) {
            Map<String, Object> cs = new LinkedHashMap<>();
            cs.put("callerName", caller);
            cs.put("sourceCount", callerTotalsCount.getOrDefault(caller, 0));
            cs.put("sourceValue", callerTotalsValue.getOrDefault(caller, BigDecimal.ZERO));
            cs.put("calculatedCount", callerCalcCount.getOrDefault(caller, 0));
            cs.put("calculatedValue", callerCalcValue.getOrDefault(caller, BigDecimal.ZERO));
            callerSummaries.add(cs);
        }

        // Check if any tracker dates in the selected month were superseded / corrected
        List<Map<String, Object>> correctionHistory = new ArrayList<>();
        if (targetMonth != null) {
            for (DailyCollectionTrackerEntry row : dailyTrackerRepository.findAllByOrderByReportingDateDescIdAsc()) {
                if (row.getTrackerDate() == null) continue;
                String mKey = StringUtils.hasText(row.getReportMonth()) ? row.getReportMonth()
                        : row.getTrackerDate().toString().substring(0, 7);
                if (!targetMonth.equals(mKey)) continue;
                if (!row.isCurrent() || row.getVersionNumber() > 1) {
                    Map<String, Object> h = new LinkedHashMap<>();
                    h.put("id", row.getId());
                    h.put("trackerDate", row.getTrackerDate());
                    h.put("versionNumber", row.getVersionNumber());
                    h.put("isCurrent", row.isCurrent());
                    h.put("dailyBatchId", row.getDailyBatchId());
                    h.put("supersededAt", row.getSupersededAt());
                    h.put("totalCollectionCount", row.getTotalCollectionCount());
                    h.put("totalCollectionValue", row.getTotalCollectionValue());
                    correctionHistory.add(h);
                }
            }
        }

        Map<String, Object> monthlySummary = new LinkedHashMap<>();
        monthlySummary.put("daysLogged", matched.size());
        monthlySummary.put("targetCount", hasTargetCnt ? monthlyTargetCount : 0);
        monthlySummary.put("targetValue", hasTargetVal ? monthlyTargetValue : BigDecimal.ZERO);
        monthlySummary.put("calculatedCumulativeTargetCount", finalCalcCumTargetCount);
        monthlySummary.put("calculatedCumulativeTargetValue", finalCalcCumTargetValue);
        monthlySummary.put("sourceTotalCount", monthlyCollectedCount);
        monthlySummary.put("sourceTotalValue", monthlyCollectedValue);
        monthlySummary.put("calculatedTotalCount", monthlyCalculatedCount);
        monthlySummary.put("calculatedTotalValue", monthlyCalculatedValue);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("selectedMonth", targetMonth);
        out.put("availableMonths", availableMonths);
        out.put("callers", callers);
        out.put("entries", entryDtos);
        out.put("callerSummary", callerSummaries);
        out.put("monthlySummary", monthlySummary);
        out.put("versionHistory", correctionHistory);
        return out;
    }

    @Transactional(readOnly = true)
    public byte[] exportDailyTrackerExcel(LocalDate reportingDate, String callerName) {
        String month = reportingDate != null ? reportingDate.toString().substring(0, 7) : null;
        return exportDailyTrackerExcel(month, reportingDate, callerName);
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public byte[] exportDailyTrackerExcel(String month, LocalDate reportingDate, String callerName) {
        Map<String, Object> data = getDailyTracker(month, reportingDate, callerName);
        List<String> callers = (List<String>) data.get("callers");
        List<Map<String, Object>> entries = (List<Map<String, Object>>) data.get("entries");
        List<Map<String, Object>> callerSummary = (List<Map<String, Object>>) data.get("callerSummary");

        try (SXSSFWorkbook wb = new SXSSFWorkbook(200);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.setCompressTempFiles(true);
            Sheet sheet = wb.createSheet("Daily Collection Tracker");

            CellStyle hdrStyle = wb.createCellStyle();
            Font hdrFont = wb.createFont();
            hdrFont.setBold(true);
            hdrFont.setColor(IndexedColors.WHITE.getIndex());
            hdrStyle.setFont(hdrFont);
            hdrStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            hdrStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            List<String> headers = new ArrayList<>();
            headers.add("Date");
            headers.add("Row Type");
            headers.add("Target #");
            headers.add("Target Value");
            headers.add("Source Cum Target #");
            headers.add("Source Cum Target Value");
            headers.add("Recalculated Cum Target #");
            headers.add("Recalculated Cum Target Value");
            for (String c : callers) {
                headers.add(c + " #");
                headers.add(c + " Value");
            }
            headers.add("Source Total #");
            headers.add("Source Total Value");
            headers.add("Calculated Total #");
            headers.add("Calculated Total Value");

            Row hr = sheet.createRow(0);
            for (int c = 0; c < headers.size(); c++) {
                Cell cell = hr.createCell(c);
                cell.setCellValue(headers.get(c));
                cell.setCellStyle(hdrStyle);
            }

            int rIdx = 1;
            for (Map<String, Object> e : entries) {
                Row row = sheet.createRow(rIdx++);
                int col = 0;
                row.createCell(col++).setCellValue(e.get("trackerDate") != null ? e.get("trackerDate").toString()
                        : ("TOTAL".equals(e.get("rowType")) ? "Total" : ""));
                row.createCell(col++).setCellValue(e.get("rowType") != null ? e.get("rowType").toString() : "DAILY");
                writeInt(row, col++, (Integer) e.get("targetCount"));
                writeDec(row, col++, (BigDecimal) e.get("targetValue"));
                writeInt(row, col++, (Integer) e.get("cumulativeTargetCount"));
                writeDec(row, col++, (BigDecimal) e.get("cumulativeTargetValue"));
                writeInt(row, col++, (Integer) e.get("calculatedCumulativeTargetCount"));
                writeDec(row, col++, (BigDecimal) e.get("calculatedCumulativeTargetValue"));

                Map<String, Object> sc = (Map<String, Object>) e.get("sourceCallerCounts");
                Map<String, Object> sv = (Map<String, Object>) e.get("sourceCallerValues");
                for (String c : callers) {
                    writeInt(row, col++, sc.get(c) != null ? toInt(sc.get(c)) : null);
                    writeDec(row, col++, sv.get(c) != null ? toBigDecimal(sv.get(c)) : null);
                }
                writeInt(row, col++, (Integer) e.get("totalCollectionCount"));
                writeDec(row, col++, (BigDecimal) e.get("totalCollectionValue"));
                writeInt(row, col++, (Integer) e.get("calculatedTotalCount"));
                writeDec(row, col++, (BigDecimal) e.get("calculatedTotalValue"));
            }

            Sheet summarySheet = wb.createSheet("Caller Monthly Summary");
            Row shr = summarySheet.createRow(0);
            String[] sCols = {"Caller Name", "Source MTD #", "Source MTD Value", "Calculated Payment #", "Calculated Payment Value"};
            for (int c = 0; c < sCols.length; c++) {
                Cell cell = shr.createCell(c);
                cell.setCellValue(sCols[c]);
                cell.setCellStyle(hdrStyle);
            }
            int sIdx = 1;
            for (Map<String, Object> cs : callerSummary) {
                Row row = summarySheet.createRow(sIdx++);
                row.createCell(0).setCellValue(cs.get("callerName") != null ? cs.get("callerName").toString() : "");
                writeInt(row, 1, toInt(cs.get("sourceCount")));
                writeDec(row, 2, toBigDecimal(cs.get("sourceValue")));
                writeInt(row, 3, toInt(cs.get("calculatedCount")));
                writeDec(row, 4, toBigDecimal(cs.get("calculatedValue")));
            }

            wb.write(out);
            wb.dispose();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to export Daily Collection Tracker Excel.", ex);
        }
    }

    private Map<String, OcbcPerformanceRow> collectCallersForDate(LocalDate date, String state) {
        Map<String, OcbcPerformanceRow> map = new LinkedHashMap<>();
        for (OcbcPerformanceReport rep : reportRepository.findByReportDateOrderByUploadedAtDesc(date)) {
            if (StringUtils.hasText(state) && (rep.getState() == null || !rep.getState().equalsIgnoreCase(state.trim()))) {
                continue;
            }
            for (OcbcPerformanceRow row : rep.getRows()) {
                if (!StringUtils.hasText(row.getCallerName())) continue;
                String key = row.getCallerName().trim().toLowerCase(Locale.ROOT);
                map.putIfAbsent(key, row);
            }
        }
        return map;
    }

    private BigDecimal subtractNullable(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) return null;
        return (a != null ? a : BigDecimal.ZERO).subtract(b != null ? b : BigDecimal.ZERO);
    }

    private Map<String, Object> initRegionalAgg(String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("state", name);
        m.put("callerCount", 0);
        m.put("allocationCount", 0);
        m.put("monthTarget", BigDecimal.ZERO);
        m.put("mtdCollectionCount", 0);
        m.put("mtdCollectionValue", BigDecimal.ZERO);
        m.put("todayCollectionCount", 0);
        m.put("todayCollectionValue", BigDecimal.ZERO);
        m.put("tomorrowPlanCount", 0);
        m.put("ptpStockCount", 0);
        m.put("ptpStockValue", BigDecimal.ZERO);
        m.put("freshPtpCount", 0);
        m.put("freshPtpValue", BigDecimal.ZERO);
        return m;
    }

    private void addInt(Map<String, Object> m, String key, Integer val) {
        if (val == null) return;
        m.put(key, ((Number) m.get(key)).intValue() + val);
    }

    private void addDec(Map<String, Object> m, String key, BigDecimal val) {
        if (val == null) return;
        m.put(key, ((BigDecimal) m.get(key)).add(val));
    }

    private GridData parseExcelToGrid(InputStream is) throws IOException {
        try (Workbook wb = WorkbookFactory.create(is)) {
            if (wb.getNumberOfSheets() == 0) throw new IllegalArgumentException("Workbook contains no sheets.");
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter();
            int lastRow = sheet.getLastRowNum();
            int maxCols = 0;
            for (int r = 0; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row != null && row.getLastCellNum() > maxCols) {
                    maxCols = row.getLastCellNum();
                }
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
            return new GridData(rows, sheet.getMergedRegions(), maxCols);
        }
    }

    private GridData parseCsvToGrid(InputStream is) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        int maxCols = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (rows.isEmpty() && line.startsWith("\uFEFF")) line = line.substring(1);
                List<String> cols = splitCsv(line);
                if (cols.size() > maxCols) maxCols = cols.size();
                rows.add(cols);
            }
        }
        return new GridData(rows, List.of(), maxCols);
    }

    private int detectHeaderRowIndex(List<List<String>> rows) {
        int limit = Math.min(rows.size(), 15);
        for (int r = 0; r < limit; r++) {
            for (String cell : rows.get(r)) {
                if (!StringUtils.hasText(cell)) continue;
                String norm = cell.trim().toLowerCase(Locale.ROOT);
                if (norm.contains("caller") || norm.contains("tc name") || norm.contains("telecaller")) {
                    return r;
                }
            }
        }
        for (int r = 0; r < limit; r++) {
            long nonEmpty = rows.get(r).stream().filter(StringUtils::hasText).count();
            if (nonEmpty >= 3) return r;
        }
        return 0;
    }

    private boolean isSubHeaderRow(List<String> row) {
        int subHits = 0;
        for (String c : row) {
            if (!StringUtils.hasText(c)) continue;
            String n = c.trim().toLowerCase(Locale.ROOT);
            if (n.equals("count") || n.equals("nos") || n.equals("no") || n.equals("value")
                    || n.equals("amt") || n.equals("amount") || n.equals("val") || n.contains("%")) {
                subHits++;
            }
        }
        return subHits >= 2;
    }

    private List<String> buildCombinedHeaders(GridData grid, int startRow, int endRow, int maxCols) {
        String[] top = new String[maxCols];
        String[] sub = new String[maxCols];

        List<String> rTop = grid.rows().get(startRow);
        for (int c = 0; c < maxCols; c++) {
            top[c] = c < rTop.size() ? cleanNull(rTop.get(c)) : null;
        }

        // Unwrap merged regions strictly inside the header band
        for (CellRangeAddress range : grid.mergedRegions()) {
            if (range.getFirstRow() >= startRow && range.getFirstRow() <= endRow) {
                String masterVal = (range.getFirstRow() < grid.rows().size() && range.getFirstColumn() < grid.rows().get(range.getFirstRow()).size())
                        ? cleanNull(grid.rows().get(range.getFirstRow()).get(range.getFirstColumn()))
                        : null;
                if (StringUtils.hasText(masterVal) && range.getFirstRow() == startRow) {
                    for (int c = range.getFirstColumn(); c <= Math.min(range.getLastColumn(), maxCols - 1); c++) {
                        top[c] = masterVal;
                    }
                }
            }
        }

        if (endRow > startRow) {
            List<String> rSub = grid.rows().get(endRow);
            for (int c = 0; c < maxCols; c++) {
                sub[c] = c < rSub.size() ? cleanNull(rSub.get(c)) : null;
            }
            // Handle pasted/CSV two-row headers where super-header wasn't merged above a paired sub-header ("Value"/"Amt")
            for (int c = 1; c < maxCols; c++) {
                if (!StringUtils.hasText(top[c]) && StringUtils.hasText(sub[c]) && isSubHeaderToken(sub[c]) && StringUtils.hasText(top[c - 1])) {
                    top[c] = top[c - 1];
                }
            }
        }

        List<String> combined = new ArrayList<>(maxCols);
        for (int c = 0; c < maxCols; c++) {
            String t = top[c];
            String s = sub[c];
            if (StringUtils.hasText(t) && StringUtils.hasText(s) && !t.equalsIgnoreCase(s)) {
                combined.add(t + " | " + s);
            } else if (StringUtils.hasText(t)) {
                combined.add(t);
            } else if (StringUtils.hasText(s)) {
                combined.add(s);
            } else {
                combined.add("Column_" + (c + 1));
            }
        }
        return combined;
    }

    private boolean isSubHeaderToken(String s) {
        String n = s.trim().toLowerCase(Locale.ROOT);
        return n.equals("count") || n.equals("nos") || n.equals("no")
                || n.equals("value") || n.equals("amt") || n.equals("amount") || n.equals("val");
    }

    private List<ColumnMapping> mapOcbcColumns(List<String> headers) {
        List<ColumnMapping> list = new ArrayList<>(headers.size());
        for (int i = 0; i < headers.size(); i++) {
            String label = headers.get(i);
            String norm = label.toLowerCase(Locale.ROOT).replaceAll("[\\s\\-|/]+", "_");
            String key = resolveCanonicalKey(norm);
            list.add(new ColumnMapping(i, label, key));
        }
        return list;
    }

    private String resolveCanonicalKey(String norm) {
        if (norm.contains("caller") || norm.contains("tc_name") || norm.equals("name") || norm.contains("telecaller")) {
            return "caller_name";
        }
        if (norm.equals("state") || norm.equals("region") || norm.contains("state_")) {
            return "state_or_region";
        }
        if (norm.contains("alloc")) {
            return (norm.contains("val") || norm.contains("amt")) ? "allocation_value" : "allocation_count";
        }
        if (norm.contains("target")) {
            return "month_target";
        }
        if (norm.contains("mtd")) {
            return (norm.contains("val") || norm.contains("amt") || norm.contains("amount")) ? "mtd_value" : "mtd_count";
        }
        if (norm.contains("today") || norm.contains("ftd")) {
            return (norm.contains("val") || norm.contains("amt") || norm.contains("amount")) ? "today_value" : "today_count";
        }
        if (norm.contains("tomorrow") || norm.contains("tmrw") || norm.contains("plan")) {
            return (norm.contains("val") || norm.contains("amt")) ? "tomorrow_value" : "tomorrow_count";
        }
        if (norm.contains("fresh") && norm.contains("ptp")) {
            return (norm.contains("val") || norm.contains("amt") || norm.contains("amount")) ? "fresh_ptp_value" : "fresh_ptp_count";
        }
        if (norm.contains("ptp") || norm.contains("stock")) {
            return (norm.contains("val") || norm.contains("amt") || norm.contains("amount")) ? "ptp_stock_value" : "ptp_stock_count";
        }
        if (norm.contains("ror")) {
            return "ror_percent";
        }
        return "extra:" + norm;
    }

    private void applyOcbcField(OcbcPerformanceRow row,
                                String key,
                                String headerLabel,
                                String rawVal,
                                Map<String, String> extras) {
        if (rawVal == null) return;
        switch (key) {
            case "caller_name" -> row.setCallerName(rawVal);
            case "state_or_region" -> row.setStateOrRegion(rawVal);
            case "allocation_count" -> row.setAllocationCount(parseIntOrNull(rawVal));
            case "allocation_value" -> row.setAllocationValue(parseDecOrNull(rawVal));
            case "month_target" -> row.setMonthTarget(parseDecOrNull(rawVal));
            case "mtd_count" -> row.setMtdCollectionCount(parseIntOrNull(rawVal));
            case "mtd_value" -> row.setMtdCollectionValue(parseDecOrNull(rawVal));
            case "today_count" -> row.setTodayCollectionCount(parseIntOrNull(rawVal));
            case "today_value" -> row.setTodayCollectionValue(parseDecOrNull(rawVal));
            case "tomorrow_count" -> row.setTomorrowPlanCount(parseIntOrNull(rawVal));
            case "tomorrow_value" -> row.setTomorrowPlanValue(parseDecOrNull(rawVal));
            case "ptp_stock_count" -> row.setPtpStockCount(parseIntOrNull(rawVal));
            case "ptp_stock_value" -> row.setPtpStockValue(parseDecOrNull(rawVal));
            case "ror_percent" -> row.setRorPercent(parsePercentOrNull(rawVal));
            case "fresh_ptp_count" -> row.setFreshPtpCount(parseIntOrNull(rawVal));
            case "fresh_ptp_value" -> row.setFreshPtpValue(parseDecOrNull(rawVal));
            default -> {
                if (!headerLabel.startsWith("Column_")) {
                    extras.put(headerLabel, rawVal);
                }
            }
        }
    }

    private boolean hasAnyMetric(OcbcPerformanceRow r) {
        return r.getAllocationCount() != null || r.getMonthTarget() != null || r.getMtdCollectionCount() != null
                || r.getMtdCollectionValue() != null || r.getTodayCollectionCount() != null || r.getTodayCollectionValue() != null
                || r.getPtpStockCount() != null || r.getPtpStockValue() != null || r.getFreshPtpCount() != null;
    }

    private String findBannerValue(List<List<String>> bannerRows, String... hints) {
        for (List<String> row : bannerRows) {
            for (int c = 0; c < row.size(); c++) {
                String cell = cleanNull(row.get(c));
                if (cell == null) continue;
                String lower = cell.toLowerCase(Locale.ROOT);
                for (String hint : hints) {
                    if (lower.contains(hint)) {
                        if (cell.contains(":")) {
                            String after = cell.substring(cell.indexOf(':') + 1).trim();
                            if (StringUtils.hasText(after)) return after;
                        }
                        if (c + 1 < row.size() && StringUtils.hasText(row.get(c + 1))) {
                            return row.get(c + 1).trim();
                        }
                        if (hint.equals("ocbc") && lower.contains("ocbc")) {
                            return cell.trim();
                        }
                    }
                }
            }
        }
        return null;
    }

    private LocalDate parseDateFromBanner(List<List<String>> bannerRows) {
        for (List<String> row : bannerRows) {
            for (String cell : row) {
                String val = cleanNull(cell);
                if (val == null) continue;
                String candidate = val.contains(":") ? val.substring(val.indexOf(':') + 1).trim() : val;
                LocalDate d = tryParseDate(candidate);
                if (d != null) return d;
            }
        }
        return null;
    }

    private LocalDate tryParseDate(String s) {
        if (!StringUtils.hasText(s)) return null;
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDate.parse(s.trim(), fmt); } catch (Exception ignored) { }
        }
        return null;
    }

    private Integer parseIntOrNull(String raw) {
        BigDecimal d = parseDecOrNull(raw);
        return d != null ? d.intValue() : null;
    }

    private BigDecimal parseDecOrNull(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String c = raw.replaceAll("[₹$,\\s]", "");
        if (!StringUtils.hasText(c) || "-".equals(c)) return null;
        try { return new BigDecimal(c); } catch (Exception e) { return null; }
    }

    private BigDecimal parsePercentOrNull(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String c = raw.replaceAll("[%\\s,]", "");
        if (!StringUtils.hasText(c) || "-".equals(c)) return null;
        try { return new BigDecimal(c); } catch (Exception e) { return null; }
    }

    private String extractCell(Cell cell, DataFormatter fmt) {
        if (cell == null) return null;
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        if (type == CellType.BLANK || type == CellType.ERROR) return null;
        if (type == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            }
            return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
        }
        String t = fmt.formatCellValue(cell);
        return t != null ? t.trim() : null;
    }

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

    private Map<String, Object> toReportDto(OcbcPerformanceReport r, boolean includeRows) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", r.getId());
        dto.put("bankReportName", r.getBankReportName());
        dto.put("reportDate", r.getReportDate());
        dto.put("reportMonth", r.getReportMonth());
        dto.put("isCurrent", r.isCurrent());
        dto.put("versionNumber", r.getVersionNumber());
        dto.put("supersededAt", r.getSupersededAt());
        dto.put("supersededByBatchId", r.getSupersededByBatchId());
        dto.put("state", r.getState());
        dto.put("originalFileName", r.getOriginalFileName());
        dto.put("uploadedBy", r.getUploadedBy());
        dto.put("uploadedAt", r.getUploadedAt());
        dto.put("rowCount", r.getRows().size());
        dto.put("dailyBatchId", r.getDailyBatchId());
        dto.put("sourceOrigin", r.getSourceOrigin());
        dto.put("hasDiscrepancies", r.isHasDiscrepancies());
        dto.put("reconciliationDiscrepancies", parseJsonMapList(r.getReconciliationJson()));
        dto.put("rawHeaders", parseJsonList(r.getRawHeadersJson()));
        dto.put("detectedMappings", parseJsonMapList(r.getDetectedMappingJson()));
        if (includeRows) {
            dto.put("rows", r.getRows().stream().map(row -> toRowDto(row, r)).toList());
        }
        return dto;
    }

    private Map<String, Object> toRowDto(OcbcPerformanceRow row, OcbcPerformanceReport rep) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", row.getId());
        m.put("reportId", rep.getId());
        m.put("reportDate", rep.getReportDate());
        m.put("rowOrder", row.getRowOrder());
        m.put("rowType", row.getRowType());
        m.put("callerName", row.getCallerName());
        m.put("teamLeadName", row.getTeamLeadName());
        m.put("dataOrigin", row.getDataOrigin());
        m.put("stateOrRegion", row.getStateOrRegion());
        m.put("allocationCount", row.getAllocationCount());
        m.put("allocationValue", row.getAllocationValue());
        m.put("monthTarget", row.getMonthTarget());
        m.put("mtdCollectionCount", row.getMtdCollectionCount());
        m.put("mtdCollectionValue", row.getMtdCollectionValue());
        m.put("todayCollectionCount", row.getTodayCollectionCount());
        m.put("todayCollectionValue", row.getTodayCollectionValue());
        m.put("tomorrowPlanCount", row.getTomorrowPlanCount());
        m.put("tomorrowPlanValue", row.getTomorrowPlanValue());
        m.put("ptpStockCount", row.getPtpStockCount());
        m.put("ptpStockValue", row.getPtpStockValue());
        m.put("rorPercent", row.getRorPercent());
        m.put("freshPtpCount", row.getFreshPtpCount());
        m.put("freshPtpValue", row.getFreshPtpValue());
        m.put("calculatedMtdCount", row.getCalculatedMtdCount());
        m.put("calculatedMtdValue", row.getCalculatedMtdValue());
        m.put("calculatedTodayCount", row.getCalculatedTodayCount());
        m.put("calculatedTodayValue", row.getCalculatedTodayValue());
        m.put("calculatedPtpStockCount", row.getCalculatedPtpStockCount());
        m.put("calculatedPtpStockValue", row.getCalculatedPtpStockValue());
        m.put("calculatedRorPercent", row.getCalculatedRorPercent());
        m.put("extraMetrics", parseJsonMap(row.getExtraMetricsJson()));
        return m;
    }

    private void writeInt(Row row, int col, Integer v) {
        if (v != null) row.createCell(col).setCellValue(v);
    }

    private void writeDec(Row row, int col, BigDecimal v) {
        if (v != null) row.createCell(col).setCellValue(v.doubleValue());
    }

    private boolean isBlankRow(List<String> vals) {
        for (String v : vals) if (StringUtils.hasText(v)) return false;
        return true;
    }

    private String cleanNull(String val) {
        if (!StringUtils.hasText(val)) return null;
        String t = val.trim();
        return ("NULL".equalsIgnoreCase(t) || "N/A".equalsIgnoreCase(t)) ? null : t;
    }

    private String storeFile(byte[] bytes, String fileName) {
        try {
            Path dir = Paths.get(uploadDirRoot, "ocbc");
            Files.createDirectories(dir);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path target = dir.resolve(ts + "_" + fileName);
            Files.write(target, bytes);
            return target.toString();
        } catch (IOException ex) {
            return null;
        }
    }

    private String sanitizeFileName(String name) {
        if (name == null) return "ocbc_report.xlsx";
        String cleaned = name.replace("\\", "/");
        int idx = cleaned.lastIndexOf('/');
        return idx >= 0 ? cleaned.substring(idx + 1) : cleaned;
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "[]"; }
    }

    private List<String> parseJsonList(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<Map<String, Object>> parseJsonMapList(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private Map<String, String> parseJsonMap(String json) {
        if (!StringUtils.hasText(json)) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }

    private Map<String, Object> parseJsonObjMap(String json) {
        if (!StringUtils.hasText(json)) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number n) return n.intValue();
        try { return new BigDecimal(val.toString().trim()).intValue(); } catch (Exception e) { return 0; }
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal b) return b;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try { return new BigDecimal(val.toString().trim()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private record GridData(List<List<String>> rows, List<CellRangeAddress> mergedRegions, int maxCols) {}

    private record ColumnMapping(int index, String headerLabel, String canonicalKey) {
        Map<String, Object> summaryMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("columnIndex", index);
            m.put("excelHeader", headerLabel);
            m.put("mappedField", canonicalKey);
            return m;
        }
    }
}
