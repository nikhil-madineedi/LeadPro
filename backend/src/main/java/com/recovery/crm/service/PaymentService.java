package com.recovery.crm.service;

import com.recovery.crm.dto.PaymentRecordDto;
import com.recovery.crm.entity.PaymentRecord;
import com.recovery.crm.repository.PaymentRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {

    private final PaymentRecordRepository paymentRecordRepository;
    private final CustomerMapper customerMapper;

    public PaymentService(PaymentRecordRepository paymentRecordRepository, CustomerMapper customerMapper) {
        this.paymentRecordRepository = paymentRecordRepository;
        this.customerMapper = customerMapper;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPayments(
            LocalDate fromDate,
            LocalDate toDate,
            LocalDate asOfDate,
            Long regionId,
            String callerName,
            String cdBucket,
            String paymentType
    ) {
        List<PaymentRecord> filtered = paymentRecordRepository.findAllWithCustomerOrderByDateDesc().stream()
                .filter(p -> {
                    LocalDate pDate = p.getPaymentDate();
                    if (fromDate != null && (pDate == null || pDate.isBefore(fromDate))) return false;
                    if (toDate != null && (pDate == null || pDate.isAfter(toDate))) return false;
                    if (asOfDate != null && (pDate == null || pDate.isAfter(asOfDate))) return false;
                    Long regId = p.getRegion() != null ? p.getRegion().getId()
                            : (p.getCustomer().getRegion() != null ? p.getCustomer().getRegion().getId() : null);
                    if (regionId != null && !regionId.equals(regId)) return false;
                    if (StringUtils.hasText(callerName)) {
                        String effectiveCaller = p.getCallerName() != null ? p.getCallerName() : p.getVerifiedByName();
                        if (effectiveCaller == null || !effectiveCaller.trim().equalsIgnoreCase(callerName.trim())) return false;
                    }
                    if (StringUtils.hasText(cdBucket)) {
                        String bucket = p.getCustomer().getCdBucket1();
                        if (bucket == null || !bucket.trim().equalsIgnoreCase(cdBucket.trim())) return false;
                    }
                    if (StringUtils.hasText(paymentType)) {
                        String pType = p.getPaymentType() != null ? p.getPaymentType() : p.getPaymentMode();
                        if (pType == null || !pType.trim().equalsIgnoreCase(paymentType.trim())) return false;
                    }
                    return true;
                })
                .toList();

        List<PaymentRecordDto> items = filtered.stream().map(customerMapper::toPaymentDto).toList();
        BigDecimal totalAmount = filtered.stream()
                .map(p -> p.getAmountPaid() != null ? p.getAmountPaid() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate today = asOfDate != null ? asOfDate : LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        BigDecimal todayAmount = filtered.stream()
                .filter(p -> today.equals(p.getPaymentDate()))
                .map(p -> p.getAmountPaid() != null ? p.getAmountPaid() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal mtdAmount = filtered.stream()
                .filter(p -> p.getPaymentDate() != null && !p.getPaymentDate().isBefore(monthStart) && !p.getPaymentDate().isAfter(today))
                .map(p -> p.getAmountPaid() != null ? p.getAmountPaid() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("payments", items);
        out.put("totalCount", items.size());
        out.put("totalAmount", totalAmount);
        out.put("todayAmount", todayAmount);
        out.put("mtdAmount", mtdAmount);
        return out;
    }
}
