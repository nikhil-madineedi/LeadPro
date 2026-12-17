package com.recovery.crm.repository;

import com.recovery.crm.entity.BptpRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BptpRecordRepository extends JpaRepository<BptpRecord, Long> {

    List<BptpRecord> findByCustomerIdOrderByBrokenDateDesc(Long customerId);

    Optional<BptpRecord> findFirstByPtpRecordId(Long ptpId);

    @Query("SELECT b FROM BptpRecord b JOIN FETCH b.customer JOIN FETCH b.ptpRecord ORDER BY b.brokenDate DESC, b.createdAt DESC")
    List<BptpRecord> findAllWithDetailsOrderByBrokenDateDesc();
}
