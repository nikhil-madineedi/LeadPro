package com.recovery.crm.repository;

import com.recovery.crm.entity.DailyActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface DailyActivityLogRepository extends JpaRepository<DailyActivityLog, Long>, JpaSpecificationExecutor<DailyActivityLog> {

    List<DailyActivityLog> findByCustomerIdOrderByContactDateTimeDesc(Long customerId);

    @Query("SELECT l FROM DailyActivityLog l JOIN FETCH l.customer ORDER BY l.contactDateTime DESC")
    List<DailyActivityLog> findAllWithCustomerOrderByContactDateTimeDesc();

    @Query("SELECT COUNT(DISTINCT l.customer.id) FROM DailyActivityLog l WHERE l.contactDateTime >= :start AND l.contactDateTime < :end")
    long countDistinctCustomersContactedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT l.employeeName, COUNT(l), COUNT(DISTINCT l.customer.id) " +
           "FROM DailyActivityLog l GROUP BY l.employeeName ORDER BY COUNT(l) DESC")
    List<Object[]> summarizeByEmployee();

    @Query("SELECT l.employeeName, COUNT(l), COUNT(DISTINCT l.customer.id) " +
           "FROM DailyActivityLog l WHERE l.contactDateTime >= :start AND l.contactDateTime < :end " +
           "GROUP BY l.employeeName ORDER BY COUNT(l) DESC")
    List<Object[]> summarizeByEmployeeBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
