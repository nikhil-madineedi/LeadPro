package com.recovery.crm.controller;

import com.recovery.crm.dto.ExcelUploadResponseDto;
import com.recovery.crm.dto.ImportHistoryDto;
import com.recovery.crm.service.ExcelService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/excel")
public class ExcelUploadController {

    private final ExcelService excelService;

    public ExcelUploadController(ExcelService excelService) {
        this.excelService = excelService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExcelUploadResponseDto> uploadExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean force
    ) {
        return ResponseEntity.ok(excelService.importFile(file, force));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ImportHistoryDto>> getImportHistory() {
        return ResponseEntity.ok(excelService.getImportHistory());
    }
}
