package com.recovery.crm.controller;

import com.recovery.crm.service.RegionalHeadService;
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
import java.util.Map;

@RestController
@RequestMapping("/api/regional-heads")
public class RegionalHeadController {

    private final RegionalHeadService regionalHeadService;

    public RegionalHeadController(RegionalHeadService regionalHeadService) {
        this.regionalHeadService = regionalHeadService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllRegionalHeads() {
        return ResponseEntity.ok(regionalHeadService.getAllRegionalHeads());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createRegionalHead(@RequestBody Map<String, Object> request) {
        return ResponseEntity.ok(regionalHeadService.createRegionalHead(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateRegionalHead(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request
    ) {
        return ResponseEntity.ok(regionalHeadService.updateRegionalHead(id, request));
    }

    @PutMapping("/{id}/regions")
    public ResponseEntity<Map<String, Object>> updateRegions(
            @PathVariable Long id,
            @RequestBody Map<String, List<Long>> request
    ) {
        return ResponseEntity.ok(regionalHeadService.updateRegionsForRegionalHead(id, request.get("regionIds")));
    }

    @PostMapping("/sync-assignments")
    public ResponseEntity<Map<String, Object>> syncUnassignedCustomers(
            @RequestParam(defaultValue = "false") boolean includeReassign
    ) {
        return ResponseEntity.ok(regionalHeadService.syncCustomerAssignmentsByRegion(includeReassign));
    }
}
