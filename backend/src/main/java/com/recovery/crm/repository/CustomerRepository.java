package com.recovery.crm.repository;

import com.recovery.crm.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

    long countByCdBucket1IgnoreCase(String cdBucket1);

    long countByRegionId(Long regionId);

    @Query("SELECT COALESCE(SUM(c.osPrincipalMonthend), 0) FROM Customer c")
    BigDecimal sumOutstandingPrincipal();

    @Query("SELECT COALESCE(SUM(c.monthTad), 0) FROM Customer c")
    BigDecimal sumMonthTad();

    @Query("SELECT COALESCE(SUM(c.monthMad), 0) FROM Customer c")
    BigDecimal sumMonthMad();

    @Query("SELECT COUNT(DISTINCT c.state) FROM Customer c WHERE c.state IS NOT NULL AND TRIM(c.state) <> ''")
    long countDistinctStates();

    @Query("SELECT COUNT(DISTINCT c.city) FROM Customer c WHERE c.city IS NOT NULL AND TRIM(c.city) <> ''")
    long countDistinctCities();

    @Query("SELECT c.state, COUNT(c), COALESCE(SUM(c.osPrincipalMonthend), 0) " +
           "FROM Customer c GROUP BY c.state ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupByState();

    @Query("SELECT c.cdBucket1, COUNT(c), COALESCE(SUM(c.osPrincipalMonthend), 0) " +
           "FROM Customer c GROUP BY c.cdBucket1 ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupByCdBucket();

    @Query("SELECT c.occupation, COUNT(c), COALESCE(SUM(c.osPrincipalMonthend), 0) " +
           "FROM Customer c GROUP BY c.occupation ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupByOccupation();

    @Query("SELECT c.bank, COUNT(c), COALESCE(SUM(c.osPrincipalMonthend), 0), " +
           "COALESCE(SUM(c.monthTad), 0), COALESCE(SUM(c.monthMad), 0), MAX(c.reportingMonth) " +
           "FROM Customer c GROUP BY c.bank ORDER BY COUNT(c) DESC")
    List<Object[]> summarizeByBank();

    @Query("SELECT DISTINCT c.state FROM Customer c WHERE c.state IS NOT NULL AND TRIM(c.state) <> '' ORDER BY c.state")
    List<String> findDistinctStates();

    @Query("SELECT DISTINCT c.city FROM Customer c WHERE c.city IS NOT NULL AND TRIM(c.city) <> '' ORDER BY c.city")
    List<String> findDistinctCities();

    @Query("SELECT DISTINCT c.cdBucket1 FROM Customer c WHERE c.cdBucket1 IS NOT NULL AND TRIM(c.cdBucket1) <> '' ORDER BY c.cdBucket1")
    List<String> findDistinctCdBuckets1();

    @Query("SELECT DISTINCT c.occupation FROM Customer c WHERE c.occupation IS NOT NULL AND TRIM(c.occupation) <> '' ORDER BY c.occupation")
    List<String> findDistinctOccupations();

    @Query("SELECT DISTINCT c.agencyDecember FROM Customer c WHERE c.agencyDecember IS NOT NULL AND TRIM(c.agencyDecember) <> '' ORDER BY c.agencyDecember")
    List<String> findDistinctAgencies();

    @Query("SELECT DISTINCT c.bank FROM Customer c WHERE c.bank IS NOT NULL AND TRIM(c.bank) <> '' ORDER BY c.bank")
    List<String> findDistinctBanks();

    @Query("SELECT c FROM Customer c WHERE UPPER(c.cdBucket1) IN :buckets")
    List<Customer> findByBuckets(@Param("buckets") List<String> buckets);

    @Query("SELECT DISTINCT LOWER(TRIM(c.customerId)) FROM Customer c WHERE c.customerId IS NOT NULL AND TRIM(c.customerId) <> ''")
    List<String> findAllLowerCustomerIds();

    @Query("SELECT DISTINCT LOWER(TRIM(c.realid)) FROM Customer c WHERE c.realid IS NOT NULL AND TRIM(c.realid) <> ''")
    List<String> findAllLowerRealIds();
}
