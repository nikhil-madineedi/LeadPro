package com.recovery.crm.repository;

import com.recovery.crm.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    List<PaymentRecord> findByCustomerIdOrderByPaymentDateDesc(Long customerId);
    List<PaymentRecord> findByPtpRecordIdOrderByPaymentDateDesc(Long ptpId);

    @Query("SELECT p FROM PaymentRecord p JOIN FETCH p.customer LEFT JOIN FETCH p.region ORDER BY p.paymentDate DESC, p.createdAt DESC")
    List<PaymentRecord> findAllWithCustomerOrderByDateDesc();
}
