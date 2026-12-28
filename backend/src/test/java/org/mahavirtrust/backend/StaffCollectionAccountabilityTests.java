package org.mahavirtrust.backend;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.security.JwtTokenProvider;
import org.mahavirtrust.backend.service.collection.CollectionFinancialService;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.mahavirtrust.backend.service.donation.DonationLifecycleService;
import org.mahavirtrust.backend.service.payment.CashfreePaymentGatewayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class StaffCollectionAccountabilityTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AdminUserRepository adminUserRepository;
    @Autowired private StaffProfileRepository staffRepository;
    @Autowired private CollectionProjectRepository projectRepository;
    @Autowired private ProjectAssignmentRepository assignmentRepository;
    @Autowired private StaffQrIdentityRepository qrRepository;
    @Autowired private CashCollectionRepository cashCollectionRepository;
    @Autowired private CashHandoverRepository handoverRepository;
    @Autowired private CashHandoverItemRepository handoverItemRepository;
    @Autowired private ProjectExpenseRepository expenseRepository;
    @Autowired private BankDepositRepository depositRepository;
    @Autowired private FinancialLedgerEntryRepository ledgerRepository;
    @Autowired private ExpenseStatusHistoryRepository expenseHistoryRepository;
    @Autowired private ExpenseAttachmentRepository expenseAttachmentRepository;
    @Autowired private TaskActivityHistoryRepository taskHistoryRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private StaffProfileAuditHistoryRepository staffAuditRepository;
    @Autowired private WorkforceNotificationRepository notificationRepository;
    @Autowired private StaffDesignationRepository designationRepository;
    @Autowired private ManualBankTransferClaimRepository manualClaimRepository;
    @Autowired private DonationRepository donationRepository;
    @Autowired private HistoricalAttributionReconciliationRepository historicalReconciliationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private StaffAndProjectService staffAndProjectService;
    @Autowired private CollectionFinancialService financialService;

    @MockitoBean
    private CashfreePaymentGatewayService cashfreeGatewayService;

    private String adminToken;
    private String financeToken;

    @BeforeEach
    void setup() {
        cleanCollectionTables();

        AdminUser admin = adminUserRepository.findByUsername("collection_admin").orElseGet(() ->
                adminUserRepository.save(new AdminUser(
                        "collection_admin", "cadmin@mect.org.in",
                        passwordEncoder.encode("StrongPass#2026"), "Trust Admin", Role.ROLE_ADMIN))
        );
        AdminUser finance = adminUserRepository.findByUsername("collection_finance").orElseGet(() ->
                adminUserRepository.save(new AdminUser(
                        "collection_finance", "cfinance@mect.org.in",
                        passwordEncoder.encode("StrongPass#2026"), "Finance Officer", Role.ROLE_FINANCE_OFFICER))
        );

        adminToken = jwtTokenProvider.generateAccessToken(admin.getUsername(), admin.getRole().name());
        financeToken = jwtTokenProvider.generateAccessToken(finance.getUsername(), finance.getRole().name());
    }

    @AfterEach
    void tearDown() {
        cleanCollectionTables();
    }

    private void cleanCollectionTables() {
        historicalReconciliationRepository.deleteAll();
        notificationRepository.deleteAll();
        taskHistoryRepository.deleteAll();
        taskRepository.deleteAll();
        ledgerRepository.deleteAll();
        depositRepository.deleteAll();
        expenseHistoryRepository.deleteAll();
        expenseAttachmentRepository.deleteAll();
        expenseRepository.deleteAll();
        handoverItemRepository.deleteAll();
        handoverRepository.deleteAll();
        cashCollectionRepository.deleteAll();
        manualClaimRepository.deleteAll();
        donationRepository.deleteAll();
        qrRepository.deleteAll();
        assignmentRepository.deleteAll();
        projectRepository.deleteAll();
        staffAuditRepository.deleteAll();
        staffRepository.deleteAll();
    }

    @Test
    @DisplayName("Full vertical slice + financial invariants + RBAC & separation-of-duties")
    void endToEndStaffCollectionAndFinancialAccountability() throws Exception {
        // 1. Register Staff via Admin API -> MECT-ST-00001 + QR generated
        String staffUsername = "staff_ramesh_" + System.nanoTime();
        String staffBody = objectMapper.writeValueAsString(Map.of(
                "username", staffUsername,
                "email", "ramesh." + System.nanoTime() + "@mect.org.in",
                "password", "StaffPass#2026",
                "fullName", "Ramesh Naik",
                "designation", "Field Coordinator",
                "phone", "+919876543210",
                "branchName", "Balangir"
        ));
        String staffResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.staffCode").value(org.hamcrest.Matchers.startsWith("MECT-ST-")))
                .andExpect(jsonPath("$.qrToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        JsonNode staffJson = objectMapper.readTree(staffResp);
        long staffId = staffJson.path("id").asLong();
        String qrToken1 = staffJson.path("qrToken").asString();
        StaffProfile staff = staffRepository.findById(staffId).orElseThrow();
        String staffToken = jwtTokenProvider.generateAccessToken(staffUsername, Role.ROLE_COLLECTION_STAFF.name());

        // Security: Staff cannot access admin endpoints (403), unauthenticated cannot access /staff/dashboard (401)
        mockMvc.perform(get("/staff/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/collection/staff").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        // 2. Create ACTIVE Project + CLOSED Project
        String projBody = objectMapper.writeValueAsString(Map.of(
                "name", "Hanuman Murti",
                "description", "Cultural & community project",
                "fundingTarget", 500000.00,
                "programmeCode", "EDUCATION_LEARNING",
                "status", "ACTIVE",
                "publicVisible", true
        ));
        String projResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectCode").value(org.hamcrest.Matchers.startsWith("MECT-PRJ-")))
                .andReturn().getResponse().getContentAsString();
        JsonNode projJson = objectMapper.readTree(projResp);
        long activeProjectId = projJson.path("id").asLong();
        String activeProjectCode = projJson.path("projectCode").asString();

        CollectionProject closedProject = staffAndProjectService.createProject(
                "Closed Archive Project", "Closed", "Archive", new BigDecimal("10000.00"),
                LocalDate.now().minusMonths(6), LocalDate.now().minusDays(1),
                null, "GENERAL_FUND", "CLOSED", false, "collection_admin", "127.0.0.1"
        );

        // Staff cannot record cash for unassigned project (403)
        mockMvc.perform(post("/staff/cash-collections")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", activeProjectId,
                                "donorName", "Unassigned Test",
                                "amount", 500.00
                        ))))
                .andExpect(status().isForbidden());

        // Assign staff to active project
        mockMvc.perform(post("/admin/collection/projects/" + activeProjectId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // 3. Public QR scan resolves staff & active projects (never creates a donation)
        mockMvc.perform(get("/public/collection/qr/" + qrToken1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.staffCode").value(staff.getStaffCode()))
                .andExpect(jsonPath("$.staffName").value("Ramesh Naik"));
        assertThat(donationRepository.count()).isZero();
        assertThat(cashCollectionRepository.count()).isZero();

        // Regenerate QR -> old token rejected (404), new token accepted
        String regenResp = mockMvc.perform(post("/admin/collection/staff/" + staffId + "/qr/regenerate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Routine rotation\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String qrToken2 = objectMapper.readTree(regenResp).path("publicToken").asString();

        mockMvc.perform(get("/public/collection/qr/" + qrToken1)).andExpect(status().isNotFound());
        mockMvc.perform(get("/public/collection/qr/" + qrToken2)).andExpect(status().isOk());

        // Staff can download their own QR PNG
        mockMvc.perform(get("/staff/qr/image").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        // 4. Staff records Cash Collection (INR 1500.00)
        String cashResp = mockMvc.perform(post("/staff/cash-collections")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", activeProjectId,
                                "donorName", "Suresh Patel",
                                "donorPhone", "9437000001",
                                "amount", 1500.00,
                                "submitImmediately", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long cashId = objectMapper.readTree(cashResp).path("id").asLong();

        // Separation of duties: staff cannot verify own cash collection (403)
        mockMvc.perform(post("/admin/collection/cash-collections/" + cashId + "/verify")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isForbidden());

        // Staff submits handover
        String hndResp = mockMvc.perform(post("/staff/handovers")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cashCollectionIds", List.of(cashId)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expectedAmount").value(1500.00))
                .andReturn().getResponse().getContentAsString();
        long handoverId = objectMapper.readTree(hndResp).path("id").asLong();

        // Finance officer receives handover (exact INR 1500 -> RECEIVED + cash collection VERIFIED + receipt issued)
        mockMvc.perform(post("/admin/collection/handovers/" + handoverId + "/receive")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receivedAmount\":1500.00,\"notes\":\"Counted and matched\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.discrepancyAmount").value(0));

        CashCollection verifiedCash = cashCollectionRepository.findById(cashId).orElseThrow();
        assertThat(verifiedCash.getStatus()).isEqualTo("VERIFIED");
        assertThat(verifiedCash.getReceiptNumber()).startsWith("MECT-CR-");

        // 5. Online Cashfree donation with QR attribution & CLOSED project rejection
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );
        when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
            Donation d = inv.getArgument(0);
            return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                    "CASHFREE", d.getDonationReference(), null, null, null, null,
                    java.time.Instant.now().plusSeconds(900), "cf_1", "sess_1", "sandbox"
            );
        });

        // Closed project rejected
        mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 500.00,
                                "donorName", "Online Donor",
                                "donorEmail", "online@example.org",
                                "staffQrToken", qrToken2,
                                "collectionProjectCode", closedProject.getProjectCode()
                        ))))
                .andExpect(status().is4xxClientError());

        // Active project accepted & attributed
        String orderResp = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 2500.00,
                                "donorName", "Online Donor",
                                "donorEmail", "online@example.org",
                                "staffQrToken", qrToken2,
                                "collectionProjectCode", activeProjectCode
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(orderResp).path("orderId").asString();

        Donation onlineDon = donationRepository.findByDonationReference(orderId).orElseThrow();
        assertThat(onlineDon.getStaff().getId()).isEqualTo(staffId);
        assertThat(onlineDon.getCollectionProject().getId()).isEqualTo(activeProjectId);

        // Simulate Cashfree PAID verification
        String uniqueEndToEndCfPayId = "cf_pay_1_" + System.nanoTime();
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(anyString(), any(), anyString())).thenReturn(
                new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        orderId, "cf_1", "PAID", new BigDecimal("2500.00"), "INR",
                        uniqueEndToEndCfPayId, "SUCCESS", new BigDecimal("2500.00"), "INR",
                        "upi", "UTR999", null, "SUCCESSFUL"
                )
        );
        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", orderId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"));

        // 6. Expenses: unapproved expense MUST NOT reduce available balance; approved expense DOES
        String expResp = mockMvc.perform(post("/admin/collection/expenses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", activeProjectId,
                                "category", "MATERIALS",
                                "description", "Textbooks",
                                "amount", 400.00
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long expId = objectMapper.readTree(expResp).path("id").asLong();

        // Total verified = 1500 (cash) + 2500 (online) = 4000; unapproved expense = 400 -> available MUST still be 4000
        mockMvc.perform(get("/admin/collection/projects/" + activeProjectId + "/summary")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVerifiedDonations").value(4000.00))
                .andExpect(jsonPath("$.approvedExpensesTotal").value(0))
                .andExpect(jsonPath("$.availableProjectBalance").value(4000.00));

        // Self-approval by admin who submitted expense must fail (403)
        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/decision")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"paymentReference\":\"NEFT-101\"}"))
                .andExpect(status().isForbidden());

        // Finance officer approves expense -> available balance becomes 3600.00
        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/decision")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"paymentReference\":\"NEFT-101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/admin/collection/projects/" + activeProjectId + "/summary")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedExpensesTotal").value(400.00))
                .andExpect(jsonPath("$.availableProjectBalance").value(3600.00));

        // 7. Bank Deposit + CSV Export + Staff Dashboard
        mockMvc.perform(post("/admin/collection/deposits")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", activeProjectId,
                                "handoverId", handoverId,
                                "amount", 1500.00,
                                "bankAccountLabel", "SBI Balangir Main",
                                "bankReference", "SBI-DEP-2026-01"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/admin/collection/reports/ledger.csv")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ONLINE_DONATION_VERIFIED")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("CASH_COLLECTION_VERIFIED")));

        mockMvc.perform(get("/staff/dashboard").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.cashVerifiedTotal").value(1500.00))
                .andExpect(jsonPath("$.totals.onlineVerifiedTotal").value(2500.00))
                .andExpect(jsonPath("$.totals.totalVerifiedCollected").value(4000.00));

        // 8. Suspend staff -> historical collections preserved
        mockMvc.perform(patch("/admin/collection/staff/" + staffId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        assertThat(cashCollectionRepository.findByStaff_IdOrderByCreatedAtDesc(staffId)).hasSize(1);
    }

    @Test
    @DisplayName("Hardening: non-finance admin RBAC 403, handover custody guard, expense overdraft guard, and refund ledger")
    void securityRbacHardeningOverdraftHandoverCustodyAndRefundLedger() throws Exception {
        // 1. SEC-01: Non-finance admin roles must receive 403 on all read/export endpoints
        AdminUser contentAdmin = adminUserRepository.findByUsername("collection_content_admin").orElseGet(() ->
                adminUserRepository.save(new AdminUser(
                        "collection_content_admin", "ccontent@mect.org.in",
                        passwordEncoder.encode("StrongPass#2026"), "Content Admin", Role.ROLE_CONTENT_ADMIN))
        );
        String contentAdminToken = jwtTokenProvider.generateAccessToken(contentAdmin.getUsername(), contentAdmin.getRole().name());

        for (String endpoint : List.of(
                "/admin/collection/summary",
                "/admin/collection/staff",
                "/admin/collection/projects",
                "/admin/collection/cash-collections",
                "/admin/collection/handovers",
                "/admin/collection/expenses",
                "/admin/collection/deposits",
                "/admin/collection/ledger",
                "/admin/collection/reports/ledger.csv"
        )) {
            mockMvc.perform(get(endpoint).header("Authorization", "Bearer " + contentAdminToken))
                    .andExpect(status().isForbidden());
        }

        // Setup staff + active project + assignment
        String staffUsername = "staff_hardening_" + System.nanoTime();
        String staffResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", staffUsername,
                                "email", "hardening." + System.nanoTime() + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Hardening Staff",
                                "designation", "Field Coordinator"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode staffJson = objectMapper.readTree(staffResp);
        long staffId = staffJson.path("id").asLong();
        String qrToken = staffJson.path("qrToken").asString();
        String staffToken = jwtTokenProvider.generateAccessToken(staffUsername, Role.ROLE_COLLECTION_STAFF.name());

        String projResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Hardening Project",
                                "fundingTarget", 100000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode projJson = objectMapper.readTree(projResp);
        long projectId = projJson.path("id").asLong();
        String projectCode = projJson.path("projectCode").asString();

        mockMvc.perform(post("/admin/collection/projects/" + projectId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // 2. FIN-03: RECORDED cash collection cannot bypass CashHandover via direct verify
        String cashResp = mockMvc.perform(post("/staff/cash-collections")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projectId,
                                "donorName", "Bypass Test",
                                "amount", 1000.00,
                                "submitImmediately", false
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long cashId = objectMapper.readTree(cashResp).path("id").asLong();

        mockMvc.perform(post("/admin/collection/cash-collections/" + cashId + "/verify")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().is4xxClientError());

        // Submit handover -> receive short (DISPUTED) -> direct verify still blocked until reconciled
        String hndResp = mockMvc.perform(post("/staff/handovers")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cashCollectionIds", List.of(cashId)))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long handoverId = objectMapper.readTree(hndResp).path("id").asLong();

        mockMvc.perform(post("/admin/collection/handovers/" + handoverId + "/receive")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receivedAmount\":900.00,\"notes\":\"Short by 100\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPUTED"));

        mockMvc.perform(post("/admin/collection/cash-collections/" + cashId + "/verify")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().is4xxClientError());

        // 3. FIN-01: Online donation + partial refund + full refund ledger & summary accuracy
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );
        when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
            Donation d = inv.getArgument(0);
            return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                    "CASHFREE", d.getDonationReference(), null, null, null, null,
                    java.time.Instant.now().plusSeconds(900), "cf_ref_ord_1", "sess_ref_1", "sandbox"
            );
        });

        String orderResp = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 2500.00,
                                "donorName", "Refund Donor",
                                "donorEmail", "refund@example.org",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", projectCode
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(orderResp).path("orderId").asString();

        String uniqueCfPayId = "cf_pay_ref_" + System.nanoTime();
        String uniqueRefundId = "cf_refund_part_" + System.nanoTime();
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(anyString(), any(), anyString())).thenReturn(
                new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        orderId, "cf_ref_ord_1", "PAID", new BigDecimal("2500.00"), "INR",
                        uniqueCfPayId, "SUCCESS", new BigDecimal("2500.00"), "INR",
                        "upi", "UTR_REF_99", null, "SUCCESSFUL"
                )
        );
        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", orderId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"));

        // 4. FIN-02: Overdraft expense (> 2500.00) must be rejected
        String overdraftExpResp = mockMvc.perform(post("/admin/collection/expenses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projectId,
                                "category", "INFRA",
                                "description", "Excess expense",
                                "amount", 3000.00
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long overdraftExpId = objectMapper.readTree(overdraftExpResp).path("id").asLong();

        mockMvc.perform(post("/admin/collection/expenses/" + overdraftExpId + "/decision")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"paymentReference\":\"NEFT-OVER\"}"))
                .andExpect(status().is4xxClientError());

        // Trigger partial refund (500.00) via Cashfree webhook -> net onlineVerifiedTotal = 2000.00
        when(cashfreeGatewayService.verifyWebhookSignature(anyString(), anyString(), anyString())).thenReturn(true);
        String partialRefundPayload = """
                {
                  "type": "REFUND_STATUS_WEBHOOK",
                  "data": {
                    "order": { "order_id": "%s" },
                    "refund": { "cf_refund_id": "%s", "cf_payment_id": "%s", "refund_amount": 500.00, "refund_status": "SUCCESS" }
                  }
                }
                """.formatted(orderId, uniqueRefundId, uniqueCfPayId);
        mockMvc.perform(post("/webhooks/payments/cashfree")
                        .header("x-webhook-timestamp", String.valueOf(java.time.Instant.now().toEpochMilli()))
                        .header("x-webhook-signature", "mock_valid_sig")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(partialRefundPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donationStatus").value("PARTIALLY_REFUNDED"));

        // Duplicate refund webhook must be ignored cleanly
        mockMvc.perform(post("/webhooks/payments/cashfree")
                        .header("x-webhook-timestamp", String.valueOf(java.time.Instant.now().toEpochMilli()))
                        .header("x-webhook-signature", "mock_valid_sig")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(partialRefundPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(org.hamcrest.Matchers.startsWith("IGNORED_DUPLICATE")));

        // Failed refund webhook must NOT change balance
        String failedRefundPayload = """
                {
                  "type": "REFUND_STATUS_WEBHOOK",
                  "data": {
                    "order": { "order_id": "%s" },
                    "refund": { "cf_refund_id": "cf_ref_fail_%s", "cf_payment_id": "%s", "refund_amount": 500.00, "refund_status": "FAILED" }
                  }
                }
                """.formatted(orderId, System.nanoTime(), uniqueCfPayId);
        mockMvc.perform(post("/webhooks/payments/cashfree")
                        .header("x-webhook-timestamp", String.valueOf(java.time.Instant.now().toEpochMilli()))
                        .header("x-webhook-signature", "mock_valid_sig")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(failedRefundPayload))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/collection/projects/" + projectId + "/summary")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineVerifiedTotal").value(2000.00))
                .andExpect(jsonPath("$.availableProjectBalance").value(2000.00));

        mockMvc.perform(get("/admin/collection/reports/ledger.csv")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ONLINE_DONATION_REFUNDED")));
    }

    @Test
    @DisplayName("Concurrency & Duplicate Protection: concurrent staff/project codes, concurrent expense overdraft lock, duplicate handover")
    void concurrencyAndDuplicateProtection() throws Exception {
        // Concurrent Staff & Project code generation (4 threads each)
        var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        var startLatch = new java.util.concurrent.CountDownLatch(1);
        List<java.util.concurrent.Future<String>> staffFutures = new java.util.ArrayList<>();
        List<java.util.concurrent.Future<String>> projFutures = new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            staffFutures.add(pool.submit(() -> {
                startLatch.await();
                long nano = System.nanoTime();
                return staffAndProjectService.registerStaff(
                        "conc_staff_" + idx + "_" + nano,
                        "conc" + idx + "." + nano + "@mect.org.in",
                        "StaffPass#2026", "Conc Staff " + idx, "Coordinator",
                        null, null, null, "collection_admin", "127.0.0.1"
                ).getStaffCode();
            }));
            projFutures.add(pool.submit(() -> {
                startLatch.await();
                return staffAndProjectService.createProject(
                        "Conc Project " + idx + " " + System.nanoTime(), "Desc", "Obj",
                        new BigDecimal("50000.00"), null, null, null,
                        "EDUCATION_LEARNING", "ACTIVE", true, "collection_admin", "127.0.0.1"
                ).getProjectCode();
            }));
        }
        startLatch.countDown();
        java.util.Set<String> staffCodes = new java.util.HashSet<>();
        java.util.Set<String> projCodes = new java.util.HashSet<>();
        for (var f : staffFutures) staffCodes.add(f.get());
        for (var f : projFutures) projCodes.add(f.get());
        pool.shutdown();
        assertThat(staffCodes).hasSize(4);
        assertThat(projCodes).hasSize(4);

        // Concurrent expense approval against fixed INR 2000 balance: two INR 1500 approvals -> only 1 succeeds
        StaffProfile staff = staffAndProjectService.registerStaff(
                "conc_exp_staff_" + System.nanoTime(), "concexp" + System.nanoTime() + "@mect.org.in",
                "StaffPass#2026", "Exp Staff", "Coordinator", null, null, null, "collection_admin", "127.0.0.1");
        CollectionProject proj = staffAndProjectService.createProject(
                "Conc Exp Project " + System.nanoTime(), "Desc", "Obj",
                new BigDecimal("50000.00"), null, null, null,
                "EDUCATION_LEARNING", "ACTIVE", true, "collection_admin", "127.0.0.1");
        staffAndProjectService.assignStaffToProject(proj.getId(), staff.getId(), "collection_admin", "127.0.0.1");

        CashCollection cc = financialService.recordCashCollection(
                staff.getAdminUser().getUsername(), proj.getId(), "Donor Conc", null, null, null,
                new BigDecimal("2000.00"), LocalDate.now(), null, true, "127.0.0.1");
        CashHandover hnd = financialService.submitHandover(staff.getAdminUser().getUsername(), List.of(cc.getId()), "127.0.0.1");
        // Duplicate handover with same cash collection must fail
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                financialService.submitHandover(staff.getAdminUser().getUsername(), List.of(cc.getId()), "127.0.0.1")
        ).isInstanceOf(IllegalStateException.class);
        financialService.receiveHandover(hnd.getId(), new BigDecimal("2000.00"), "Matched", "collection_finance", "127.0.0.1");

        ProjectExpense e1 = financialService.submitExpense(proj.getId(), "OPS", "Exp 1", new BigDecimal("1500.00"), LocalDate.now(), null, "collection_admin", "127.0.0.1");
        ProjectExpense e2 = financialService.submitExpense(proj.getId(), "OPS", "Exp 2", new BigDecimal("1500.00"), LocalDate.now(), null, "collection_admin", "127.0.0.1");

        var expPool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var expLatch = new java.util.concurrent.CountDownLatch(1);
        var f1 = expPool.submit(() -> {
            expLatch.await();
            try {
                financialService.approveOrRejectExpense(e1.getId(), true, "REF-1", null, "collection_finance", "127.0.0.1");
                return true;
            } catch (Exception ex) {
                return false;
            }
        });
        var f2 = expPool.submit(() -> {
            expLatch.await();
            try {
                financialService.approveOrRejectExpense(e2.getId(), true, "REF-2", null, "collection_finance", "127.0.0.1");
                return true;
            } catch (Exception ex) {
                return false;
            }
        });
        expLatch.countDown();
        int successCount = (f1.get() ? 1 : 0) + (f2.get() ? 1 : 0);
        expPool.shutdown();
        assertThat(successCount).isEqualTo(1);
        BigDecimal remaining = (BigDecimal) financialService.getProjectFinancialSummary(proj.getId()).get("availableProjectBalance");
        assertThat(remaining).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("Workflow Completion: Project CRUD, ZXing QR decode, scoped QR assignment, SBI direct-transfer attribution & staff reports")
    void workflowCompletionProjectCrudQrDecodeSbiClaimAndAssignmentScope() throws Exception {
        // 1. Register Staff + Create 2 Projects (only assign Project A)
        String staffUsername = "wf_staff_" + System.nanoTime();
        String staffResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", staffUsername,
                                "email", "wf." + System.nanoTime() + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Workflow Staff",
                                "designation", "Field Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode staffJson = objectMapper.readTree(staffResp);
        long staffId = staffJson.path("id").asLong();
        String staffCode = staffJson.path("staffCode").asString();
        String qrToken = staffJson.path("qrToken").asString();
        String staffToken = jwtTokenProvider.generateAccessToken(staffUsername, Role.ROLE_COLLECTION_STAFF.name());

        String projAResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Assigned Project A",
                                "objective", "Education Support",
                                "fundingTarget", 100000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long projAId = objectMapper.readTree(projAResp).path("id").asLong();
        String projACode = objectMapper.readTree(projAResp).path("projectCode").asString();

        String projBResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Unassigned Project B",
                                "fundingTarget", 50000.00,
                                "programmeCode", "GENERAL_FUND",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String projBCode = objectMapper.readTree(projBResp).path("projectCode").asString();

        // 2. Edit Project A via PUT /admin/collection/projects/{id}
        mockMvc.perform(put("/admin/collection/projects/" + projAId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Assigned Project A Updated",
                                "objective", "Updated Objective",
                                "description", "Updated Description",
                                "fundingTarget", 125000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "publicVisible", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Assigned Project A Updated"));

        // Assign staff to Project A only
        mockMvc.perform(post("/admin/collection/projects/" + projAId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // 3. Decode Admin & Staff QR PNGs using ZXing and verify exact official donation URL
        byte[] adminQrPng = mockMvc.perform(get("/admin/collection/staff/" + staffId + "/qr/image")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn().getResponse().getContentAsByteArray();

        java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(adminQrPng));
        int w = img.getWidth();
        int h = img.getHeight();
        int[] pixels = img.getRGB(0, 0, w, h, null, 0, w);
        com.google.zxing.LuminanceSource source = new com.google.zxing.RGBLuminanceSource(w, h, pixels);
        com.google.zxing.BinaryBitmap bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(source));
        String decodedUrl = new com.google.zxing.qrcode.QRCodeReader().decode(bitmap).getText();
        assertThat(decodedUrl).endsWith("/donate?staff_qr=" + qrToken);

        // 4. Scoped QR resolution: ONLY Project A appears, NOT unassigned Project B
        mockMvc.perform(get("/public/collection/qr/" + qrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects.length()").value(1))
                .andExpect(jsonPath("$.projects[0].projectCode").value(projACode));

        // Attempting online donation with staff QR to unassigned Project B must fail (4xx)
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );
        mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "GENERAL_FUND",
                                "amount", 500.00,
                                "donorName", "Cross Project Test",
                                "donorEmail", "cross@example.org",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", projBCode
                        ))))
                .andExpect(status().is4xxClientError());

        // 5. SBI Direct Transfer / UPI Claim with Staff QR & Project Attribution
        String utr = "UTRWF" + System.nanoTime();
        String claimResp = mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1800.00),
                                Map.entry("donorName", "SBI Attributed Donor"),
                                Map.entry("donorEmail", "sbi@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", utr),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", qrToken),
                                Map.entry("collectionProjectCode", projACode)
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String claimRef = objectMapper.readTree(claimResp).path("claimReference").asString();

        // Duplicate UTR submission must be rejected (409)
        mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1800.00),
                                Map.entry("donorName", "SBI Attributed Donor"),
                                Map.entry("donorEmail", "sbi@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", utr),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", qrToken),
                                Map.entry("collectionProjectCode", projACode)
                        ))))
                .andExpect(status().is4xxClientError());

        // Pending claim must NOT be counted in verified totals yet
        mockMvc.perform(get("/admin/collection/projects/" + projAId + "/summary")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineVerifiedTotal").value(0))
                .andExpect(jsonPath("$.pendingOnlineClaimsTotal").value(1800.00));

        // Admin verifies SBI claim -> ledger posted & staff/project totals updated
        mockMvc.perform(post("/admin/manual-claims/" + claimRef + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "VERIFIED",
                                "bankStatementReference", "SBI-STMT-01",
                                "verificationNotes", "Matched in bank statement"
                        ))))
                .andExpect(status().isOk());

        // Duplicate verification of same SBI claim must fail (4xx)
        mockMvc.perform(post("/admin/manual-claims/" + claimRef + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "VERIFIED",
                                "bankStatementReference", "SBI-STMT-01"
                        ))))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(get("/admin/collection/projects/" + projAId + "/summary")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineVerifiedTotal").value(1800.00))
                .andExpect(jsonPath("$.pendingOnlineClaimsTotal").value(0));

        mockMvc.perform(get("/staff/dashboard").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.onlineVerifiedTotal").value(1800.00))
                .andExpect(jsonPath("$.directTransferClaims.length()").value(1));

        // 6. Staff-wise report, filtered ledger & unassign staff (history preserved)
        mockMvc.perform(get("/admin/collection/reports/staff")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(staffCode)));

        mockMvc.perform(get("/admin/collection/ledger?projectCode=" + projACode + "&staffCode=" + staffCode)
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/admin/collection/projects/" + projAId + "/unassign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNASSIGNED"));

        mockMvc.perform(get("/public/collection/qr/" + qrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects.length()").value(0));
    }

    @Test
    @DisplayName("Task 1: Duplicate UTR (same/different donor/staff/concurrent) & duplicate claim approval DB integrity")
    void duplicateUtrAndConcurrentClaimVerificationIntegrity() throws Exception {
        // Setup 2 staff and 2 active projects
        long ts = System.nanoTime();
        String s1Resp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "dup_staff1_" + ts,
                                "email", "dup_s1_" + ts + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Dup Staff One",
                                "designation", "Field Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode s1 = objectMapper.readTree(s1Resp);

        String s2Resp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "dup_staff2_" + ts,
                                "email", "dup_s2_" + ts + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Dup Staff Two",
                                "designation", "Field Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode s2 = objectMapper.readTree(s2Resp);

        String p1Resp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Dup Proj 1",
                                "fundingTarget", 50000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode p1 = objectMapper.readTree(p1Resp);

        String p2Resp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Dup Proj 2",
                                "fundingTarget", 50000.00,
                                "programmeCode", "GENERAL_FUND",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode p2 = objectMapper.readTree(p2Resp);

        mockMvc.perform(post("/admin/collection/projects/" + p1.path("id").asLong() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", s1.path("id").asLong()))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/collection/projects/" + p2.path("id").asLong() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", s2.path("id").asLong()))))
                .andExpect(status().isOk());

        String utr1 = "UTRDUP" + ts;
        String claim1Resp = mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1000.00),
                                Map.entry("donorName", "Donor Alpha"),
                                Map.entry("donorEmail", "alpha@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", utr1),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", s1.path("qrToken").asString()),
                                Map.entry("collectionProjectCode", p1.path("projectCode").asString())
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String claim1Ref = objectMapper.readTree(claim1Resp).path("claimReference").asString();

        assertThat(manualClaimRepository.count()).isEqualTo(1L);
        assertThat(donationRepository.count()).isEqualTo(1L);

        // 1a. Same donor, same UTR -> rejected, DB untouched
        mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1000.00),
                                Map.entry("donorName", "Donor Alpha"),
                                Map.entry("donorEmail", "alpha@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", utr1),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", s1.path("qrToken").asString()),
                                Map.entry("collectionProjectCode", p1.path("projectCode").asString())
                        ))))
                .andExpect(status().is4xxClientError());
        assertThat(manualClaimRepository.count()).isEqualTo(1L);
        assertThat(donationRepository.count()).isEqualTo(1L);

        // 1b. Different donor, same UTR -> rejected, DB untouched
        mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1000.00),
                                Map.entry("donorName", "Donor Beta"),
                                Map.entry("donorEmail", "beta@example.org"),
                                Map.entry("donorPhone", "9123456780"),
                                Map.entry("utrReference", utr1),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", s1.path("qrToken").asString()),
                                Map.entry("collectionProjectCode", p1.path("projectCode").asString())
                        ))))
                .andExpect(status().is4xxClientError());
        assertThat(manualClaimRepository.count()).isEqualTo(1L);
        assertThat(donationRepository.count()).isEqualTo(1L);

        // 1c. Different staff & project, same UTR -> rejected, DB untouched
        mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "GENERAL_FUND"),
                                Map.entry("amount", 1000.00),
                                Map.entry("donorName", "Donor Gamma"),
                                Map.entry("donorEmail", "gamma@example.org"),
                                Map.entry("donorPhone", "9988776655"),
                                Map.entry("utrReference", utr1),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", s2.path("qrToken").asString()),
                                Map.entry("collectionProjectCode", p2.path("projectCode").asString())
                        ))))
                .andExpect(status().is4xxClientError());
        assertThat(manualClaimRepository.count()).isEqualTo(1L);
        assertThat(donationRepository.count()).isEqualTo(1L);

        // 1d. Two simultaneous requests with the same fresh UTR -> only 1 persists
        String utrRace = "UTRRACE" + ts;
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            tasks.add(() -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/public/donations/sbi/submit-utr")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.ofEntries(
                                        Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                        Map.entry("amount", 750.00),
                                        Map.entry("donorName", "Race Donor " + idx),
                                        Map.entry("donorEmail", "race" + idx + "@example.org"),
                                        Map.entry("donorPhone", "900000000" + idx),
                                        Map.entry("utrReference", utrRace),
                                        Map.entry("transferDate", LocalDate.now().toString()),
                                        Map.entry("staffQrToken", s1.path("qrToken").asString()),
                                        Map.entry("collectionProjectCode", p1.path("projectCode").asString())
                                ))))
                        .andReturn().getResponse().getStatus();
            });
        }
        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> t : tasks) futures.add(pool.submit(t));
        ready.await();
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : futures) statuses.add(f.get());
        pool.shutdown();

        assertThat(statuses.stream().filter(st -> st == 201).count()).isEqualTo(1L);
        assertThat(statuses.stream().filter(st -> st >= 400 && st < 500).count()).isEqualTo(1L);
        long raceDbCount = manualClaimRepository.findAll().stream()
                .filter(c -> utrRace.equalsIgnoreCase(c.getUtrNormalized()))
                .count();
        assertThat(raceDbCount).isEqualTo(1L);
        assertThat(manualClaimRepository.count()).isEqualTo(2L);

        // 1e. Repeated manual-claim approval attempts -> only 1 ledger entry created
        mockMvc.perform(post("/admin/manual-claims/" + claim1Ref + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "VERIFIED",
                                "bankStatementReference", "SBI-RACE-01"
                        ))))
                .andExpect(status().isOk());

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/admin/manual-claims/" + claim1Ref + "/review")
                            .header("Authorization", "Bearer " + financeToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "decision", "VERIFIED",
                                    "bankStatementReference", "SBI-RACE-01"
                            ))))
                    .andExpect(status().is4xxClientError());
        }

        long verifiedLedgerCount = ledgerRepository.findAll().stream()
                .filter(e -> "ONLINE_DONATION_VERIFIED".equals(e.getEventType()))
                .count();
        assertThat(verifiedLedgerCount).isEqualTo(1L);
    }

    @Test
    @DisplayName("Task 3: Full financial reconciliation across Org, Project, Staff, Ledger & CSV export")
    void fullFinancialCalculationReconciliationAcrossAllViews() throws Exception {
        long ts = System.nanoTime();
        String staffUser = "recon_staff_" + ts;
        String staffResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", staffUser,
                                "email", staffUser + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Recon Staff",
                                "designation", "Field Coordinator"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode staffJson = objectMapper.readTree(staffResp);
        long staffId = staffJson.path("id").asLong();
        String staffCode = staffJson.path("staffCode").asString();
        String qrToken = staffJson.path("qrToken").asString();
        String staffToken = jwtTokenProvider.generateAccessToken(staffUser, Role.ROLE_COLLECTION_STAFF.name());

        String projResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Recon Project " + ts,
                                "fundingTarget", 100000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode projJson = objectMapper.readTree(projResp);
        long projId = projJson.path("id").asLong();
        String projCode = projJson.path("projectCode").asString();

        mockMvc.perform(post("/admin/collection/projects/" + projId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // Mock Cashfree gateway
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );
        when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
            Donation d = inv.getArgument(0);
            return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                    "CASHFREE", d.getDonationReference(), null, null, null, null,
                    java.time.Instant.now().plusSeconds(900), "cf_" + d.getDonationReference(), "sess_" + d.getDonationReference(), "sandbox"
            );
        });

        // 1. Verified Cashfree 5000 + Partial Refund 1200 -> net 3800
        String o1Resp = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 5000.00,
                                "donorName", "CF Partial",
                                "donorEmail", "cfp@example.org",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", projCode
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String o1 = objectMapper.readTree(o1Resp).path("orderId").asString();
        String cfPay1 = "cf_pay_1_" + ts;
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(org.mockito.ArgumentMatchers.eq(o1), any(), anyString())).thenReturn(
                new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        o1, "cf_" + o1, "PAID", new BigDecimal("5000.00"), "INR",
                        cfPay1, "SUCCESS", new BigDecimal("5000.00"), "INR",
                        "upi", "UTR_CF1", null, "SUCCESSFUL"
                )
        );
        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", o1))))
                .andExpect(status().isOk());

        when(cashfreeGatewayService.verifyWebhookSignature(any(), any(), any())).thenReturn(true);
        mockMvc.perform(post("/webhooks/payments/cashfree")
                        .header("x-webhook-timestamp", "1700000000")
                        .header("x-webhook-signature", "valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "REFUND_STATUS_WEBHOOK",
                                  "data": {
                                    "order": { "order_id": "%s" },
                                    "refund": { "cf_refund_id": "cf_ref_p_%s", "cf_payment_id": "%s", "refund_amount": 1200.00, "refund_status": "SUCCESS" }
                                  }
                                }
                                """.formatted(o1, ts, cfPay1)))
                .andExpect(status().isOk());

        // 2. Verified Cashfree 2000 + Full Refund 2000 -> net 0
        String o2Resp = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 2000.00,
                                "donorName", "CF Full",
                                "donorEmail", "cff@example.org",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", projCode
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String o2 = objectMapper.readTree(o2Resp).path("orderId").asString();
        String cfPay2 = "cf_pay_2_" + ts;
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(org.mockito.ArgumentMatchers.eq(o2), any(), anyString())).thenReturn(
                new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        o2, "cf_" + o2, "PAID", new BigDecimal("2000.00"), "INR",
                        cfPay2, "SUCCESS", new BigDecimal("2000.00"), "INR",
                        "upi", "UTR_CF2", null, "SUCCESSFUL"
                )
        );
        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", o2))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/webhooks/payments/cashfree")
                        .header("x-webhook-timestamp", "1700000000")
                        .header("x-webhook-signature", "valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "REFUND_STATUS_WEBHOOK",
                                  "data": {
                                    "order": { "order_id": "%s" },
                                    "refund": { "cf_refund_id": "cf_ref_f_%s", "cf_payment_id": "%s", "refund_amount": 2000.00, "refund_status": "SUCCESS" }
                                  }
                                }
                                """.formatted(o2, ts, cfPay2)))
                .andExpect(status().isOk());

        // 3. Verified SBI claim 1800, Pending SBI claim 900, Rejected SBI claim 600
        String sbiV = mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 1800.00),
                                Map.entry("donorName", "SBI Verified"),
                                Map.entry("donorEmail", "sbiv@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", "UTR_V_" + ts),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", qrToken),
                                Map.entry("collectionProjectCode", projCode)
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String claimVRef = objectMapper.readTree(sbiV).path("claimReference").asString();
        mockMvc.perform(post("/admin/manual-claims/" + claimVRef + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"VERIFIED\",\"bankStatementReference\":\"STMT-V\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 900.00),
                                Map.entry("donorName", "SBI Pending"),
                                Map.entry("donorEmail", "sbip@example.org"),
                                Map.entry("donorPhone", "9876543211"),
                                Map.entry("utrReference", "UTR_P_" + ts),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", qrToken),
                                Map.entry("collectionProjectCode", projCode)
                        ))))
                .andExpect(status().isCreated());

        String sbiR = mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 600.00),
                                Map.entry("donorName", "SBI Rejected"),
                                Map.entry("donorEmail", "sbir@example.org"),
                                Map.entry("donorPhone", "9876543212"),
                                Map.entry("utrReference", "UTR_R_" + ts),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", qrToken),
                                Map.entry("collectionProjectCode", projCode)
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String claimRRef = objectMapper.readTree(sbiR).path("claimReference").asString();
        mockMvc.perform(post("/admin/manual-claims/" + claimRRef + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\",\"verificationNotes\":\"Not found\"}"))
                .andExpect(status().isOk());

        // 4. Verified Cash 1500 (via handover) + Pending Cash 400
        String c1Resp = mockMvc.perform(post("/staff/cash-collections")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projId,
                                "donorName", "Cash Verified",
                                "amount", 1500.00
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long c1Id = objectMapper.readTree(c1Resp).path("id").asLong();

        mockMvc.perform(post("/staff/cash-collections")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projId,
                                "donorName", "Cash Pending",
                                "amount", 400.00
                        ))))
                .andExpect(status().isCreated());

        String hResp = mockMvc.perform(post("/staff/handovers")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cashCollectionIds", List.of(c1Id)))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long hId = objectMapper.readTree(hResp).path("id").asLong();

        mockMvc.perform(post("/admin/collection/handovers/" + hId + "/receive")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receivedAmount\":1500.00}"))
                .andExpect(status().isOk());

        // 5. Bank deposit 1500 + Reconcile
        String dResp = mockMvc.perform(post("/admin/collection/deposits")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projId,
                                "handoverId", hId,
                                "amount", 1500.00,
                                "bankAccountLabel", "SBI Balangir Main",
                                "bankReference", "SBI-DEP-" + ts
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long dId = objectMapper.readTree(dResp).path("id").asLong();
        mockMvc.perform(post("/admin/collection/deposits/" + dId + "/reconcile")
                        .header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk());

        // 6. Approved expense 750
        String eResp = mockMvc.perform(post("/admin/collection/expenses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projId,
                                "category", "OPERATIONS",
                                "description", "Recon Expense",
                                "amount", 750.00
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long eId = objectMapper.readTree(eResp).path("id").asLong();
        mockMvc.perform(post("/admin/collection/expenses/" + eId + "/decision")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"paymentReference\":\"NEFT-RECON-1\"}"))
                .andExpect(status().isOk());

        // Reconcile Organisation Summary
        mockMvc.perform(get("/admin/collection/summary").header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineVerifiedTotal").value(5600.00))
                .andExpect(jsonPath("$.refundsTotal").value(3200.00))
                .andExpect(jsonPath("$.pendingOnlineClaimsTotal").value(900.00))
                .andExpect(jsonPath("$.cashVerifiedTotal").value(1500.00))
                .andExpect(jsonPath("$.cashRecordedPendingTotal").value(400.00))
                .andExpect(jsonPath("$.totalVerifiedDonations").value(7100.00))
                .andExpect(jsonPath("$.physicallyReceivedCashTotal").value(1500.00))
                .andExpect(jsonPath("$.cashBankDepositedTotal").value(1500.00))
                .andExpect(jsonPath("$.cashBankReconciledTotal").value(1500.00))
                .andExpect(jsonPath("$.approvedExpensesTotal").value(750.00))
                .andExpect(jsonPath("$.availableNetBalance").value(6350.00));

        // Reconcile Project Summary
        mockMvc.perform(get("/admin/collection/projects/" + projId + "/summary").header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineVerifiedTotal").value(5600.00))
                .andExpect(jsonPath("$.refundsTotal").value(3200.00))
                .andExpect(jsonPath("$.pendingOnlineClaimsTotal").value(900.00))
                .andExpect(jsonPath("$.cashVerifiedTotal").value(1500.00))
                .andExpect(jsonPath("$.cashPendingVerificationTotal").value(400.00))
                .andExpect(jsonPath("$.totalVerifiedDonations").value(7100.00))
                .andExpect(jsonPath("$.bankDepositedTotal").value(1500.00))
                .andExpect(jsonPath("$.bankReconciledTotal").value(1500.00))
                .andExpect(jsonPath("$.approvedExpensesTotal").value(750.00))
                .andExpect(jsonPath("$.availableProjectBalance").value(6350.00));

        // Reconcile Staff Summary
        String staffRepStr = mockMvc.perform(get("/admin/collection/reports/staff").header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode staffRepArr = objectMapper.readTree(staffRepStr);
        assertThat(staffRepArr.size()).isEqualTo(1);
        JsonNode stRow = staffRepArr.get(0);
        assertThat(stRow.path("staffCode").asString()).isEqualTo(staffCode);
        assertThat(new BigDecimal(stRow.path("onlineVerifiedTotal").asString())).isEqualByComparingTo("5600.00");
        assertThat(new BigDecimal(stRow.path("cashVerifiedTotal").asString())).isEqualByComparingTo("1500.00");
        assertThat(new BigDecimal(stRow.path("verifiedTotal").asString())).isEqualByComparingTo("7100.00");
        assertThat(new BigDecimal(stRow.path("pendingTotal").asString())).isEqualByComparingTo("1300.00");
        assertThat(new BigDecimal(stRow.path("rejectedTotal").asString())).isEqualByComparingTo("600.00");

        // Reconcile Ledger & CSV Export (each event counted exactly once)
        String ledgerStr = mockMvc.perform(get("/admin/collection/ledger").header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode ledgerArr = objectMapper.readTree(ledgerStr);
        // Expected events: 3 ONLINE_DONATION_VERIFIED (CF1, CF2, SBI-V), 2 ONLINE_DONATION_REFUNDED,
        // 1 CASH_COLLECTION_VERIFIED, 1 BANK_DEPOSIT_RECORDED, 1 BANK_DEPOSIT_RECONCILED, 1 EXPENSE_APPROVED = 9
        assertThat(ledgerArr.size()).isEqualTo(9);

        String csv = mockMvc.perform(get("/admin/collection/reports/ledger.csv").header("Authorization", "Bearer " + financeToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String[] csvLines = csv.trim().split("\\r?\\n");
        assertThat(csvLines.length).isEqualTo(10); // header + 9 ledger rows
    }

    @Test
    @DisplayName("Phase 2-5 & 11: Staff expenses lifecycle, attachments, immutability, payment & security")
    void staffExpensesLifecycleAttachmentsSecurityAndPaidLedger() throws Exception {
        long ts = System.nanoTime();
        String s1Resp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "exp_s1_" + ts,
                                "email", "exp_s1_" + ts + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Expense Staff 1",
                                "designation", "Field Coordinator"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode s1 = objectMapper.readTree(s1Resp);
        String s1Token = jwtTokenProvider.generateAccessToken("exp_s1_" + ts, Role.ROLE_COLLECTION_STAFF.name());

        String s2Resp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "exp_s2_" + ts,
                                "email", "exp_s2_" + ts + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Expense Staff 2",
                                "designation", "Collection Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String s2Token = jwtTokenProvider.generateAccessToken("exp_s2_" + ts, Role.ROLE_COLLECTION_STAFF.name());

        String p1Resp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Expense Project " + ts,
                                "fundingTarget", 50000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long p1Id = objectMapper.readTree(p1Resp).path("id").asLong();
        String p1Code = objectMapper.readTree(p1Resp).path("projectCode").asString();

        // Assign s1 only
        mockMvc.perform(post("/admin/collection/projects/" + p1Id + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", s1.path("id").asLong()))))
                .andExpect(status().isOk());

        // Seed project balance via verified SBI claim (5000.00)
        String utr = "UTREXP" + ts;
        String claimResp = mockMvc.perform(post("/public/donations/sbi/submit-utr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("programmeCode", "EDUCATION_LEARNING"),
                                Map.entry("amount", 5000.00),
                                Map.entry("donorName", "Fund Donor"),
                                Map.entry("donorEmail", "fund@example.org"),
                                Map.entry("donorPhone", "9876543210"),
                                Map.entry("utrReference", utr),
                                Map.entry("transferDate", LocalDate.now().toString()),
                                Map.entry("staffQrToken", s1.path("qrToken").asString()),
                                Map.entry("collectionProjectCode", p1Code)
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String claimRef = objectMapper.readTree(claimResp).path("claimReference").asString();
        mockMvc.perform(post("/admin/manual-claims/" + claimRef + "/review")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"VERIFIED\",\"bankStatementReference\":\"STMT-EXP-1\"}"))
                .andExpect(status().isOk());

        // Security: s2 (unassigned) cannot submit expense for p1
        mockMvc.perform(post("/staff/expenses")
                        .header("Authorization", "Bearer " + s2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", p1Id,
                                "category", "Transportation",
                                "description", "Unauthorized attempt",
                                "amount", 200.00
                        ))))
                .andExpect(status().isForbidden());

        // s1 saves DRAFT expense
        String draftResp = mockMvc.perform(post("/staff/expenses")
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", p1Id,
                                "title", "Field Auto Travel",
                                "category", "Transportation",
                                "description", "Travel to village school",
                                "amount", 450.00,
                                "submitImmediately", false
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.expenseReference").value(org.hamcrest.Matchers.startsWith("MECT-EXP-")))
                .andReturn().getResponse().getContentAsString();
        long expId = objectMapper.readTree(draftResp).path("id").asLong();

        // s1 edits DRAFT and submits (PENDING_APPROVAL)
        mockMvc.perform(put("/staff/expenses/" + expId)
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", p1Id,
                                "title", "Field Auto Travel Updated",
                                "category", "Transportation",
                                "description", "Travel to village school (updated)",
                                "amount", 500.00,
                                "submitImmediately", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        // Submitted expense is immutable (s1 cannot edit PENDING_APPROVAL)
        mockMvc.perform(put("/staff/expenses/" + expId)
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", p1Id,
                                "category", "Transportation",
                                "description", "Silent tamper",
                                "amount", 999.00
                        ))))
                .andExpect(status().isConflict());

        // Attachment upload: reject executable, accept PNG, block s2 download
        org.springframework.mock.web.MockMultipartFile badFile = new org.springframework.mock.web.MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/staff/expenses/" + expId + "/attachments").file(badFile)
                        .header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isBadRequest());

        org.springframework.mock.web.MockMultipartFile goodFile = new org.springframework.mock.web.MockMultipartFile(
                "file", "receipt.png", "image/png", new byte[]{(byte) 137, 80, 78, 71});
        String attResp = mockMvc.perform(multipart("/staff/expenses/" + expId + "/attachments").file(goodFile)
                        .header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long attId = objectMapper.readTree(attResp).path("id").asLong();

        mockMvc.perform(get("/staff/expenses/" + expId + "/attachments/" + attId)
                        .header("Authorization", "Bearer " + s2Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/expenses/" + expId + "/attachments/" + attId)
                        .header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isOk());

        // Clarification -> Staff revises -> Finance approves -> Finance marks PAID
        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/clarify")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clarificationNotes\":\"Please specify route\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEEDS_INFORMATION"));

        mockMvc.perform(put("/staff/expenses/" + expId)
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", p1Id,
                                "category", "Transportation",
                                "description", "Balangir to Patnagarh school visit",
                                "amount", 500.00,
                                "submitImmediately", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        // s1 cannot approve own expense
        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/decision")
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/decision")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/pay")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentReference\":\"NEFT-REIMB-2027\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        // Duplicate payment prevented
        mockMvc.perform(post("/admin/collection/expenses/" + expId + "/pay")
                        .header("Authorization", "Bearer " + financeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentReference\":\"NEFT-DUP\"}"))
                .andExpect(status().isConflict());

        // Ledger has both EXPENSE_APPROVED and EXPENSE_PAID once
        long paidLedger = ledgerRepository.findAll().stream()
                .filter(l -> "EXPENSE_PAID".equals(l.getEventType()))
                .count();
        assertThat(paidLedger).isEqualTo(1L);

        // Staff dashboard shows distinct approved & paid amounts
        mockMvc.perform(get("/staff/dashboard").header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expenseSummary.totalApprovedAmount").value(500.00))
                .andExpect(jsonPath("$.expenseSummary.totalPaidAmount").value(500.00));
    }

    @Test
    @DisplayName("Phase 6-8: Designations, staff profile audit, role separation, tasks & notifications")
    void designationsStaffProfileAuditTasksAndNotifications() throws Exception {
        long ts = System.nanoTime();
        String s1Resp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "wf_s1_" + ts,
                                "email", "wf_s1_" + ts + "@mect.org.in",
                                "password", "StaffPass#2026",
                                "fullName", "Workforce Staff 1",
                                "designation", "Field Coordinator"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long s1Id = objectMapper.readTree(s1Resp).path("id").asLong();
        String s1Token = jwtTokenProvider.generateAccessToken("wf_s1_" + ts, Role.ROLE_COLLECTION_STAFF.name());

        // Create & edit designation
        String desResp = mockMvc.perform(post("/admin/collection/designations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Rural Outreach Lead " + ts,
                                "description", "Leads outreach"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long desId = objectMapper.readTree(desResp).path("id").asLong();

        // Update staff profile & designation -> role MUST stay ROLE_COLLECTION_STAFF
        mockMvc.perform(put("/admin/collection/staff/" + s1Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Workforce Staff Updated",
                                "designationId", desId,
                                "branchName", "Patnagarh",
                                "reason", "Annual review"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_COLLECTION_STAFF"))
                .andExpect(jsonPath("$.designation").value("Rural Outreach Lead " + ts));

        mockMvc.perform(get("/admin/collection/staff/" + s1Id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auditHistory.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        // Create project, assign staff, create task, update progress, complete review
        String pResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Task Project " + ts,
                                "fundingTarget", 30000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pId = objectMapper.readTree(pResp).path("id").asLong();

        mockMvc.perform(post("/admin/collection/projects/" + pId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", s1Id))))
                .andExpect(status().isOk());

        String tResp = mockMvc.perform(post("/admin/collection/tasks")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", pId,
                                "staffId", s1Id,
                                "title", "Distribute notebooks",
                                "priority", "HIGH"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NOT_STARTED"))
                .andReturn().getResponse().getContentAsString();
        long taskId = objectMapper.readTree(tResp).path("id").asLong();

        // Staff cannot mark COMPLETED directly (403)
        mockMvc.perform(patch("/staff/tasks/" + taskId)
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());

        // Staff submits for review -> Admin completes
        mockMvc.perform(patch("/staff/tasks/" + taskId)
                        .header("Authorization", "Bearer " + s1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUBMITTED_FOR_REVIEW\",\"completionNotes\":\"Delivered 120 kits\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED_FOR_REVIEW"));

        mockMvc.perform(patch("/admin/collection/tasks/" + taskId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"notes\":\"Verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Notifications received by s1
        mockMvc.perform(get("/staff/notifications").header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    @Test
    @DisplayName("Cashfree QR attribution survives create-order -> verify -> ledger donationReference filter & CSV export")
    void cashfreeQrAttributionEndToEndAndLedgerDonationReferenceFilterAndCsv() throws Exception {
        long ts = System.currentTimeMillis();
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );

        // Register staff and create 2 active public projects
        String sResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "cfstaff" + ts,
                                "email", "cfstaff" + ts + "@mect.org.in",
                                "password", "StaffPass@123",
                                "fullName", "Cashfree Attribution Staff",
                                "designation", "Field Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long staffId = objectMapper.readTree(sResp).path("id").asLong();
        String staffCode = objectMapper.readTree(sResp).path("staffCode").asText();
        String qrToken = objectMapper.readTree(sResp).path("qrToken").asText();

        String p1Resp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "CF Project One " + ts,
                                "fundingTarget", 50000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long p1Id = objectMapper.readTree(p1Resp).path("id").asLong();
        String p1Code = objectMapper.readTree(p1Resp).path("projectCode").asText();

        String p2Resp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "CF Project Two " + ts,
                                "fundingTarget", 50000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long p2Id = objectMapper.readTree(p2Resp).path("id").asLong();
        String p2Code = objectMapper.readTree(p2Resp).path("projectCode").asText();

        // Assign only p1 first; p2 is unassigned
        mockMvc.perform(post("/admin/collection/projects/" + p1Id + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // Invalid QR rejected
        mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "GENERAL_FUND",
                                "amount", 500,
                                "donorName", "Test Donor",
                                "donorEmail", "donor" + ts + "@example.com",
                                "donorPhone", "9876543210",
                                "staffQrToken", "INVALID-QR-TOKEN-" + ts,
                                "collectionProjectCode", p1Code
                        ))))
                .andExpect(status().is4xxClientError());

        // Unassigned project p2 rejected for this staff QR
        mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "GENERAL_FUND",
                                "amount", 500,
                                "donorName", "Test Donor",
                                "donorEmail", "donor" + ts + "@example.com",
                                "donorPhone", "9876543210",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", p2Code
                        ))))
                .andExpect(status().is4xxClientError());

        // Assign p2 as well -> missing project selection rejected (multi-project ambiguity)
        mockMvc.perform(post("/admin/collection/projects/" + p2Id + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "GENERAL_FUND",
                                "amount", 500,
                                "donorName", "Test Donor",
                                "donorEmail", "donor" + ts + "@example.com",
                                "donorPhone", "9876543210",
                                "staffQrToken", qrToken
                        ))))
                .andExpect(status().is4xxClientError());

        // Valid Cashfree order creation with qrToken + p1Code
        when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
            Donation d = inv.getArgument(0);
            return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                    "CASHFREE", d.getDonationReference(), null, null, null, null,
                    java.time.Instant.now().plusSeconds(900), "cf_ord_" + ts, "sess_" + ts, "sandbox"
            );
        });

        String createResp = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 750,
                                "donorName", "QR Cashfree Donor",
                                "donorEmail", "cfdonor" + ts + "@example.com",
                                "donorPhone", "9876543211",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", p1Code
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String donationRef = objectMapper.readTree(createResp).path("donationReference").asText();
        String orderId = objectMapper.readTree(createResp).path("orderId").asText();

        // Simulate Cashfree gateway verification (and duplicate repeat call)
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(anyString(), any(), anyString()))
                .thenReturn(new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        orderId, "cf_ord_" + ts, "PAID", new BigDecimal("750.00"), "INR",
                        "cf_pay_" + ts, "SUCCESS", new BigDecimal("750.00"), "INR",
                        "upi", "UTR" + ts, null, "SUCCESSFUL"));

        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", orderId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"))
                .andExpect(jsonPath("$.donationReference").value(donationRef));

        // Repeat verify -> idempotent (no duplicate ledger row)
        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", orderId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"));

        Donation persisted = donationRepository.findByDonationReference(donationRef).orElseThrow();
        assertThat(persisted.getStaff()).isNotNull();
        assertThat(persisted.getStaff().getId()).isEqualTo(staffId);
        assertThat(persisted.getCollectionProject()).isNotNull();
        assertThat(persisted.getCollectionProject().getId()).isEqualTo(p1Id);

        // Admin ledger JSON filter by donationReference
        String ledgerJson = mockMvc.perform(get("/admin/collection/ledger")
                        .param("donationReference", donationRef)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].donationReference").value(donationRef))
                .andExpect(jsonPath("$[0].staffId").value(staffId))
                .andExpect(jsonPath("$[0].staffCode").value(staffCode))
                .andExpect(jsonPath("$[0].staffName").value("Cashfree Attribution Staff"))
                .andExpect(jsonPath("$[0].projectCode").value(p1Code))
                .andExpect(jsonPath("$[0].projectName").value("CF Project One " + ts))
                .andReturn().getResponse().getContentAsString();
        assertThat(ledgerJson).contains("ONLINE_DONATION_VERIFIED");

        // Admin CSV export filter by donationReference includes full attribution columns
        String csv = mockMvc.perform(get("/admin/collection/reports/ledger.csv")
                        .param("donationReference", donationRef)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(csv).contains("EntryReference,EventType,DonationReference,Amount,Currency,SourceAccount,DestinationAccount,ProjectCode,ProjectName,StaffId,StaffCode,StaffName,PayerUpiId,BankReference,Actor,CreatedAt,Notes");
        assertThat(csv).contains(donationRef);
        assertThat(csv).contains(staffCode);
        assertThat(csv).contains("Cashfree Attribution Staff");
        assertThat(csv).contains(p1Code);
        assertThat(csv).contains("CF Project One " + ts);
    }

    @Test
    @DisplayName("Historical reconciliation dry-run, explicit evidence execution, idempotency, and RBAC")
    void historicalReconciliationDryRunExecuteAndRbac() throws Exception {
        long ts = System.currentTimeMillis();
        String sResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "hstaff" + ts,
                                "email", "hstaff" + ts + "@mect.org.in",
                                "password", "StaffPass@123",
                                "fullName", "History Staff",
                                "designation", "Coordinator"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String staffCode = objectMapper.readTree(sResp).path("staffCode").asText();

        String sToken = jwtTokenProvider.generateAccessToken("hstaff" + ts, Role.ROLE_COLLECTION_STAFF.name());

        // Staff cannot access reconciliation endpoints (403)
        mockMvc.perform(get("/admin/collection/reconciliation/dry-run")
                        .header("Authorization", "Bearer " + sToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/collection/reconciliation/execute")
                        .header("Authorization", "Bearer " + sToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"createMissingLedgerEntries\":false,\"items\":[]}"))
                .andExpect(status().isForbidden());

        String pResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "History Project " + ts,
                                "fundingTarget", 10000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String projectCode = objectMapper.readTree(pResp).path("projectCode").asText();

        // Dry-run succeeds for admin
        mockMvc.perform(get("/admin/collection/reconciliation/dry-run")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSuccessfulDonations").isNumber());

        // Create a synthetic historical SUCCESSFUL donation with null attribution & missing ledger
        Donation d = new Donation();
        d.setDonationReference("MECT-DON-HIST-" + ts);
        d.setProgramme(donationRepository.findAll().stream().findFirst()
                .map(Donation::getProgramme).orElse(null));
        if (d.getProgramme() == null) {
            when(cashfreeGatewayService.isConfigured()).thenReturn(true);
            when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                    new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
            );
            when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
                Donation arg = inv.getArgument(0);
                return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                        "CASHFREE", arg.getDonationReference(), null, null, null, null,
                        java.time.Instant.now().plusSeconds(900), "cf_h_" + ts, "sess_h_" + ts, "sandbox"
                );
            });
            String cResp = mockMvc.perform(post("/payments/cashfree/create-order")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "programmeCode", "EDUCATION_LEARNING",
                                    "amount", 250,
                                    "donorName", "Seed Programme Donor",
                                    "donorEmail", "seedprog" + ts + "@example.com",
                                    "donorPhone", "9876500000"
                            ))))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            String seedRef = objectMapper.readTree(cResp).path("donationReference").asText();
            d.setProgramme(donationRepository.findByDonationReference(seedRef).orElseThrow().getProgramme());
        }
        d.setAmount(new BigDecimal("400.00"));
        d.setCurrency("INR");
        d.setFrequency("ONE_TIME");
        d.setDonorName("Historical Donor");
        d.setPaymentMethod("GATEWAY_CHECKOUT");
        d.setStatus("SUCCESSFUL");
        d = donationRepository.save(d);

        // Execute explicit reconciliation -> attributes staff/project + creates ledger entry
        String execPayload = objectMapper.writeValueAsString(Map.of(
                "createMissingLedgerEntries", false,
                "items", List.of(Map.of(
                        "donationReference", d.getDonationReference(),
                        "staffCode", staffCode,
                        "projectCode", projectCode,
                        "evidenceSource", "BANK_QR_STATEMENT",
                        "evidenceReference", "STMT-" + ts,
                        "reason", "Verified against bank QR settlement report"
                ))
        ));
        mockMvc.perform(post("/admin/collection/reconciliation/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(execPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedCount").value(1))
                .andExpect(jsonPath("$.ledgerCreatedCount").value(1));

        // Repeat same reconciliation -> idempotent skip
        mockMvc.perform(post("/admin/collection/reconciliation/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(execPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedCount").value(0))
                .andExpect(jsonPath("$.skippedCount").value(1));

        assertThat(historicalReconciliationRepository
                .findByDonationReferenceOrderByReconciledAtDesc(d.getDonationReference())).hasSize(1);
        mockMvc.perform(get("/admin/collection/ledger")
                        .param("donationReference", d.getDonationReference())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].staffCode").value(staffCode))
                .andExpect(jsonPath("$[0].projectCode").value(projectCode));
    }

    @Test
    @DisplayName("Payer UPI ID capture (exact/masked/missing), admin-only payment intelligence search/CSV, and RBAC")
    void payerUpiCaptureAndAdminPaymentIntelligenceRbac() throws Exception {
        long ts = System.currentTimeMillis();
        when(cashfreeGatewayService.isConfigured()).thenReturn(true);
        when(cashfreeGatewayService.getGatewayStatus()).thenReturn(
                new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.GatewayStatus("CASHFREE", true, true, false, "SANDBOX")
        );
        when(cashfreeGatewayService.createDynamicQrOrder(any(), any())).thenAnswer(inv -> {
            Donation arg = inv.getArgument(0);
            return new org.mahavirtrust.backend.service.payment.PaymentGatewayProvider.InitiatedPayment(
                    "CASHFREE", arg.getDonationReference(), null, null, null, null,
                    java.time.Instant.now().plusSeconds(900), "cf_upi_" + ts, "sess_upi_" + ts, "sandbox"
            );
        });

        // Create staff + active public project
        String sResp = mockMvc.perform(post("/admin/collection/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "upistaff" + ts,
                                "email", "upistaff" + ts + "@mect.org.in",
                                "password", "StaffPass@123",
                                "fullName", "UPI Test Staff",
                                "designation", "Field Officer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String staffCode = objectMapper.readTree(sResp).path("staffCode").asText();
        String qrToken = objectMapper.readTree(sResp).path("qrToken").asText();
        long staffId = objectMapper.readTree(sResp).path("id").asLong();
        String staffJwt = jwtTokenProvider.generateAccessToken("upistaff" + ts, Role.ROLE_COLLECTION_STAFF.name());

        String pResp = mockMvc.perform(post("/admin/collection/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "UPI Intel Project " + ts,
                                "fundingTarget", 25000.00,
                                "programmeCode", "EDUCATION_LEARNING",
                                "status", "ACTIVE",
                                "publicVisible", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pId = objectMapper.readTree(pResp).path("id").asLong();
        String pCode = objectMapper.readTree(pResp).path("projectCode").asText();

        mockMvc.perform(post("/admin/collection/projects/" + pId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffId", staffId))))
                .andExpect(status().isOk());

        // 1. UPI transaction with exact payer UPI ID
        String c1 = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 501,
                                "donorName", "UPI Payer One",
                                "donorEmail", "upi1_" + ts + "@example.com",
                                "donorPhone", "9876543210",
                                "staffQrToken", qrToken,
                                "collectionProjectCode", pCode
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String ref1 = objectMapper.readTree(c1).path("donationReference").asText();
        String ord1 = objectMapper.readTree(c1).path("orderId").asText();

        String payerVpa = "donor" + ts + "@okicici";
        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(org.mockito.ArgumentMatchers.eq(ord1), any(), anyString()))
                .thenReturn(new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        ord1, "cf_ord1_" + ts, "PAID", new BigDecimal("501.00"), "INR",
                        "cf_pay1_" + ts, "SUCCESS", new BigDecimal("501.00"), "INR",
                        "upi", "UTR1_" + ts, null, "SUCCESSFUL",
                        payerVpa, "UPI", "collect", java.time.Instant.now()));

        String verifyPublicResp = mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", ord1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"))
                .andReturn().getResponse().getContentAsString();
        // Public verification response MUST NOT expose payerUpiId
        assertThat(verifyPublicResp).doesNotContain(payerVpa);

        // 2. Card / missing-UPI transaction still succeeds with null payerUpiId
        String c2 = mockMvc.perform(post("/payments/cashfree/create-order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "programmeCode", "EDUCATION_LEARNING",
                                "amount", 300,
                                "donorName", "Card Payer Two",
                                "donorEmail", "card2_" + ts + "@example.com",
                                "donorPhone", "9876543212"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String ref2 = objectMapper.readTree(c2).path("donationReference").asText();
        String ord2 = objectMapper.readTree(c2).path("orderId").asText();

        when(cashfreeGatewayService.fetchAndNormalizeOrderStatus(org.mockito.ArgumentMatchers.eq(ord2), any(), anyString()))
                .thenReturn(new CashfreePaymentGatewayService.CashfreeVerifiedOrder(
                        ord2, "cf_ord2_" + ts, "PAID", new BigDecimal("300.00"), "INR",
                        "cf_pay2_" + ts, "SUCCESS", new BigDecimal("300.00"), "INR",
                        "credit_card", "BANK2_" + ts, null, "SUCCESSFUL",
                        null, "CARD", null, java.time.Instant.now()));

        mockMvc.perform(post("/payments/cashfree/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", ord2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESSFUL"));

        // 3. RBAC: Staff CANNOT view admin payment intelligence endpoints (403)
        mockMvc.perform(get("/admin/collection/payment-intelligence")
                        .header("Authorization", "Bearer " + staffJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/collection/payment-intelligence/" + ref1)
                        .header("Authorization", "Bearer " + staffJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/collection/reports/payment-intelligence.csv")
                        .header("Authorization", "Bearer " + staffJwt))
                .andExpect(status().isForbidden());

        // 4. Admin search by payerUpiId returns exact donation + staff/project attribution
        mockMvc.perform(get("/admin/collection/payment-intelligence")
                        .param("payerUpiId", payerVpa)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].donationReference").value(ref1))
                .andExpect(jsonPath("$[0].payerUpiId").value(payerVpa))
                .andExpect(jsonPath("$[0].paymentMethodType").value("UPI"))
                .andExpect(jsonPath("$[0].upiChannel").value("collect"))
                .andExpect(jsonPath("$[0].staffCode").value(staffCode))
                .andExpect(jsonPath("$[0].projectCode").value(pCode));

        // 5. Admin detail view for card payment has null payerUpiId
        mockMvc.perform(get("/admin/collection/payment-intelligence/" + ref2)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donationReference").value(ref2))
                .andExpect(jsonPath("$.payerUpiId").doesNotExist())
                .andExpect(jsonPath("$.paymentMethodType").value("CARD"));

        // 6. Admin Payment Intelligence CSV export includes PayerUpiId
        String piCsv = mockMvc.perform(get("/admin/collection/reports/payment-intelligence.csv")
                        .param("donationReference", ref1)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(piCsv).contains("DonationReference,DonorName,DonorPhone,DonorEmail,PayerUpiId,PaymentMethod");
        assertThat(piCsv).contains(ref1);
        assertThat(piCsv).contains(payerVpa);
        assertThat(piCsv).contains(staffCode);
        assertThat(piCsv).contains(pCode);
    }
}
