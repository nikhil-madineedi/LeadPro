package com.recovery.crm.repository;

import com.recovery.crm.entity.EmailAttachmentLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailAttachmentLogRepository extends JpaRepository<EmailAttachmentLog, Long> {
    List<EmailAttachmentLog> findAllByOrderByReceivedAtDesc();
    boolean existsByGraphMessageIdAndAttachmentName(String graphMessageId, String attachmentName);
}
