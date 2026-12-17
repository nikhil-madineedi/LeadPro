package com.recovery.crm.repository;

import com.recovery.crm.entity.CustomerSourceData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerSourceDataRepository extends JpaRepository<CustomerSourceData, Long> {
    Optional<CustomerSourceData> findByCustomerId(Long customerId);
}
