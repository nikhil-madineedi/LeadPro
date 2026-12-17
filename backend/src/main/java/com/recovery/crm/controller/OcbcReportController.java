package com.recovery.crm.controller;

import com.recovery.crm.service.OcbcReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ocbc-reports")
public class OcbcReportController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final OcbcReportService ocbcReportService;

    public OcbcReportController(OcbcReportService ocbcReportService) {
        this.ocbcReportService = ocbcReportService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadReport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String bankReportName
    ) {
        return ResponseEntity.ok(ocbcReportService.uploadOcbcReport(file, reportDate, state, bankReportName));
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listReports(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
            @RequestParam(required = false) String state
    ) {
        return ResponseEntity.ok(ocbcReportService.listReports(reportDate, state));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String state
    ) {
        return ResponseEntity.ok(ocbcReportService.getSummary(reportDate, month, state));
    }

    @GetMapping("/compare")
    public ResponseEntity<Map<String, Object>> compareDates(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String state
    ) {
        return ResponseEntity.ok(ocbcReportService.compareDates(dateFrom, dateTo, state));
    }

    @GetMapping("/versions")
    public ResponseEntity<List<Map<String, Object>>> getVersions(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate
    ) {
        return ResponseEntity.ok(ocbcReportService.getVersionsForDate(reportDate));
    }

    @GetMapping("/daily-tracker")
    public ResponseEntity<Map<String, Object>> getDailyTracker(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportingDate,
            @RequestParam(required = false) String callerName
    ) {
        return ResponseEntity.ok(ocbcReportService.getDailyTracker(month, reportingDate, callerName));
    }

    @GetMapping("/daily-tracker/export")
    public ResponseEntity<byte[]> exportDailyTracker(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportingDate,
            @RequestParam(required = false) String callerName
    ) {
        byte[] bytes = ocbcReportService.exportDailyTrackerExcel(month, reportingDate, callerName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"daily_collection_tracker.xlsx\"")
                .contentType(XLSX_MEDIA_TYPE)
                .body(bytes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getReport(@PathVariable Long id) {
        return ResponseEntity.ok(ocbcReportService.getReportById(id));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> exportReport(@PathVariable Long id) {
        byte[] bytes = ocbcReportService.exportReportExcel(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ocbc_npa_report_" + id + ".xlsx\"")
                .contentType(XLSX_MEDIA_TYPE)
                .body(bytes);
    }
}
