package com.recovery.crm.controller;

import com.recovery.crm.dto.RegionDto;
import com.recovery.crm.service.RegionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    public ResponseEntity<List<RegionDto>> getRegions() {
        return ResponseEntity.ok(regionService.getVisibleRegions());
    }

    @GetMapping("/tc-mappings")
    public ResponseEntity<List<Map<String, Object>>> getRegionTcMappings() {
        return ResponseEntity.ok(regionService.getRegionTcMappings());
    }

    @PostMapping
    public ResponseEntity<RegionDto> createRegion(@RequestBody RegionDto request) {
        return ResponseEntity.ok(regionService.createRegion(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RegionDto> updateRegion(@PathVariable Long id, @RequestBody RegionDto request) {
        return ResponseEntity.ok(regionService.updateRegion(id, request));
    }

    @PutMapping("/assign-head")
    public ResponseEntity<List<RegionDto>> bulkAssignHead(@RequestBody Map<String, Object> body) {
        List<Long> regionIds = body.get("regionIds") instanceof List<?> rawList
                ? rawList.stream().map(x -> Long.valueOf(x.toString())).toList()
                : List.of();
        Long regionalHeadId = body.get("regionalHeadId") != null && !body.get("regionalHeadId").toString().isBlank()
                ? Long.valueOf(body.get("regionalHeadId").toString())
                : null;
        String regionalHeadName = body.get("regionalHeadName") != null ? body.get("regionalHeadName").toString() : null;
        return ResponseEntity.ok(regionService.bulkAssignRegionalHead(regionIds, regionalHeadId, regionalHeadName));
    }
}
