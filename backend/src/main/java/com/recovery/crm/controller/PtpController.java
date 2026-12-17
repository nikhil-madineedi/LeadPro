package com.recovery.crm.controller;

import com.recovery.crm.dto.CreatePtpRequestDto;
import com.recovery.crm.dto.PtpRecordDto;
import com.recovery.crm.dto.UpdatePtpStatusRequestDto;
import com.recovery.crm.service.PtpService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ptp")
public class PtpController {

    private final PtpService ptpService;

    public PtpController(PtpService ptpService) {
        this.ptpService = ptpService;
    }

    @GetMapping
    public ResponseEntity<List<PtpRecordDto>> getPtps(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long customerDbId
    ) {
        return ResponseEntity.ok(ptpService.getPtps(status, customerDbId));
    }

    @PostMapping
    public ResponseEntity<PtpRecordDto> createPtp(@Valid @RequestBody CreatePtpRequestDto request) {
        return ResponseEntity.ok(ptpService.createPtp(request));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<PtpRecordDto> updatePtpStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePtpStatusRequestDto request
    ) {
        return ResponseEntity.ok(ptpService.updatePtpStatus(id, request));
    }
}
