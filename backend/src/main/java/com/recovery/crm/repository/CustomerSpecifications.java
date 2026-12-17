package com.recovery.crm.repository;

import com.recovery.crm.entity.Customer;
import com.recovery.crm.entity.CustomerRecoverySummary;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CustomerSpecifications {

    private CustomerSpecifications() {
    }

    public static Specification<Customer> withFiltersAndRegions(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long regionId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            List<Long> scopedEmployeeIds,
            List<Long> authorizedRegionIds,
            List<Long> ids
    ) {
        return withFiltersAndRegions(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                regionId, employeeId, recoveryStatus, followUpDate, scopedEmployeeIds,
                authorizedRegionIds, ids, null
        );
    }

    public static Specification<Customer> withFiltersAndRegions(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long regionId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            List<Long> scopedEmployeeIds,
            List<Long> authorizedRegionIds,
            List<Long> ids,
            String assignmentFlag
    ) {
        return withFiltersAndRegions(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                regionId, employeeId, recoveryStatus, followUpDate, scopedEmployeeIds,
                authorizedRegionIds, ids, assignmentFlag, null, null
        );
    }

    public static Specification<Customer> withFiltersAndRegions(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long regionId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            List<Long> scopedEmployeeIds,
            List<Long> authorizedRegionIds,
            List<Long> ids,
            String assignmentFlag,
            String paymentStatus,
            String callerName
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Active working list only includes N1, N2, N3 from the first cd_bucket column
            predicates.add(cb.upper(cb.coalesce(root.get("cdBucket1"), "")).in("N1", "N2", "N3"));

            if (ids != null && !ids.isEmpty()) {
                predicates.add(root.get("id").in(ids));
            }

            if (importId != null) {
                predicates.add(cb.equal(root.get("importId"), importId));
            }

            if (regionId != null) {
                predicates.add(cb.equal(root.get("region").get("id"), regionId));
            }

            if (authorizedRegionIds != null) {
                if (authorizedRegionIds.isEmpty()) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(root.get("region").get("id").in(authorizedRegionIds));
                }
            } else if (scopedEmployeeIds != null) {
                if (scopedEmployeeIds.isEmpty()) {
                    predicates.add(cb.disjunction());
                } else {
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                    sub.select(crs.get("customerId"))
                            .where(
                                    cb.equal(crs.get("customerId"), root.get("id")),
                                    crs.get("assignedEmployee").get("id").in(scopedEmployeeIds)
                            );
                    predicates.add(cb.exists(sub));
                }
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Expression<String> fullName = cb.lower(
                        cb.concat(
                                cb.concat(cb.coalesce(root.get("firstName"), ""), " "),
                                cb.coalesce(root.get("lastName"), "")
                        )
                );
                Predicate byCustomerId = cb.like(cb.lower(cb.coalesce(root.get("customerId"), "")), pattern);
                Predicate byRealId = cb.like(cb.lower(cb.coalesce(root.get("realid"), "")), pattern);
                Predicate byFirstName = cb.like(cb.lower(cb.coalesce(root.get("firstName"), "")), pattern);
                Predicate byLastName = cb.like(cb.lower(cb.coalesce(root.get("lastName"), "")), pattern);
                Predicate byFullName = cb.like(fullName, pattern);
                Predicate byPhone = cb.like(cb.lower(cb.coalesce(root.get("primaryPhoneNo"), "")), pattern);

                predicates.add(cb.or(byCustomerId, byRealId, byFirstName, byLastName, byFullName, byPhone));
            }

            if (StringUtils.hasText(state)) {
                predicates.add(cb.equal(cb.lower(root.get("state")), state.trim().toLowerCase()));
            }

            if (StringUtils.hasText(city)) {
                predicates.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase()));
            }

            if (StringUtils.hasText(cdBucket)) {
                // Filter strictly by the FIRST cd_bucket column (N1 / N2 / N3)
                predicates.add(cb.equal(cb.upper(cb.coalesce(root.get("cdBucket1"), "")), cdBucket.trim().toUpperCase()));
            }

            if (StringUtils.hasText(occupation)) {
                predicates.add(cb.equal(cb.lower(root.get("occupation")), occupation.trim().toLowerCase()));
            }

            if (StringUtils.hasText(agency)) {
                predicates.add(cb.equal(cb.lower(root.get("agencyDecember")), agency.trim().toLowerCase()));
            }

            if (StringUtils.hasText(bank)) {
                predicates.add(cb.equal(cb.lower(root.get("bank")), bank.trim().toLowerCase()));
            }

            if (employeeId != null) {
                if (employeeId == -1L) {
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                    sub.select(crs.get("customerId"))
                            .where(
                                    cb.equal(crs.get("customerId"), root.get("id")),
                                    cb.or(
                                            cb.isNotNull(crs.get("assignedRegionalHead")),
                                            cb.isNotNull(crs.get("assignedEmployee"))
                                    )
                            );
                    predicates.add(cb.not(cb.exists(sub)));
                } else {
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                    sub.select(crs.get("customerId"))
                            .where(
                                    cb.equal(crs.get("customerId"), root.get("id")),
                                    cb.or(
                                            cb.equal(crs.get("assignedRegionalHead").get("id"), employeeId),
                                            cb.equal(crs.get("assignedEmployee").get("id"), employeeId)
                                    )
                            );
                    predicates.add(cb.exists(sub));
                }
            }

            if (StringUtils.hasText(recoveryStatus)) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                sub.select(crs.get("customerId"))
                        .where(
                                cb.equal(crs.get("customerId"), root.get("id")),
                                cb.equal(cb.lower(crs.get("latestRecoveryStatus")), recoveryStatus.trim().toLowerCase())
                        );
                predicates.add(cb.exists(sub));
            }

            if (followUpDate != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                sub.select(crs.get("customerId"))
                        .where(
                                cb.equal(crs.get("customerId"), root.get("id")),
                                cb.equal(crs.get("nextFollowUpDate"), followUpDate)
                        );
                predicates.add(cb.exists(sub));
            }

            if (StringUtils.hasText(assignmentFlag)) {
                String normFlag = assignmentFlag.trim().toLowerCase();
                Subquery<Long> sub = query.subquery(Long.class);
                Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                Predicate flagPredicate = switch (normFlag) {
                    case "flagged" -> cb.like(cb.lower(cb.coalesce(crs.get("assignmentFlag"), "")), "flagged%");
                    case "unassigned" -> cb.and(
                            cb.isNull(crs.get("assignedRegionalHead")),
                            cb.isNull(crs.get("assignedEmployee"))
                    );
                    default -> cb.equal(cb.lower(cb.coalesce(crs.get("assignmentFlag"), "")), normFlag);
                };
                sub.select(crs.get("customerId"))
                        .where(cb.equal(crs.get("customerId"), root.get("id")), flagPredicate);
                predicates.add(cb.exists(sub));
            }

            if (StringUtils.hasText(paymentStatus)) {
                String normPay = paymentStatus.trim().toLowerCase();
                Subquery<Long> sub = query.subquery(Long.class);
                Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                if ("paid".equals(normPay)) {
                    sub.select(crs.get("customerId"))
                            .where(
                                    cb.equal(crs.get("customerId"), root.get("id")),
                                    cb.or(
                                            cb.equal(cb.lower(cb.coalesce(crs.get("paymentStatus"), "")), "paid"),
                                            cb.greaterThan(cb.coalesce(crs.get("latestCollectionAmount"), BigDecimal.ZERO), BigDecimal.ZERO)
                                    )
                            );
                    predicates.add(cb.exists(sub));
                } else if ("unpaid".equals(normPay)) {
                    sub.select(crs.get("customerId"))
                            .where(
                                    cb.equal(crs.get("customerId"), root.get("id")),
                                    cb.or(
                                            cb.equal(cb.lower(cb.coalesce(crs.get("paymentStatus"), "")), "paid"),
                                            cb.greaterThan(cb.coalesce(crs.get("latestCollectionAmount"), BigDecimal.ZERO), BigDecimal.ZERO)
                                    )
                            );
                    predicates.add(cb.not(cb.exists(sub)));
                }
            }

            if (StringUtils.hasText(callerName)) {
                String cPat = "%" + callerName.trim().toLowerCase() + "%";
                Subquery<Long> sub = query.subquery(Long.class);
                Root<CustomerRecoverySummary> crs = sub.from(CustomerRecoverySummary.class);
                sub.select(crs.get("customerId"))
                        .where(
                                cb.equal(crs.get("customerId"), root.get("id")),
                                cb.like(cb.lower(cb.coalesce(crs.get("lastCallerName"), "")), cPat)
                        );
                predicates.add(cb.or(
                        cb.exists(sub),
                        cb.like(cb.lower(cb.coalesce(root.get("tcName"), "")), cPat)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Customer> withFilters(
            String search,
            String state,
            String city,
            String cdBucket,
            String occupation,
            String agency,
            String bank,
            Long importId,
            Long employeeId,
            String recoveryStatus,
            LocalDate followUpDate,
            List<Long> scopedEmployeeIds,
            List<Long> ids
    ) {
        return withFiltersAndRegions(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                null, employeeId, recoveryStatus, followUpDate, scopedEmployeeIds, null, ids
        );
    }
}
