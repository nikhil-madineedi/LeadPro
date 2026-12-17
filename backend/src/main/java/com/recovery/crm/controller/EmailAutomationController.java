package com.recovery.crm.controller;

import com.recovery.crm.service.EmailAutomationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/email-automation")
public class EmailAutomationController {

    private final EmailAutomationService emailAutomationService;

    public EmailAutomationController(EmailAutomationService emailAutomationService) {
        this.emailAutomationService = emailAutomationService;
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(emailAutomationService.getConfigStatus());
    }

    @PutMapping("/config")
    public ResponseEntity<Map<String, Object>> updateConfig(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(emailAutomationService.updateConfig(body));
    }

    @GetMapping("/attachments")
    public ResponseEntity<List<Map<String, Object>>> listAttachments() {
        return ResponseEntity.ok(emailAutomationService.listAttachments());
    }

    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncOutlookInbox() {
        return ResponseEntity.ok(emailAutomationService.syncOutlookInbox());
    }

    @PostMapping(value = "/stage", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> stageAttachment(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String senderEmail,
            @RequestParam(required = false) String subject
    ) {
        return ResponseEntity.ok(emailAutomationService.stageAttachment(file, senderEmail, subject));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Map<String, Object>> approve(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean force
    ) {
        return ResponseEntity.ok(emailAutomationService.approveAndImport(id, force));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Map<String, Object>> reject(@PathVariable Long id) {
        return ResponseEntity.ok(emailAutomationService.rejectAttachment(id));
    }
}
