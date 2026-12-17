package com.recovery.crm;

import com.recovery.crm.repository.BptpRecordRepository;
import com.recovery.crm.repository.CustomerAssignmentRepository;
import com.recovery.crm.repository.CustomerRecoverySummaryRepository;
import com.recovery.crm.repository.CustomerRepository;
import com.recovery.crm.repository.CustomerSourceDataRepository;
import com.recovery.crm.repository.DailyActivityLogRepository;
import com.recovery.crm.repository.DailyCollectionTrackerRepository;
import com.recovery.crm.repository.DailyExcelBatchRepository;
import com.recovery.crm.repository.EmailAttachmentLogRepository;
import com.recovery.crm.repository.ImportHistoryRepository;
import com.recovery.crm.repository.OcbcPerformanceReportRepository;
import com.recovery.crm.repository.PaymentRecordRepository;
import com.recovery.crm.repository.PtpRecordRepository;
import com.recovery.crm.repository.RegionTelecallerMappingRepository;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.jupiter.api.Assumptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class BankCustomerManagementApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private BptpRecordRepository bptpRepository;
    @Autowired private PaymentRecordRepository paymentRepository;
    @Autowired private PtpRecordRepository ptpRepository;
    @Autowired private DailyActivityLogRepository activityRepository;
    @Autowired private CustomerAssignmentRepository assignmentRepository;
    @Autowired private CustomerSourceDataRepository sourceDataRepository;
    @Autowired private CustomerRecoverySummaryRepository summaryRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private ImportHistoryRepository importHistoryRepository;
    @Autowired private EmailAttachmentLogRepository emailAttachmentLogRepository;
    @Autowired private RegionTelecallerMappingRepository tcMappingRepository;
    @Autowired private DailyExcelBatchRepository dailyExcelBatchRepository;
    @Autowired private DailyCollectionTrackerRepository dailyTrackerRepository;
    @Autowired private OcbcPerformanceReportRepository ocbcReportRepository;

    private static final List<String> ALL_54_HEADERS = List.of(
            "realid", "bank", "state", "city", "reporting_month", "pincode", "customer_id",
            "month_tad", "month_start_enr", "month_mad", "cd_bucket", "dpd_monthend",
            "block_code_man", "block_code_sys", "block_code_card", "current_bill_date",
            "last_payment_date", "credt_limit", "os_principal_monthend", "current_emi_lien_bal",
            "last_paid_amt", "bill_date", "reacteligible", "reactkey", "emieligible", "emibasis",
            "emiofferexpirydate", "reactexpirydate", "occupation", "final_stab_amt",
            "final_rb1_amt", "final_rb2_amt", "final_rb3_amt", "final_rb4_amt", "final_rb5_amt",
            "app_latest_city", "app_login_latest", "first_name", "last_name", "primary_phone_no",
            "email", "alternate_phone_no_1", "alternate_phone_no_2", "alternate_phone_no_3",
            "alternate_phone_no_4", "alternate_phone_no_5", "blue_dart_address", "address",
            "Agency December", "cd_bucket", "Retain", "Last Month Allocation",
            "Last Month Caller Name", "This Month"
    );

    @BeforeEach
    void cleanDb() {
        bptpRepository.deleteAll();
        paymentRepository.deleteAll();
        ptpRepository.deleteAll();
        activityRepository.deleteAll();
        assignmentRepository.deleteAll();
        sourceDataRepository.deleteAll();
        summaryRepository.deleteAll();
        tcMappingRepository.deleteAll();
        dailyTrackerRepository.deleteAll();
        dailyExcelBatchRepository.deleteAll();
        ocbcReportRepository.deleteAll();
        customerRepository.deleteAll();
        importHistoryRepository.deleteAll();
        emailAttachmentLogRepository.deleteAll();
    }

    @Test
    void shouldExposeRenderActuatorHealthWithoutSensitiveDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldImportAllN1N2N3CustomersAndPreserveSourceDataAndDualCdBuckets() throws Exception {
        byte[] xlsxBytes = buildSampleWorkbookWithMultipleN1N2N3AndExcluded();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample_npa.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes
        );

        mockMvc.perform(multipart("/api/excel/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(7))
                .andExpect(jsonPath("$.n1Count").value(2))
                .andExpect(jsonPath("$.n2Count").value(2))
                .andExpect(jsonPath("$.n3Count").value(1))
                .andExpect(jsonPath("$.successfulRecords").value(5))
                .andExpect(jsonPath("$.excludedRecords").value(2))
                .andExpect(jsonPath("$.failedRecords").value(0))
                .andExpect(jsonPath("$.totalColumns").value(55))
                .andExpect(jsonPath("$.importStatus").value("COMPLETED"));

        // Verify ALL 5 N1/N2/N3 rows are saved in both customers & customer_source_data
        assertThat(customerRepository.count()).isEqualTo(5);
        assertThat(sourceDataRepository.count()).isEqualTo(5);

        // Verify dashboard stats reflect all 5 imported N1/N2/N3 customers
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCustomers").value(5))
                .andExpect(jsonPath("$.n1Customers").value(2))
                .andExpect(jsonPath("$.n2Customers").value(2))
                .andExpect(jsonPath("$.n3Customers").value(1));

        // Verify customer search and pagination
        mockMvc.perform(get("/api/customers")
                        .param("search", "0987654321")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].primaryPhoneNo").value("0987654321"))
                .andExpect(jsonPath("$.content[0].pincode").value("011001"))
                .andExpect(jsonPath("$.content[0].cdBucket1").value("N1"))
                .andExpect(jsonPath("$.content[0].cdBucket2").value("NPA"));

        // Verify Excel export preserves both cd_bucket columns in exact NPA.xlsx positions (10 and 49)
        MvcResult exportResult = mockMvc.perform(get("/api/customers/export"))
                .andExpect(status().isOk())
                .andReturn();

        byte[] exportedBytes = exportResult.getResponse().getContentAsByteArray();
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(exportedBytes))) {
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);
            assertThat(header.getLastCellNum()).isEqualTo((short) 55);
            assertThat(header.getCell(10).getStringCellValue()).isEqualTo("cd_bucket");
            assertThat(header.getCell(49).getStringCellValue()).isEqualTo("cd_bucket");
        }
    }

    @Test
    void shouldRequireManualApprovalInEmailAutomationBeforeImporting() throws Exception {
        String csv = "customer_id,first_name,last_name,state,primary_phone_no,os_principal_monthend,cd_bucket,cd_bucket\n"
                + "CUST901,Ravi,Kumar,Telangana,9876543210,45000.00,N1,NPA\n"
                + "CUST902,Sita,Devi,Karnataka,9876500000,52000.00,N2,NPA\n"
                + "CUST903,Kiran,Rao,Telangana,9876500001,10000.00,B1,B1\n";

        MockMultipartFile csvFile = new MockMultipartFile("file", "email_batch.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MvcResult stagedRes = mockMvc.perform(multipart("/api/email-automation/stage")
                        .file(csvFile)
                        .param("senderEmail", "bank@partner.test")
                        .param("subject", "Daily N1-N3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.validationSummary.selected").value(2))
                .andExpect(jsonPath("$.validationSummary.excluded").value(1))
                .andReturn();

        // Not imported into customers until manually approved
        assertThat(customerRepository.count()).isEqualTo(0);

        String body = stagedRes.getResponse().getContentAsString();
        Long stagedId = com.jayway.jsonpath.JsonPath.parse(body).read("$.id", Long.class);

        mockMvc.perform(post("/api/email-automation/" + stagedId + "/approve")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachment.status").value("APPROVED"))
                .andExpect(jsonPath("$.importResult.successfulRecords").value(2));

        assertThat(customerRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldExposeRegionsAndRegionalHeadsWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/regions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[?(@.name=='Andhra Pradesh')].regionalHeadName").value(org.hamcrest.Matchers.hasItem("Meghana")))
                .andExpect(jsonPath("$[?(@.name=='Karnataka')].regionalHeadName").value(org.hamcrest.Matchers.hasItem("Ranjitha")))
                .andExpect(jsonPath("$[?(@.name=='Kerala')].regionalHeadName").value(org.hamcrest.Matchers.hasItem("Priya")))
                .andExpect(jsonPath("$[?(@.name=='Tamil Nadu')].regionalHeadName").value(org.hamcrest.Matchers.hasItem("Priya")))
                .andExpect(jsonPath("$[?(@.name=='Telangana')].regionalHeadName").value(org.hamcrest.Matchers.hasItem("Devi")));

        mockMvc.perform(get("/api/regional-heads"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$[*].fullName").value(org.hamcrest.Matchers.hasItems("Meghana", "Ranjitha", "Priya", "Devi")));
    }

    @Test
    void shouldImportAll949N1N2N3CustomersFromActualNpaWorkbook() throws Exception {
        Path npaPath = Paths.get("..", "..", "NPA.xlsx").normalize();
        Assumptions.assumeTrue(Files.exists(npaPath), "NPA.xlsx not present in workspace parent");

        byte[] bytes = Files.readAllBytes(npaPath);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "NPA.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                bytes
        );

        mockMvc.perform(multipart("/api/excel/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(7449))
                .andExpect(jsonPath("$.n1Count").value(376))
                .andExpect(jsonPath("$.n2Count").value(198))
                .andExpect(jsonPath("$.n3Count").value(375))
                .andExpect(jsonPath("$.successfulRecords").value(949))
                .andExpect(jsonPath("$.excludedRecords").value(6500))
                .andExpect(jsonPath("$.failedRecords").value(0));

        assertThat(customerRepository.count()).isEqualTo(949);
        assertThat(sourceDataRepository.count()).isEqualTo(949);
    }

    @Test
    void shouldExecuteFullRecoveryWorkflowAssignmentLogsPtpBptpFollowUpsAndReports() throws Exception {
        byte[] xlsxBytes = buildSampleWorkbookWithMultipleN1N2N3AndExcluded();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "workflow_npa.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes
        );
        mockMvc.perform(multipart("/api/excel/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successfulRecords").value(5));

        Long custId = customerRepository.findAll().get(0).getId();

        // Reassign customer to Regional Head #2 (Priya Nair)
        mockMvc.perform(post("/api/customers/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerIds\":[" + custId + "],\"employeeId\":2,\"remarks\":\"Test RH assign\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedCount").value(1));

        // Add daily activity log (Single Head console)
        String tomorrow = java.time.LocalDate.now().plusDays(1).toString();
        mockMvc.perform(post("/api/customers/" + custId + "/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contactMethod\":\"Phone Call\",\"contactOutcome\":\"Contacted\",\"recoveryStatus\":\"Payment Committed\",\"remarks\":\"Promised 5000\",\"customerNotes\":\"Salaried\",\"nextFollowUpDate\":\"" + tomorrow + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recoveryStatus").value("Payment Committed"));

        // Create PTP and verify BPTP, Follow-ups & Reports
        String ptpResp = mockMvc.perform(post("/api/ptp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerDbId\":" + custId + ",\"promisedAmount\":5000,\"promiseDate\":\"" + tomorrow + "\",\"promiseRemarks\":\"UPI\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        Long ptpId = com.jayway.jsonpath.JsonPath.parse(ptpResp).read("$.id", Long.class);

        mockMvc.perform(post("/api/bptp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ptpId\":" + ptpId + ",\"reason\":\"No credit received\",\"remarks\":\"Checked MIS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ptpId").value(ptpId));

        mockMvc.perform(get("/api/followups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tomorrow.length()").value(1));

        mockMvc.perform(get("/api/reports/preview").param("type", "N1_CUSTOMERS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows.length()").value(2));

        mockMvc.perform(get("/api/reports/export").param("type", "BPTP_ALL"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAutoAssignToRegionalHeadByRegionFlagUnmappedPreventDuplicatesAndKeepHistory() throws Exception {
        // Initial seeded mappings: AP -> Meghana, KA -> Ranjitha, KL -> Priya, TN -> Priya, TG -> Devi
        // Missing region (RH106) -> flagged (1), plus unmapped Goa (RH109) -> flagged (2); TN/KL/KA/TG -> autoAssigned (4)
        String csv1 = "realid,customer_id,first_name,last_name,state,Region,primary_phone_no,os_principal_monthend,cd_bucket,cd_bucket,TC Name\n"
                + "REAL_RH101,RH101,Asha,Rao,Telangana,Telangana,9000000101,45000,N1,NPA,Ramakrishna\n"
                + "REAL_RH102,RH102,Bala,Nair,Karnataka,Karnataka,9000000102,55000,N2,NPA,Priya\n"
                + "REAL_RH103,RH103,Charan,Reddy,Telangana,Telangana,9000000103,65000,N3,NPA,Ramakrishna\n"
                + "REAL_RH104,RH104,Divya,Menon,Tamil Nadu,Tamil Nadu,9000000104,75000,N1,NPA,Ranjitha\n"
                + "REAL_RH105,RH105,Eshan,Das,Kerala,Kerala,9000000105,85000,N2,NPA,Meghana\n"
                + "REAL_RH106,RH106,Farah,Khan,,,9000000106,95000,N1,NPA,Meghana\n"
                + "REAL_RH107,RH107,Gopal,Verma,Telangana,Telangana,9000000107,15000,B1,NPA,Ramakrishna\n";

        MockMultipartFile file1 = new MockMultipartFile("file", "rh_assign_1.csv", "text/csv", csv1.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/excel/upload").file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(7))
                .andExpect(jsonPath("$.successfulRecords").value(6))
                .andExpect(jsonPath("$.excludedRecords").value(1))
                .andExpect(jsonPath("$.autoAssignedCount").value(5))
                .andExpect(jsonPath("$.flaggedCount").value(1))
                .andExpect(jsonPath("$.duplicateSkippedCount").value(0));

        // Verify flagged row appears under FLAGGED filter and stays unassigned
        mockMvc.perform(get("/api/customers").param("assignmentFlag", "FLAGGED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Verify RH101 has both Customer ID & Real ID, and is auto-assigned to Devi while preserving caller TC Name "Ramakrishna"
        String rh101Json = mockMvc.perform(get("/api/customers").param("search", "RH101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].customerId").value("RH101"))
                .andExpect(jsonPath("$.content[0].realid").value("REAL_RH101"))
                .andExpect(jsonPath("$.content[0].tcName").value("Ramakrishna"))
                .andExpect(jsonPath("$.content[0].assignedRegionalHeadName").value("Devi"))
                .andExpect(jsonPath("$.content[0].assignmentFlag").value("AUTO_ASSIGNED_RH"))
                .andReturn().getResponse().getContentAsString();
        Long rh101DbId = com.jayway.jsonpath.JsonPath.parse(rh101Json).read("$.content[0].id", Long.class);

        // Verify Tamil Nadu -> Priya
        mockMvc.perform(get("/api/customers").param("search", "RH104"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].assignedRegionalHeadName").value("Priya"));

        // Reassign RH101 to Ranjitha (id=3) and verify assignment history retains both rows
        mockMvc.perform(post("/api/customers/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerIds\":[" + rh101DbId + "],\"employeeId\":3,\"remarks\":\"Reassign to Ranjitha\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedCount").value(1));

        mockMvc.perform(get("/api/customers/" + rh101DbId + "/assignments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/customers/" + rh101DbId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("RH101"))
                .andExpect(jsonPath("$.realid").value("REAL_RH101"))
                .andExpect(jsonPath("$.tcName").value("Ramakrishna"))
                .andExpect(jsonPath("$.assignedRegionalHeadName").value("Ranjitha"))
                .andExpect(jsonPath("$.assignmentFlag").value("MANUAL_ASSIGNED_RH"));

        // Re-uploading overlapping customer_id prevents duplicates without touching assignment history
        String csv2 = "realid,customer_id,first_name,last_name,state,Region,primary_phone_no,os_principal_monthend,cd_bucket,cd_bucket,TC Name\n"
                + "REAL_RH101,RH101,Asha,Rao,Telangana,Telangana,9000000101,45000,N1,NPA,Ramakrishna\n"
                + "REAL_RH108,RH108,Hari,Krish,Telangana,Telangana,9000000108,48000,N1,NPA,Ramakrishna\n";
        MockMultipartFile file2 = new MockMultipartFile("file", "rh_assign_2.csv", "text/csv", csv2.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/excel/upload").file(file2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successfulRecords").value(1))
                .andExpect(jsonPath("$.duplicateSkippedCount").value(1))
                .andExpect(jsonPath("$.autoAssignedCount").value(1));

        assertThat(customerRepository.count()).isEqualTo(7);

        // Verify Head can create a new Region with Regional Head Name and duplicate region is blocked
        String regCreated = mockMvc.perform(post("/api/regions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Maharashtra Test\",\"regionalHeadName\":\"Vikram\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maharashtra Test"))
                .andExpect(jsonPath("$.regionalHeadName").value("Vikram"))
                .andReturn().getResponse().getContentAsString();
        Long newRegId = com.jayway.jsonpath.JsonPath.parse(regCreated).read("$.id", Long.class);

        mockMvc.perform(post("/api/regions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Maharashtra Test\",\"regionalHeadName\":\"Devi\"}"))
                .andExpect(status().isBadRequest());

        // Verify deactivating / updating region does not crash and preserves status
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/regions/" + newRegId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Maharashtra Updated\",\"status\":\"INACTIVE\",\"regionalHeadName\":\"Devi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maharashtra Updated"))
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.regionalHeadName").value("Devi"));
    }

    @Test
    void shouldStageReviewAndApproveDailyRecoveryExcelWithoutOverwritingHistory() throws Exception {
        // Seed 2 customers
        String masterCsv = "customer_id,first_name,last_name,state,Region,primary_phone_no,os_principal_monthend,cd_bucket,cd_bucket\n"
                + "D201,Lakshmi,Devi,Telangana,Telangana,9100000201,50000,N1,NPA\n"
                + "D202,Mohan,Rao,Karnataka,Karnataka,9100000202,60000,N2,NPA\n";
        mockMvc.perform(multipart("/api/excel/upload")
                        .file(new MockMultipartFile("file", "daily_master.csv", "text/csv", masterCsv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());

        String todayStr = java.time.LocalDate.now().toString();
        String ptpDateStr = java.time.LocalDate.now().plusDays(2).toString();
        String dailyCsv = "customer_id,caller_name,contact_date,contact_outcome,recovery_status,remarks,next_follow_up_date,paid_amount,payment_date,payment_mode,ptp_amount,ptp_date,bptp_flag\n"
                + "D201,Ramakrishna," + todayStr + ",Contacted,Payment Made,Collected partial," + ptpDateStr + ",12000," + todayStr + ",UPI,25000," + ptpDateStr + ",\n"
                + "D202,Priya," + todayStr + ",Contacted,Follow-up Required,Attempted BPTP without PTP,,,,,,,true\n"
                + "UNKNOWN99,Ranjitha," + todayStr + ",No Response,Unable to Contact,Missing cust,,,,,,,,\n";

        String stagedResp = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "daily_report.csv", "text/csv", dailyCsv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.totalRowsProcessed").value(3))
                .andExpect(jsonPath("$.updatedCustomersCount").value(1))
                .andExpect(jsonPath("$.paymentUpdatesCount").value(1))
                .andExpect(jsonPath("$.newPtpsCount").value(1))
                .andExpect(jsonPath("$.newActivitiesCount").value(1))
                .andExpect(jsonPath("$.unmatchedCustomersCount").value(1))
                .andExpect(jsonPath("$.manualReviewCount").value(2))
                .andReturn().getResponse().getContentAsString();

        // No database records written until approved
        assertThat(paymentRepository.count()).isEqualTo(0);
        assertThat(ptpRepository.count()).isEqualTo(0);
        assertThat(activityRepository.count()).isEqualTo(0);

        Long batchId = com.jayway.jsonpath.JsonPath.parse(stagedResp).read("$.id", Long.class);
        mockMvc.perform(post("/api/daily-excel/" + batchId + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(ptpRepository.count()).isEqualTo(1);
        assertThat(activityRepository.count()).isEqualTo(1);

        // Re-staging identical D201 update skips duplicate
        String dupCsv = "customer_id,caller_name,contact_date,contact_outcome,recovery_status,remarks,next_follow_up_date,paid_amount,payment_date,ptp_amount,ptp_date\n"
                + "D201,Ramakrishna," + todayStr + ",Contacted,Payment Made,Collected partial," + ptpDateStr + ",12000," + todayStr + ",25000," + ptpDateStr + "\n";
        mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "daily_dup.csv", "text/csv", dupCsv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateRecordsSkippedCount").value(1))
                .andExpect(jsonPath("$.paymentUpdatesCount").value(0));

        // Verify Head Dashboard KPIs reflect payments, PTP stock, and fresh PTPs
        mockMvc.perform(get("/api/dashboard/stats").param("date", todayStr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCustomers").value(2))
                .andExpect(jsonPath("$.totalCollections").value(12000))
                .andExpect(jsonPath("$.todayCollections").value(12000))
                .andExpect(jsonPath("$.mtdCollections").value(12000))
                .andExpect(jsonPath("$.freshPtpsToday").value(1))
                .andExpect(jsonPath("$.ptpStockCount").value(1));
    }

    @Test
    void shouldUploadMultiLevelOcbcNpaReportPreserveExactTotalsAndCompareDates() throws Exception {
        byte[] day1 = buildOcbcWorkbook("2026-12-16", "Telangana", 100000, 25000, null);
        byte[] day2 = buildOcbcWorkbook("2026-12-17", "Telangana", 145000, 45000, 12.5);

        String res1 = mockMvc.perform(multipart("/api/ocbc-reports/upload")
                        .file(new MockMultipartFile("file", "ocbc_dec16.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", day1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bankReportName").value("OCBC NPA"))
                .andExpect(jsonPath("$.reportDate").value("2026-12-16"))
                .andExpect(jsonPath("$.state").value("Telangana"))
                .andExpect(jsonPath("$.rows.length()").value(5))
                .andExpect(jsonPath("$.rows[4].rowType").value("TOTAL"))
                .andExpect(jsonPath("$.rows[4].mtdCollectionValue").value(100000))
                .andReturn().getResponse().getContentAsString();
        Long rep1Id = com.jayway.jsonpath.JsonPath.parse(res1).read("$.id", Long.class);

        mockMvc.perform(multipart("/api/ocbc-reports/upload")
                        .file(new MockMultipartFile("file", "ocbc_dec17.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", day2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportDate").value("2026-12-17"))
                .andExpect(jsonPath("$.rows[4].mtdCollectionValue").value(145000));

        // Compare Dec 16 vs Dec 17
        mockMvc.perform(get("/api/ocbc-reports/compare")
                        .param("dateFrom", "2026-12-16")
                        .param("dateTo", "2026-12-17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows.length()").value(5))
                .andExpect(jsonPath("$.rows[4].mtdValueDelta").value(45000));

        // Export Excel
        mockMvc.perform(get("/api/ocbc-reports/" + rep1Id + "/export"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldProcess7SheetDailyWorkbookAutoGenerateOcbcReportsAndExportAll13Types() throws Exception {
        byte[] dailyWorkbook = build7SheetDailyWorkbookFixture();

        // 1. Stage 7-sheet Daily Regional Workbook
        MvcResult stageRes = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "ocbc_daily_dec16.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", dailyWorkbook))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.reportingDate").value("2026-12-16"))
                .andExpect(jsonPath("$.paymentUpdatesCount").value(2))
                .andExpect(jsonPath("$.newPtpsCount").value(1))
                .andExpect(jsonPath("$.newBptpsCount").value(1))
                .andExpect(jsonPath("$.unmatchedCustomersCount").value(1))
                .andReturn();

        Long batchId = com.jayway.jsonpath.JsonPath.parse(stageRes.getResponse().getContentAsString()).read("$.id", Long.class);

        // 2. Approve staged batch -> updates DB + auto-generates Report A & Report B
        mockMvc.perform(post("/api/daily-excel/" + batchId + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Verify Dashboard reflects APPROVED batch before staging duplicate batch
        mockMvc.perform(get("/api/dashboard/stats").param("date", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestImportStatus.hasDailyImport").value(true))
                .andExpect(jsonPath("$.latestImportStatus.dailyStatus").value("APPROVED"));

        // 3. Re-staging exact same transactions detects duplicates cleanly
        mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "ocbc_daily_dec16_dup.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", dailyWorkbook))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateRecordsSkippedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));

        // 4. Verify Payments API + filter by caller
        mockMvc.perform(get("/api/payments").param("callerName", "Devi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.payments[0].paymentType").value("Full"))
                .andExpect(jsonPath("$.payments[0].callerName").value("Devi"));

        // 5. Verify Customers paymentStatus & callerName filters
        mockMvc.perform(get("/api/customers").param("paymentStatus", "PAID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // 6. Verify auto-generated Report A (OCBC NPA Daily Performance) & Report B (Daily Collection Tracker)
        mockMvc.perform(get("/api/ocbc-reports/summary").param("reportDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callerRows.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        mockMvc.perform(get("/api/ocbc-reports/daily-tracker").param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.callers.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        mockMvc.perform(get("/api/ocbc-reports/daily-tracker/export").param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk());

        // 7. Verify ALL 13 report types preview & export + historical asOfDate cutoff
        List<String> all13Types = List.of(
                "N1_CUSTOMERS", "N2_CUSTOMERS", "N3_CUSTOMERS", "ALL_CUSTOMERS",
                "PAID_UNPAID", "PAYMENT_HISTORY", "PTP_HISTORY", "BPTP_HISTORY",
                "DAILY_ACTIVITIES", "CALLER_PERFORMANCE", "REGION_PERFORMANCE",
                "OCBC_DAILY_PERFORMANCE", "DAILY_COLLECTION_TRACKER"
        );
        for (String rType : all13Types) {
            mockMvc.perform(get("/api/reports/preview").param("type", rType))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.columns").isArray());
            mockMvc.perform(get("/api/reports/export").param("type", rType))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/reports/preview")
                        .param("type", "PAID_UNPAID")
                        .param("asOfDate", "2026-12-01"))
                .andExpect(status().isOk());

        // 8. Verify Dashboard includes latestImportStatus (now referencing newest duplicate batch PENDING_APPROVAL)
        mockMvc.perform(get("/api/dashboard/stats").param("date", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestImportStatus.hasDailyImport").value(true))
                .andExpect(jsonPath("$.latestImportStatus.dailyStatus").value("PENDING_APPROVAL"));
    }

    @Test
    void shouldProcessActualOcbcMasterDec26SampleWorkbookEndToEnd() throws Exception {
        Path samplePath = Paths.get("C:\\Users\\nikhi\\Downloads\\OCBC NPA Master Dec'26 (1).xlsx");
        Assumptions.assumeTrue(Files.exists(samplePath), "Sample OCBC workbook must exist in Downloads");

        byte[] bytes = Files.readAllBytes(samplePath);
        MvcResult res = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "OCBC NPA Master Dec'26 (1).xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sheetsDetected.length()").value(7))
                .andExpect(jsonPath("$.paymentUpdatesCount").value(org.hamcrest.Matchers.greaterThan(50)))
                .andExpect(jsonPath("$.newPtpsCount").value(129))
                .andExpect(jsonPath("$.newBptpsCount").value(org.hamcrest.Matchers.greaterThan(10)))
                .andExpect(jsonPath("$.hasDiscrepancies").value(true))
                .andExpect(jsonPath("$.reconciliationDiscrepancies.length()").value(1))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].reportDate").value("2026-12-16"))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].sourceWorksheet").value("MIS"))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].callerName").value("Ranjitha"))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].metric").value("PTP Stock Value"))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].sourceValue").value(1252225.0))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].calculatedValue").value(532885.18))
                .andExpect(jsonPath("$.reconciliationDiscrepancies[0].includedRecordsCount").value(27))
                .andReturn();

        Long batchId = com.jayway.jsonpath.JsonPath.parse(res.getResponse().getContentAsString()).read("$.id", Long.class);
        mockMvc.perform(post("/api/daily-excel/" + batchId + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Verify Dec 16 summary (exact 4 callers MTD + PTP stock, Ranjitha rescued 27 rows = 532885.18) & Nov blocks have 0 fake discrepancies
        mockMvc.perform(get("/api/ocbc-reports/summary").param("reportDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callerRows.length()").value(4))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Devi')].calculatedMtdValue").value(org.hamcrest.Matchers.hasItem(220560.28)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Devi')].calculatedPtpStockValue").value(org.hamcrest.Matchers.hasItem(471350.0)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Priya')].calculatedMtdValue").value(org.hamcrest.Matchers.hasItem(573397.66)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Priya')].calculatedPtpStockValue").value(org.hamcrest.Matchers.hasItem(611740.0)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Ranjitha')].calculatedMtdValue").value(org.hamcrest.Matchers.hasItem(424261.78)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Ranjitha')].calculatedPtpStockCount").value(org.hamcrest.Matchers.hasItem(27)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Ranjitha')].calculatedPtpStockValue").value(org.hamcrest.Matchers.hasItem(532885.18)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Meghana')].calculatedMtdValue").value(org.hamcrest.Matchers.hasItem(576950.29)))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Meghana')].calculatedPtpStockValue").value(org.hamcrest.Matchers.hasItem(509000.0)))
                .andExpect(jsonPath("$.totalRows[0].mtdCollectionValue").value(1795170.01))
                .andExpect(jsonPath("$.dailyTables[0].hasDiscrepancies").value(false))
                .andExpect(jsonPath("$.dailyTables[1].hasDiscrepancies").value(false))
                .andExpect(jsonPath("$.dailyTables[2].hasDiscrepancies").value(true));

        // Re-uploading the exact unchanged workbook flags identicalFile and blocks duplicate records
        mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "OCBC NPA Master Dec'26 (1).xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identicalFile").value(true));

        mockMvc.perform(get("/api/ocbc-reports/daily-tracker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(org.hamcrest.Matchers.greaterThan(25)));
    }

    @Test
    void shouldDetectChangesSkipUnchangedPreserveReportVersionsAndRecalculateCumulatives() throws Exception {
        byte[] v1 = buildParameterized7SheetWorkbook(50000, 60000, "PTP", 15000);
        MvcResult s1 = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "dec_v1.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", v1))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identicalFile").value(false))
                .andReturn();
        Long batch1Id = com.jayway.jsonpath.JsonPath.parse(s1.getResponse().getContentAsString()).read("$.id", Long.class);

        mockMvc.perform(post("/api/daily-excel/" + batch1Id + "/approve"))
                .andExpect(status().isOk());

        // Re-uploading exact identical workbook flags identicalFile and blocks duplicate approval
        MvcResult sDup = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "dec_v1_reupload.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", v1))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identicalFile").value(true))
                .andReturn();
        Long dupBatchId = com.jayway.jsonpath.JsonPath.parse(sDup.getResponse().getContentAsString()).read("$.id", Long.class);

        mockMvc.perform(post("/api/daily-excel/" + dupBatchId + "/approve"))
                .andExpect(status().isBadRequest());

        // Upload modified workbook (correcting 2026-12-05 target 50000->80000, Feedback 16TH DISPO PTP->Paid, OCBC Devi MTD 15000->25000)
        byte[] v2 = buildParameterized7SheetWorkbook(80000, 60000, "Paid", 25000);
        MvcResult s2 = mockMvc.perform(multipart("/api/daily-excel/stage")
                        .file(new MockMultipartFile("file", "dec_v2_corrected.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", v2))
                        .param("reportingDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identicalFile").value(false))
                .andExpect(jsonPath("$.modifiedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.unchangedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.changeSummary.modifications.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
                .andReturn();
        Long batch2Id = com.jayway.jsonpath.JsonPath.parse(s2.getResponse().getContentAsString()).read("$.id", Long.class);

        mockMvc.perform(post("/api/daily-excel/" + batch2Id + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Verify Report A keeps version history (v2 current, v1 superseded) and reflects 25000
        mockMvc.perform(get("/api/ocbc-reports/versions").param("reportDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].versionNumber").value(2))
                .andExpect(jsonPath("$[0].isCurrent").value(true))
                .andExpect(jsonPath("$[1].versionNumber").value(1))
                .andExpect(jsonPath("$[1].isCurrent").value(false));

        MvcResult summaryRes = mockMvc.perform(get("/api/ocbc-reports/summary")
                        .param("reportDate", "2026-12-16")
                        .param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableMonths").value(org.hamcrest.Matchers.hasItem("2026-12")))
                .andExpect(jsonPath("$.dailyTables.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.dailyTables[0].versions.length()").value(2))
                .andExpect(jsonPath("$.callerRows[?(@.callerName=='Devi')].mtdCollectionValue").value(org.hamcrest.Matchers.hasItem(25000.0)))
                .andReturn();

        Number currentReportIdNum = com.jayway.jsonpath.JsonPath.parse(summaryRes.getResponse().getContentAsString())
                .read("$.dailyTables[0].id", Number.class);
        byte[] exportedDayBytes = mockMvc.perform(get("/api/ocbc-reports/" + currentReportIdNum.longValue() + "/export"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        try (Workbook exWb = WorkbookFactory.create(new ByteArrayInputStream(exportedDayBytes))) {
            Sheet exSheet = exWb.getSheet("OCBC NPA");
            org.junit.jupiter.api.Assertions.assertNotNull(exSheet);
            org.junit.jupiter.api.Assertions.assertEquals("OCBC NPA", exSheet.getRow(0).getCell(0).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Allocation", exSheet.getRow(2).getCell(2).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("MTD Collections", exSheet.getRow(2).getCell(5).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Today Collection", exSheet.getRow(2).getCell(7).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Tomorrow Plan", exSheet.getRow(2).getCell(9).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Validated PTP stock in hand", exSheet.getRow(2).getCell(11).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("ROR %", exSheet.getRow(2).getCell(13).getStringCellValue());
        }

        // Verify Report B recalculates monthly cumulatives accurately (80000 + 60000 = 140000) without duplicate date rows
        mockMvc.perform(get("/api/ocbc-reports/daily-tracker").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedMonth").value("2026-12"))
                .andExpect(jsonPath("$.entries.length()").value(3)) // 2026-12-05, 2026-12-06, TOTAL
                .andExpect(jsonPath("$.entries[0].trackerDate").value("2026-12-05"))
                .andExpect(jsonPath("$.entries[0].calculatedCumulativeTargetValue").value(80000.0))
                .andExpect(jsonPath("$.entries[1].trackerDate").value("2026-12-06"))
                .andExpect(jsonPath("$.entries[1].calculatedCumulativeTargetValue").value(140000.0))
                .andExpect(jsonPath("$.versionHistory.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    private byte[] build7SheetDailyWorkbookFixture() throws Exception {
        return buildParameterized7SheetWorkbook(50000, 60000, "PTP", 15000);
    }

    private byte[] buildParameterized7SheetWorkbook(double day5TargetVal, double day6TargetVal, String cust2Dispo16, double deviMtdVal) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // 1. Master sheet
            Sheet master = wb.createSheet("Master");
            Row mh = master.createRow(0);
            String[] mCols = {"realid", "cd_bucket", "state", "TC Name", "first_name", "last_name",
                    "primary_phone_no", "os_principal_monthend", "Status", "Dispo", "Remarks", "PTP Amount", "PTP Date", "customer_id"};
            for (int i = 0; i < mCols.length; i++) mh.createCell(i).setCellValue(mCols[i]);

            Row m1 = master.createRow(1);
            m1.createCell(0).setCellValue("REAL_1001");
            m1.createCell(1).setCellValue("N1");
            m1.createCell(2).setCellValue("Telangana");
            m1.createCell(3).setCellValue("Devi");
            m1.createCell(4).setCellValue("Ramesh");
            m1.createCell(5).setCellValue("Kumar");
            m1.createCell(6).setCellValue("9876500001");
            m1.createCell(7).setCellValue(85000);
            m1.createCell(8).setCellValue("paid");
            m1.createCell(9).setCellValue("Paid");
            m1.createCell(10).setCellValue("Cleared in Dec");
            m1.createCell(11).setCellValue("#N/A");
            m1.createCell(12).setCellValue("#N/A");
            m1.createCell(13).setCellValue("CUST1001");

            Row m2 = master.createRow(2);
            m2.createCell(0).setCellValue("REAL_1002");
            m2.createCell(1).setCellValue("N2");
            m2.createCell(2).setCellValue("Karnataka");
            m2.createCell(3).setCellValue("Priya");
            m2.createCell(4).setCellValue("Anita");
            m2.createCell(5).setCellValue("Rao");
            m2.createCell(6).setCellValue("9876500002");
            m2.createCell(7).setCellValue(110000);
            m2.createCell(8).setCellValue("Unpaid");
            m2.createCell(9).setCellValue("PTP");
            m2.createCell(10).setCellValue("Promised payment");
            m2.createCell(11).setCellValue(25000);
            m2.createCell(12).setCellValue("22/12/2026");
            m2.createCell(13).setCellValue("CUST1002");

            // 2. Payment sheet (2 valid + 1 unmatched realid)
            Sheet pay = wb.createSheet("Payment");
            Row ph = pay.createRow(0);
            String[] pCols = {"Real ID", "first_name", "mobile_no", "PAID DATE", "PAID AMOUNT ", "Payment Type", "TC NAME ", "ENR"};
            for (int i = 0; i < pCols.length; i++) ph.createCell(i).setCellValue(pCols[i]);
            Row p1 = pay.createRow(1);
            p1.createCell(0).setCellValue("REAL_1001");
            p1.createCell(1).setCellValue("Ramesh");
            p1.createCell(2).setCellValue("9876500001");
            p1.createCell(3).setCellValue("2026-12-05");
            p1.createCell(4).setCellValue(15000);
            p1.createCell(5).setCellValue("Full");
            p1.createCell(6).setCellValue("Devi");
            p1.createCell(7).setCellValue(85000);

            Row p2 = pay.createRow(2);
            p2.createCell(0).setCellValue("REAL_1002");
            p2.createCell(1).setCellValue("Anita");
            p2.createCell(2).setCellValue("9876500002");
            p2.createCell(3).setCellValue("2026-12-10");
            p2.createCell(4).setCellValue(10000);
            p2.createCell(5).setCellValue("Norm");
            p2.createCell(6).setCellValue("Priya");
            p2.createCell(7).setCellValue(110000);

            Row p3 = pay.createRow(3);
            p3.createCell(0).setCellValue("UNKNOWN_9999");
            p3.createCell(1).setCellValue("Missing Cust");
            p3.createCell(3).setCellValue("2026-12-11");
            p3.createCell(4).setCellValue(5000);
            p3.createCell(6).setCellValue("Devi");

            // 3. PTP sheet
            Sheet ptp = wb.createSheet("PTP");
            Row ptph = ptp.createRow(0);
            String[] ptpCols = {"realid", "firstname", "mobile_no", "PTP DATE", "AMOUNT", "Payment Type", "TC NAME ", "ENR"};
            for (int i = 0; i < ptpCols.length; i++) ptph.createCell(i).setCellValue(ptpCols[i]);
            Row ptp1 = ptp.createRow(1);
            ptp1.createCell(0).setCellValue("REAL_1002");
            ptp1.createCell(1).setCellValue("Anita");
            ptp1.createCell(2).setCellValue("9876500002");
            ptp1.createCell(3).setCellValue("22/12/2026");
            ptp1.createCell(4).setCellValue(25000);
            ptp1.createCell(5).setCellValue("Norm");
            ptp1.createCell(6).setCellValue("Priya");
            ptp1.createCell(7).setCellValue(110000);

            // 4. BPTP sheet
            Sheet bptp = wb.createSheet("BPTP");
            Row bptph = bptp.createRow(0);
            for (int i = 0; i < ptpCols.length; i++) bptph.createCell(i).setCellValue(ptpCols[i]);
            Row b1 = bptp.createRow(1);
            b1.createCell(0).setCellValue("REAL_1002");
            b1.createCell(1).setCellValue("Anita");
            b1.createCell(2).setCellValue("9876500002");
            b1.createCell(3).setCellValue("2026-12-14");
            b1.createCell(4).setCellValue(25000);
            b1.createCell(5).setCellValue("Norm");
            b1.createCell(6).setCellValue("Priya");
            b1.createCell(7).setCellValue(110000);

            // 5. Feedback sheet
            Sheet fb = wb.createSheet("Feedback");
            Row fbh = fb.createRow(0);
            fbh.createCell(0).setCellValue("Real ID");
            fbh.createCell(1).setCellValue("TC Name");
            fbh.createCell(2).setCellValue("7TH DISPO");
            fbh.createCell(3).setCellValue("16TH DISPO");
            fbh.createCell(4).setCellValue("Remarks");
            Row fb1 = fb.createRow(1);
            fb1.createCell(0).setCellValue("REAL_1002");
            fb1.createCell(1).setCellValue("Priya");
            fb1.createCell(2).setCellValue("CB");
            fb1.createCell(3).setCellValue(cust2Dispo16);
            fb1.createCell(4).setCellValue("Customer asked to call evening");

            // 6. MIS sheet (cols 17..30 Daily Tracker structure)
            Sheet mis = wb.createSheet("MIS");
            Row mr0 = mis.createRow(0);
            mr0.createCell(17).setCellValue("Date");
            mr0.createCell(18).setCellValue("Target");
            mr0.createCell(20).setCellValue("Target Cum");
            mr0.createCell(22).setCellValue("Devi");
            mr0.createCell(24).setCellValue("Priya");
            mr0.createCell(26).setCellValue("Total");

            Row mr1 = mis.createRow(1);
            mr1.createCell(18).setCellValue("#");
            mr1.createCell(19).setCellValue("Value");
            mr1.createCell(20).setCellValue("#");
            mr1.createCell(21).setCellValue("Value");
            mr1.createCell(22).setCellValue("#");
            mr1.createCell(23).setCellValue("$");
            mr1.createCell(24).setCellValue("#");
            mr1.createCell(25).setCellValue("$");
            mr1.createCell(26).setCellValue("#");
            mr1.createCell(27).setCellValue("$");

            Row md1 = mis.createRow(2);
            md1.createCell(17).setCellValue("2026-12-05");
            md1.createCell(18).setCellValue(5);
            md1.createCell(19).setCellValue(day5TargetVal);
            md1.createCell(20).setCellValue(5);
            md1.createCell(21).setCellValue(day5TargetVal);
            md1.createCell(22).setCellValue(1);
            md1.createCell(23).setCellValue(15000);
            md1.createCell(26).setCellValue(1);
            md1.createCell(27).setCellValue(15000);

            Row md2 = mis.createRow(3);
            md2.createCell(17).setCellValue("2026-12-06");
            md2.createCell(18).setCellValue(6);
            md2.createCell(19).setCellValue(day6TargetVal);
            md2.createCell(20).setCellValue(11);
            md2.createCell(21).setCellValue(day5TargetVal + day6TargetVal);
            md2.createCell(24).setCellValue(1);
            md2.createCell(25).setCellValue(10000);
            md2.createCell(26).setCellValue(1);
            md2.createCell(27).setCellValue(10000);

            Row mTotal = mis.createRow(4);
            mTotal.createCell(17).setCellValue("Total");
            mTotal.createCell(18).setCellValue(11);
            mTotal.createCell(19).setCellValue(day5TargetVal + day6TargetVal);
            mTotal.createCell(22).setCellValue(1);
            mTotal.createCell(23).setCellValue(15000);
            mTotal.createCell(24).setCellValue(1);
            mTotal.createCell(25).setCellValue(10000);
            mTotal.createCell(26).setCellValue(2);
            mTotal.createCell(27).setCellValue(25000);

            // 7. Sheet1 (OCBC Daily Performance report block)
            Sheet s1 = wb.createSheet("Sheet1");
            Row sr0 = s1.createRow(0);
            sr0.createCell(0).setCellValue("OCBC NPA");
            Row sr1 = s1.createRow(1);
            sr1.createCell(0).setCellValue("16-Dec");
            sr1.createCell(2).setCellValue("Telangana");

            Row sr2 = s1.createRow(2);
            sr2.createCell(1).setCellValue("Caller Name");
            sr2.createCell(2).setCellValue("Allocation");
            sr2.createCell(4).setCellValue("Month Target");
            sr2.createCell(5).setCellValue("MTD Count");
            sr2.createCell(6).setCellValue("MTD Value");
            sr2.createCell(11).setCellValue("PTP Stock Count");
            sr2.createCell(12).setCellValue("PTP Stock Value");

            Row sc1 = s1.createRow(4);
            sc1.createCell(1).setCellValue("Devi");
            sc1.createCell(2).setCellValue(1);
            sc1.createCell(4).setCellValue(50000);
            sc1.createCell(5).setCellValue(1);
            sc1.createCell(6).setCellValue(deviMtdVal);
            sc1.createCell(11).setCellValue(0);
            sc1.createCell(12).setCellValue(0);

            Row sc2 = s1.createRow(5);
            sc2.createCell(1).setCellValue("Priya");
            sc2.createCell(2).setCellValue(1);
            sc2.createCell(4).setCellValue(50000);
            sc2.createCell(5).setCellValue(1);
            sc2.createCell(6).setCellValue(10000);
            sc2.createCell(11).setCellValue(1);
            sc2.createCell(12).setCellValue(25000);

            wb.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildOcbcWorkbook(String dateStr, String stateName, double mtdTotalVal, double todayTotalVal, Double rorVal) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("OCBC");
            Row b0 = sheet.createRow(0);
            b0.createCell(0).setCellValue("OCBC NPA");
            b0.createCell(2).setCellValue("Report Date: " + dateStr);
            b0.createCell(4).setCellValue("State: " + stateName);

            // Multi-level headers (row 2 = super-header with merged cells, row 3 = sub-header Count/Value)
            Row h1 = sheet.createRow(2);
            h1.createCell(0).setCellValue("Caller Name");
            h1.createCell(1).setCellValue("Allocation");
            h1.createCell(2).setCellValue("Month Target");
            h1.createCell(3).setCellValue("MTD Collections");
            h1.createCell(5).setCellValue("Today's Collection");
            h1.createCell(7).setCellValue("Tomorrow's Plan");
            h1.createCell(8).setCellValue("Validated PTP Stock in Hand");
            h1.createCell(10).setCellValue("ROR %");
            h1.createCell(11).setCellValue("Fresh PTP Generation");
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 3, 4));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 5, 6));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 8, 9));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 11, 12));

            Row h2 = sheet.createRow(3);
            h2.createCell(3).setCellValue("Count");
            h2.createCell(4).setCellValue("Value");
            h2.createCell(5).setCellValue("Count");
            h2.createCell(6).setCellValue("Value");
            h2.createCell(7).setCellValue("Count");
            h2.createCell(8).setCellValue("Count");
            h2.createCell(9).setCellValue("Value");
            h2.createCell(11).setCellValue("Count");
            h2.createCell(12).setCellValue("Value");

            String[] callers = {"Ramakrishna", "Priya", "Ranjitha", "Meghana"};
            for (int i = 0; i < callers.length; i++) {
                Row r = sheet.createRow(4 + i);
                r.createCell(0).setCellValue(callers[i]);
                r.createCell(1).setCellValue(50);
                r.createCell(2).setCellValue(100000);
                r.createCell(3).setCellValue(4);
                r.createCell(4).setCellValue(mtdTotalVal / 4.0);
                r.createCell(5).setCellValue(1);
                r.createCell(6).setCellValue(todayTotalVal / 4.0);
                r.createCell(7).setCellValue(6);
                r.createCell(8).setCellValue(10);
                r.createCell(9).setCellValue(45000);
                if (rorVal != null) {
                    r.createCell(10).setCellValue(rorVal);
                }
                r.createCell(11).setCellValue(3);
                r.createCell(12).setCellValue(20000);
            }

            Row total = sheet.createRow(8);
            total.createCell(0).setCellValue("TOTAL");
            total.createCell(1).setCellValue(200);
            total.createCell(2).setCellValue(400000);
            total.createCell(3).setCellValue(16);
            total.createCell(4).setCellValue(mtdTotalVal);
            total.createCell(5).setCellValue(4);
            total.createCell(6).setCellValue(todayTotalVal);
            total.createCell(7).setCellValue(24);
            total.createCell(8).setCellValue(40);
            total.createCell(9).setCellValue(180000);
            if (rorVal != null) {
                total.createCell(10).setCellValue(rorVal);
            }
            total.createCell(11).setCellValue(12);
            total.createCell(12).setCellValue(80000);

            wb.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildSampleWorkbookWithMultipleN1N2N3AndExcluded() throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            for (int i = 0; i < ALL_54_HEADERS.size(); i++) {
                header.createCell(i).setCellValue(ALL_54_HEADERS.get(i));
            }
            header.createCell(54).setCellValue("bank_branch_code");

            writeRow(sheet.createRow(1), "R1", "BOB", "Telangana", "Hyderabad", "011001", "CUST001", "N1", "NPA", "0987654321", 100000.50, "BR-1");
            writeRow(sheet.createRow(2), "R2", "BOB", "Karnataka", "Bengaluru", "560001", "CUST002", "N1", "NPA", "9811122233", 50000.00, "BR-2");
            writeRow(sheet.createRow(3), "R3", "BOB", "Telangana", "Warangal", "506001", "CUST003", "N2", "NPA", "9811122234", 60000.00, "BR-3");
            writeRow(sheet.createRow(4), "R4", "BOB", "Andhra Pradesh", "Vijayawada", "520001", "CUST004", "N2", "NPA", "9811122235", 70000.00, "BR-4");
            writeRow(sheet.createRow(5), "R5", "BOB", "Tamil Nadu", "Chennai", "600001", "CUST005", "N3", "NPA", "9811122236", 80000.00, "BR-5");
            // Excluded rows (first cd_bucket is B1 and Recovery, even if second says NPA)
            writeRow(sheet.createRow(6), "R6", "BOB", "Kerala", "Kochi", "682001", "CUST006", "B1", "NPA", "9811122237", 90000.00, "BR-6");
            writeRow(sheet.createRow(7), "R7", "BOB", "Telangana", "Nizamabad", "503001", "CUST007", "Recovery", "WOF", "9811122238", 40000.00, "BR-7");

            wb.write(out);
            return out.toByteArray();
        }
    }

    private void writeRow(Row row, String realId, String bank, String state, String city,
                          String pin, String custId, String bucket1, String bucket2,
                          String phone, double principal, String branchCode) {
        row.createCell(0).setCellValue(realId);
        row.createCell(1).setCellValue(bank);
        row.createCell(2).setCellValue(state);
        row.createCell(3).setCellValue(city);
        row.createCell(4).setCellValue("2026-12-01");
        row.createCell(5).setCellValue(pin);
        row.createCell(6).setCellValue(custId);
        row.createCell(7).setCellValue(12000);
        row.createCell(8).setCellValue(principal + 5000);
        row.createCell(9).setCellValue(3500);
        row.createCell(10).setCellValue(bucket1);
        row.createCell(11).setCellValue(95);
        row.createCell(18).setCellValue(principal);
        row.createCell(28).setCellValue("SALARIED");
        row.createCell(37).setCellValue("Test");
        row.createCell(38).setCellValue("User");
        row.createCell(39).setCellValue(phone);
        row.createCell(40).setCellValue("test@example.com");
        row.createCell(48).setCellValue("Leadpro");
        row.createCell(49).setCellValue(bucket2);
        row.createCell(54).setCellValue(branchCode);
    }
}
