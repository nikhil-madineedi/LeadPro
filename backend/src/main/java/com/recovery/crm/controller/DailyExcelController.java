package com.recovery.crm.controller;

import com.recovery.crm.service.DailyExcelService;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/daily-excel")
public class DailyExcelController {

    private final DailyExcelService dailyExcelService;

    public DailyExcelController(DailyExcelService dailyExcelService) {
        this.dailyExcelService = dailyExcelService;
    }

    @PostMapping(value = "/stage", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> stageDailyExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportingDate
    ) {
        return ResponseEntity.ok(dailyExcelService.stageDailyExcel(file, reportingDate));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveBatch(@PathVariable Long id) {
        return ResponseEntity.ok(dailyExcelService.approveBatch(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Map<String, Object>> rejectBatch(@PathVariable Long id) {
        return ResponseEntity.ok(dailyExcelService.rejectBatch(id));
    }

    @GetMapping("/batches")
    public ResponseEntity<List<Map<String, Object>>> getBatches() {
        return ResponseEntity.ok(dailyExcelService.getBatches());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getBatchById(@PathVariable Long id) {
        return ResponseEntity.ok(dailyExcelService.getBatchById(id));
    }
}
