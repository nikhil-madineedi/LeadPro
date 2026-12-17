package com.recovery.crm.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.dto.ExcelUploadResponseDto;
import com.recovery.crm.entity.EmailAttachmentLog;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.repository.EmailAttachmentLogRepository;
import com.recovery.crm.security.AccessControlService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Handles Outlook email attachment ingestion via Microsoft Graph API,
 * validates Excel sheets using ExcelService without importing automatically,
 * and enforces manual Head approval before importing N1/N2/N3 records into MySQL.
 */
@Service
public class EmailAutomationService {

    private static final Logger log = LoggerFactory.getLogger(EmailAutomationService.class);

    private final EmailAttachmentLogRepository emailLogRepository;
    private final ExcelService excelService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.graph.tenant-id:}")
    private String tenantId;

    @Value("${app.graph.client-id:}")
    private String clientId;

    @Value("${app.graph.client-secret:}")
    private String clientSecret;

    @Value("${app.graph.mailbox:recovery-imports@finrecover.local}")
    private String mailbox;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDirRoot;

    private int pollIntervalMinutes = 15;
    private boolean requireManualApproval = true;

    public EmailAutomationService(EmailAttachmentLogRepository emailLogRepository,
                                  ExcelService excelService,
                                  AccessControlService accessControlService,
                                  AuditService auditService,
                                  ObjectMapper objectMapper) {
        this.emailLogRepository = emailLogRepository;
        this.excelService = excelService;
        this.accessControlService = accessControlService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> getConfigStatus() {
        boolean configured = StringUtils.hasText(tenantId) && StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("provider", "Microsoft Graph (Outlook)");
        config.put("mailbox", mailbox);
        config.put("pollIntervalMinutes", pollIntervalMinutes);
        config.put("graphCredentialsConfigured", configured);
        config.put("requireManualApproval", requireManualApproval);
        return config;
    }

    public Map<String, Object> updateConfig(Map<String, Object> body) {
        accessControlService.assertHead();
        if (body.get("mailbox") instanceof String m && StringUtils.hasText(m)) {
            this.mailbox = m.trim();
        }
        if (body.get("pollIntervalMinutes") instanceof Number n) {
            this.pollIntervalMinutes = Math.max(5, Math.min(120, n.intValue()));
        }
        if (body.get("requireManualApproval") instanceof Boolean b) {
            this.requireManualApproval = b;
        }
        return getConfigStatus();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAttachments() {
        accessControlService.assertHead();
        return emailLogRepository.findAllByOrderByReceivedAtDesc().stream()
                .map(this::toResponseMap)
                .toList();
    }

    @Transactional
    public Map<String, Object> stageAttachment(MultipartFile file, String senderEmail, String subject) {
        accessControlService.assertHead();
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment.xlsx";
        try {
            byte[] bytes = file.getBytes();
            EmailAttachmentLog saved = saveStagedAttachment(
                    bytes,
                    fileName,
                    StringUtils.hasText(senderEmail) ? senderEmail.trim() : "bank-mis@partner.example",
                    StringUtils.hasText(subject) ? subject.trim() : "Incoming Bank Excel Attachment",
                    "LOCAL_" + System.currentTimeMillis()
            );
            return toResponseMap(saved);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read attachment file.");
        }
    }

    @Transactional
    public Map<String, Object> syncOutlookInbox() {
        accessControlService.assertHead();
        boolean configured = StringUtils.hasText(tenantId) && StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
        if (!configured) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("syncedCount", 0);
            res.put("graphCredentialsConfigured", false);
            res.put("message", "Microsoft Graph credentials (GRAPH_TENANT_ID, GRAPH_CLIENT_ID, GRAPH_CLIENT_SECRET) are not configured. You can stage test attachments directly or configure Graph env vars.");
            return res;
        }

        String token = fetchGraphAccessToken();
        int newCount = pollMessagesWithToken(token);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("syncedCount", newCount);
        res.put("graphCredentialsConfigured", true);
        res.put("message", "Synced " + newCount + " new Excel/CSV attachment(s) from Outlook mailbox " + mailbox + ".");
        return res;
    }

    @Transactional
    public Map<String, Object> approveAndImport(Long logId, boolean forceDuplicate) {
        accessControlService.assertHead();
        Employee actor = accessControlService.getCurrentEmployee();
        EmailAttachmentLog item = emailLogRepository.findById(logId)
                .orElseThrow(() -> new ResourceNotFoundException("Email attachment record not found: " + logId));

        if (item.getStatus() != EmailAttachmentLog.ApprovalStatus.PENDING_APPROVAL) {
            throw new IllegalArgumentException("Attachment #" + logId + " has already been processed (" + item.getStatus() + ").");
        }
        if (!StringUtils.hasText(item.getStagedFilePath())) {
            throw new IllegalArgumentException("No staged file path available for attachment #" + logId);
        }

        try {
            byte[] bytes = Files.readAllBytes(Paths.get(item.getStagedFilePath()));
            ExcelUploadResponseDto importResult = excelService.importBytes(bytes, item.getAttachmentName(), forceDuplicate);

            item.setStatus(EmailAttachmentLog.ApprovalStatus.APPROVED);
            item.setReviewedBy(actor.getFullName());
            item.setReviewedAt(LocalDateTime.now());
            item.setImportId(importResult.getImportId());
            emailLogRepository.save(item);

            auditService.record(actor, "APPROVE_EMAIL_IMPORT", "EmailAttachmentLog", item.getId(),
                    "Approved & imported '" + item.getAttachmentName() + "' (importId=" + importResult.getImportId() + ")");

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("attachment", toResponseMap(item));
            res.put("importResult", importResult);
            return res;
        } catch (IOException ex) {
            item.setStatus(EmailAttachmentLog.ApprovalStatus.FAILED);
            emailLogRepository.save(item);
            throw new IllegalArgumentException("Could not read staged attachment from disk.");
        }
    }

    @Transactional
    public Map<String, Object> rejectAttachment(Long logId) {
        accessControlService.assertHead();
        Employee actor = accessControlService.getCurrentEmployee();
        EmailAttachmentLog item = emailLogRepository.findById(logId)
                .orElseThrow(() -> new ResourceNotFoundException("Email attachment record not found: " + logId));

        item.setStatus(EmailAttachmentLog.ApprovalStatus.REJECTED);
        item.setReviewedBy(actor.getFullName());
        item.setReviewedAt(LocalDateTime.now());
        emailLogRepository.save(item);

        auditService.record(actor, "REJECT_EMAIL_IMPORT", "EmailAttachmentLog", item.getId(),
                "Rejected attachment '" + item.getAttachmentName() + "'");
        return toResponseMap(item);
    }

    private EmailAttachmentLog saveStagedAttachment(byte[] bytes,
                                                    String fileName,
                                                    String senderEmail,
                                                    String subject,
                                                    String graphMsgId) throws IOException {
        Map<String, Object> preview = excelService.previewValidationCounts(bytes, fileName);

        Path dir = Paths.get(uploadDirRoot, "email-staging");
        Files.createDirectories(dir);
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path stagedPath = dir.resolve(ts + "_" + fileName.replaceAll("[^a-zA-Z0-9._-]", "_"));
        Files.write(stagedPath, bytes);

        EmailAttachmentLog entity = new EmailAttachmentLog();
        entity.setSenderEmail(senderEmail);
        entity.setSubject(subject);
        entity.setGraphMessageId(graphMsgId);
        entity.setAttachmentName(fileName);
        entity.setAttachmentSizeBytes((long) bytes.length);
        entity.setStagedFilePath(stagedPath.toString());
        entity.setValidationSummaryJson(objectMapper.writeValueAsString(preview));
        entity.setStatus(EmailAttachmentLog.ApprovalStatus.PENDING_APPROVAL);
        return emailLogRepository.save(entity);
    }

    private String fetchGraphAccessToken() {
        String tokenUrl = "https://login.microsoftonline.com/" + tenantId + "/oauth2/v2.0/token";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);
        body.add("scope", "https://graph.microsoft.com/.default");
        body.add("grant_type", "client_credentials");

        ResponseEntity<JsonNode> response = restTemplate.postForEntity(tokenUrl, new HttpEntity<>(body, headers), JsonNode.class);
        if (response.getBody() == null || !response.getBody().has("access_token")) {
            throw new IllegalStateException("Failed to obtain Microsoft Graph access token.");
        }
        return response.getBody().get("access_token").asText();
    }

    private int pollMessagesWithToken(String token) {
        String url = "https://graph.microsoft.com/v1.0/users/" + mailbox
                + "/messages?$filter=hasAttachments eq true&$top=10&$select=id,subject,from,receivedDateTime";
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        ResponseEntity<JsonNode> msgResp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
        JsonNode messages = msgResp.getBody() != null ? msgResp.getBody().get("value") : null;
        if (messages == null || !messages.isArray()) {
            return 0;
        }

        int staged = 0;
        for (JsonNode msg : messages) {
            String msgId = msg.path("id").asText();
            String subject = msg.path("subject").asText("Bank Attachment");
            String sender = msg.path("from").path("emailAddress").path("address").asText("unknown@outlook.com");

            String attUrl = "https://graph.microsoft.com/v1.0/users/" + mailbox + "/messages/" + msgId + "/attachments";
            ResponseEntity<JsonNode> attResp = restTemplate.exchange(attUrl, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
            JsonNode atts = attResp.getBody() != null ? attResp.getBody().get("value") : null;
            if (atts == null || !atts.isArray()) continue;

            for (JsonNode att : atts) {
                String name = att.path("name").asText("");
                String lower = name.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".xlsx") && !lower.endsWith(".csv")) continue;
                if (emailLogRepository.existsByGraphMessageIdAndAttachmentName(msgId, name)) continue;

                String b64 = att.path("contentBytes").asText("");
                if (!StringUtils.hasText(b64)) continue;

                try {
                    byte[] bytes = Base64.getDecoder().decode(b64);
                    saveStagedAttachment(bytes, name, sender, subject, msgId);
                    staged++;
                } catch (Exception ex) {
                    log.warn("Failed staging Graph attachment '{}': {}", name, ex.getMessage());
                }
            }
        }
        return staged;
    }

    private Map<String, Object> toResponseMap(EmailAttachmentLog item) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", item.getId());
        m.put("senderEmail", item.getSenderEmail());
        m.put("subject", item.getSubject());
        m.put("graphMessageId", item.getGraphMessageId());
        m.put("attachmentName", item.getAttachmentName());
        m.put("attachmentSizeBytes", item.getAttachmentSizeBytes());
        m.put("status", item.getStatus().name());
        m.put("receivedAt", item.getReceivedAt());
        m.put("reviewedBy", item.getReviewedBy());
        m.put("reviewedAt", item.getReviewedAt());
        m.put("importId", item.getImportId());
        try {
            Map<String, Object> summary = StringUtils.hasText(item.getValidationSummaryJson())
                    ? objectMapper.readValue(item.getValidationSummaryJson(), new TypeReference<>() {})
                    : Map.of();
            m.put("validationSummary", summary);
        } catch (Exception ex) {
            m.put("validationSummary", Map.of());
        }
        return m;
    }
}
