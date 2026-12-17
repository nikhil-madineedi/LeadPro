package com.recovery.crm.repository;

import com.recovery.crm.entity.UserRegionAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRegionAssignmentRepository extends JpaRepository<UserRegionAssignment, Long> {
    List<UserRegionAssignment> findByUserIdAndActiveTrue(Long userId);
    List<UserRegionAssignment> findByRegionIdAndActiveTrue(Long regionId);
    Optional<UserRegionAssignment> findByUserIdAndRegionIdAndActiveTrue(Long userId, Long regionId);
}
