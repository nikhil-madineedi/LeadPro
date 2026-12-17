package com.recovery.crm.repository;

import com.recovery.crm.entity.PtpRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PtpRecordRepository extends JpaRepository<PtpRecord, Long> {

    List<PtpRecord> findByCustomerIdOrderByCreatedDateDesc(Long customerId);

    @Query("SELECT p FROM PtpRecord p JOIN FETCH p.customer ORDER BY p.createdDate DESC")
    List<PtpRecord> findAllWithCustomerOrderByCreatedDateDesc();

    long countByStatus(PtpRecord.PtpStatus status);

    long countByStatusAndPromiseDate(PtpRecord.PtpStatus status, LocalDate promiseDate);

    @Query("SELECT COALESCE(SUM(p.promisedAmount), 0) FROM PtpRecord p WHERE p.status = :status")
    BigDecimal sumPromisedAmountByStatus(@Param("status") PtpRecord.PtpStatus status);

    @Query("SELECT COALESCE(SUM(p.promisedAmount), 0) FROM PtpRecord p WHERE p.status IN :statuses")
    BigDecimal sumPromisedAmountByStatuses(@Param("statuses") List<PtpRecord.PtpStatus> statuses);

    @Query("SELECT p FROM PtpRecord p JOIN FETCH p.customer WHERE p.status = 'ACTIVE' AND p.promiseDate < :today ORDER BY p.promiseDate ASC")
    List<PtpRecord> findOverdueActivePtpsForVerification(@Param("today") LocalDate today);
}
