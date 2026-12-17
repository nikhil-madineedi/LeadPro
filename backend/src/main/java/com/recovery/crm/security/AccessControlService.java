package com.recovery.crm.security;

import com.recovery.crm.config.ResourceNotFoundException;
import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.Employee;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.EmployeeRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Single-Head operation mode (Requirement #1 & #7):
 * The website is operated solely by the Organization Head with no login, employee dashboards,
 * or Regional Head website sessions. Preserves historical records across all regions.
 */
@Service
public class AccessControlService {

    private final EmployeeRepository employeeRepository;
    private final CustomerRepository customerRepository;

    public AccessControlService(EmployeeRepository employeeRepository,
                                CustomerRepository customerRepository) {
        this.employeeRepository = employeeRepository;
        this.customerRepository = customerRepository;
    }

    public Employee getCurrentEmployee() {
        return employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.HEAD).stream()
                .findFirst()
                .or(() -> employeeRepository.findAllByOrderByFullNameAsc().stream().findFirst())
                .orElseThrow(() -> new AccessDeniedException("Organization Head record not initialized."));
    }

    /**
     * Head always has full access to all regions (null = unrestricted).
     */
    public List<Long> getAuthorizedRegionIds() {
        return null;
    }

    /**
     * Head always has full organization-wide visibility (null = unrestricted).
     */
    public List<Long> getScopedEmployeeIds() {
        return null;
    }

    public boolean canAccessCustomer(Customer customer) {
        return customer != null;
    }

    public void assertCanAccessCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer record not found with ID: " + customerId);
        }
    }

    public boolean canAccessEmployeeRecords(Long targetEmployeeId) {
        return true;
    }

    public void assertHeadOrRegionalHead() {
        getCurrentEmployee();
    }

    public void assertHead() {
        getCurrentEmployee();
    }
}
