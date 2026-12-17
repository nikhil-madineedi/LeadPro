package com.recovery.crm.controller;

import com.recovery.crm.dto.BptpRecordDto;
import com.recovery.crm.dto.CreateBptpRequestDto;
import com.recovery.crm.service.BptpService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bptp")
public class BptpController {

    private final BptpService bptpService;

    public BptpController(BptpService bptpService) {
        this.bptpService = bptpService;
    }

    @GetMapping
    public ResponseEntity<List<BptpRecordDto>> getBptps(
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String cdBucket,
            @RequestParam(required = false) Long customerDbId
    ) {
        return ResponseEntity.ok(bptpService.getBptps(filter, employeeId, cdBucket, customerDbId));
    }

    @PostMapping
    public ResponseEntity<BptpRecordDto> createBptp(@Valid @RequestBody CreateBptpRequestDto request) {
        return ResponseEntity.ok(bptpService.createBptp(request));
    }
}
