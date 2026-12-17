package com.recovery.crm.service;

import com.recovery.crm.entity.AuditLog;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(Employee actor, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        if (actor != null) {
            log.setActorId(actor.getId());
            log.setActorName(actor.getFullName());
            log.setActorRole(actor.getRole().name());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }
}
