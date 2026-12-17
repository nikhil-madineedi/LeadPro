package com.recovery.crm.repository;

import com.recovery.crm.entity.RegionTelecallerMapping;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegionTelecallerMappingRepository extends JpaRepository<RegionTelecallerMapping, Long> {
    Optional<RegionTelecallerMapping> findByRegionId(Long regionId);
    List<RegionTelecallerMapping> findAllByOrderByRegionNameAsc();
}
