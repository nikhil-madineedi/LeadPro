package com.recovery.crm.controller;

import com.recovery.crm.dto.ActivityLogDto;
import com.recovery.crm.dto.CreateActivityLogRequestDto;
import com.recovery.crm.service.ActivityLogService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @PostMapping("/customers/{id}/activities")
    public ResponseEntity<ActivityLogDto> addActivity(
            @PathVariable Long id,
            @Valid @RequestBody CreateActivityLogRequestDto request
    ) {
        return ResponseEntity.ok(activityLogService.addActivity(id, request));
    }

    @GetMapping("/customers/{id}/activities")
    public ResponseEntity<List<ActivityLogDto>> getCustomerActivities(@PathVariable Long id) {
        return ResponseEntity.ok(activityLogService.getActivitiesForCustomer(id));
    }

    @GetMapping("/activities")
    public ResponseEntity<List<ActivityLogDto>> getRecentActivities(
            @RequestParam(required = false) Long employeeId
    ) {
        return ResponseEntity.ok(activityLogService.getAllRecentActivities(employeeId));
    }
}
