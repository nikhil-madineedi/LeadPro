package com.recovery.crm.repository;

import com.recovery.crm.entity.CustomerRecoverySummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface CustomerRecoverySummaryRepository extends JpaRepository<CustomerRecoverySummary, Long> {

    List<CustomerRecoverySummary> findByCustomerIdIn(List<Long> customerIds);

    @Query("SELECT COUNT(s) FROM CustomerRecoverySummary s WHERE s.lastContactedAt >= :start AND s.lastContactedAt < :end")
    long countContactedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(s) FROM CustomerRecoverySummary s WHERE s.nextFollowUpDate = :date")
    long countFollowUpsOn(@Param("date") LocalDate date);

    @Query("SELECT COUNT(s) FROM CustomerRecoverySummary s WHERE s.nextFollowUpDate < :date")
    long countFollowUpsBefore(@Param("date") LocalDate date);

    @Query("SELECT s FROM CustomerRecoverySummary s JOIN FETCH s.customer c " +
           "WHERE s.nextFollowUpDate IS NOT NULL ORDER BY s.nextFollowUpDate ASC")
    List<CustomerRecoverySummary> findAllWithFollowUps();

    @Query("SELECT s FROM CustomerRecoverySummary s JOIN FETCH s.customer c " +
           "WHERE s.nextFollowUpDate >= :fromDate ORDER BY s.nextFollowUpDate ASC")
    List<CustomerRecoverySummary> findUpcomingFollowUps(@Param("fromDate") LocalDate fromDate);

    @Query("SELECT DISTINCT s.latestRecoveryStatus FROM CustomerRecoverySummary s " +
           "WHERE s.latestRecoveryStatus IS NOT NULL AND TRIM(s.latestRecoveryStatus) <> '' " +
           "ORDER BY s.latestRecoveryStatus")
    List<String> findDistinctRecoveryStatuses();
}
