package com.recovery.crm.controller;

import com.recovery.crm.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/preview")
    public ResponseEntity<java.util.Map<String, Object>> previewReport(
            @RequestParam(defaultValue = "N1_CUSTOMERS") String type,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String callerName,
            @RequestParam(required = false) String cdBucket,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String ptpStatus,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate
    ) {
        ReportService.ReportFilter filter = ReportService.ReportFilter.of(
                type, date, fromDate, toDate, asOfDate, regionId, employeeId,
                callerName, cdBucket, paymentStatus, ptpStatus, state
        );
        return ResponseEntity.ok(reportService.previewReport(filter));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "ALL_CUSTOMERS") String type,
            @RequestParam(required = false) String cdBucket,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String callerName,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String ptpStatus,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate
    ) {
        ReportService.ReportFilter filter = ReportService.ReportFilter.of(
                type, date, fromDate, toDate, asOfDate, regionId, employeeId,
                callerName, cdBucket, paymentStatus, ptpStatus, state
        );
        byte[] bytes = reportService.exportReport(filter);
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "report_" + type.toLowerCase() + "_" + ts + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(XLSX_MEDIA_TYPE)
                .body(bytes);
    }
}
