package com.recovery.crm.repository;

import com.recovery.crm.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, Long> {
    Optional<Region> findByNameIgnoreCase(String name);
    Optional<Region> findByCodeIgnoreCase(String code);
    List<Region> findByStatusOrderByNameAsc(Region.Status status);
    List<Region> findAllByOrderByNameAsc();
}
