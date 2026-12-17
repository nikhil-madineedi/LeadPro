package com.recovery.crm.controller;

import com.recovery.crm.dto.FollowUpsResponseDto;
import com.recovery.crm.service.FollowUpService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/followups")
public class FollowUpController {

    private final FollowUpService followUpService;

    public FollowUpController(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @GetMapping
    public ResponseEntity<FollowUpsResponseDto> getFollowUps() {
        return ResponseEntity.ok(followUpService.getFollowUps());
    }
}
