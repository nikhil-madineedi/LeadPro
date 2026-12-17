package com.recovery.crm.repository;

import com.recovery.crm.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmailIgnoreCase(String email);
    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);
    List<Employee> findByManagerIdAndActiveTrue(Long managerId);
    List<Employee> findByRegionIdAndActiveTrue(Long regionId);
    List<Employee> findByRoleOrderByFullNameAsc(Employee.Role role);
    List<Employee> findAllByOrderByFullNameAsc();
    List<Employee> findByActiveTrueOrderByFullNameAsc();
}
