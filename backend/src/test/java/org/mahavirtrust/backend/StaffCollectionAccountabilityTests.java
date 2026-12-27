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
import java.util.List;
import java.util.Map;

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
    @Autowired private DonationRepository donationRepository;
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
        ledgerRepository.deleteAll();
        depositRepository.deleteAll();
        expenseRepository.deleteAll();
        handoverItemRepository.deleteAll();
        handoverRepository.deleteAll();
        cashCollectionRepository.deleteAll();
        donationRepository.deleteAll();
        qrRepository.deleteAll();
        assignmentRepository.deleteAll();
        projectRepository.deleteAll();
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
}
