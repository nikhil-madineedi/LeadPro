package com.recovery.crm.repository;

import com.recovery.crm.entity.CustomerAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerAssignmentRepository extends JpaRepository<CustomerAssignment, Long> {
    Optional<CustomerAssignment> findFirstByCustomerIdAndActiveTrue(Long customerId);
    List<CustomerAssignment> findByCustomerIdOrderByAssignedAtDesc(Long customerId);
    List<CustomerAssignment> findByEmployeeIdAndActiveTrue(Long employeeId);
}
