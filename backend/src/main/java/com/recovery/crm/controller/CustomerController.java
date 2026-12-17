package com.recovery.crm.controller;

import com.recovery.crm.dto.AssignCustomersRequestDto;
import com.recovery.crm.dto.CustomerDetailDto;
import com.recovery.crm.dto.CustomerPageResponse;
import com.recovery.crm.dto.FilterOptionsDto;
import com.recovery.crm.dto.PaymentRecordDto;
import com.recovery.crm.service.CustomerService;
import com.recovery.crm.service.EmployeeService;
import com.recovery.crm.service.ExcelService;
import com.recovery.crm.service.PtpService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final CustomerService customerService;
    private final ExcelService excelService;
    private final EmployeeService employeeService;
    private final PtpService ptpService;

    public CustomerController(CustomerService customerService,
                              ExcelService excelService,
                              EmployeeService employeeService,
                              PtpService ptpService) {
        this.customerService = customerService;
        this.excelService = excelService;
        this.employeeService = employeeService;
        this.ptpService = ptpService;
    }

    @GetMapping
    public ResponseEntity<CustomerPageResponse> getAllCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cdBucket,
            @RequestParam(required = false) String occupation,
            @RequestParam(required = false) String agency,
            @RequestParam(required = false) String bank,
            @RequestParam(required = false) Long importId,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String recoveryStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate followUpDate,
            @RequestParam(required = false) String assignmentFlag,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String callerName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(customerService.getCustomers(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                regionId, employeeId, recoveryStatus, followUpDate, assignmentFlag, paymentStatus, callerName,
                page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/filters")
    public ResponseEntity<FilterOptionsDto> getFilterOptions() {
        return ResponseEntity.ok(customerService.getFilterOptions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerDetailDto> getCustomerById(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getCustomerById(id));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<List<PaymentRecordDto>> getCustomerPayments(@PathVariable Long id) {
        return ResponseEntity.ok(ptpService.getPaymentsForCustomer(id));
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<Map<String, Object>>> getCustomerAssignments(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getAssignmentHistory(id));
    }

    @PostMapping("/assign")
    public ResponseEntity<Map<String, Object>> assignCustomers(@Valid @RequestBody AssignCustomersRequestDto request) {
        int assignedCount = employeeService.assignCustomersToEmployee(request);
        return ResponseEntity.ok(Map.of("assignedCount", assignedCount));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cdBucket,
            @RequestParam(required = false) String occupation,
            @RequestParam(required = false) String agency,
            @RequestParam(required = false) String bank,
            @RequestParam(required = false) Long importId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String recoveryStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate followUpDate,
            @RequestParam(required = false) List<Long> ids,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        byte[] xlsxBytes = excelService.exportCustomersToExcel(
                search, state, city, cdBucket, occupation, agency, bank, importId,
                employeeId, recoveryStatus, followUpDate, ids, sortBy, sortDir
        );
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "bank_customers_export_" + timestamp + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(XLSX_MEDIA_TYPE)
                .body(xlsxBytes);
    }
}
