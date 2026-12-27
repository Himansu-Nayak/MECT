# MECT Collection System — Refund & Cashfree Integration Report

**Files Inspected:**
- `CashfreePaymentGatewayService.java` (sandbox/production endpoint switching, `RestClient` 5s/10s bounded timeouts, HMAC-SHA256 Base64 webhook signature verification with timestamp tolerance, `verifyCheckoutSignature` disabled to force server-side lookup)
- `CollectionFinancialService.recordRefundToLedger` & `netOnlineDonationAmount` ([CollectionFinancialService.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/service/collection/CollectionFinancialService.java#L444-L476))
- `DonationLifecycleService.processRefundEventInternal` ([DonationLifecycleService.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/service/donation/DonationLifecycleService.java#L1015-L1107))

---

## 1. Cashfree Integration & Sandbox Credential Status

- **Environment Check:** `CASHFREE_APP_ID_SET=False`, `CASHFREE_SECRET_KEY_SET=False`, `CASHFREE_WEBHOOK_SECRET_SET=False`.
- **Live Sandbox Checkout:** **BLOCKED** — No approved Cashfree sandbox credentials are present in local environment variables. No live payment was simulated or fabricated.
- **Fixture & Signature Test Suite (`mvn -f backend/pom.xml test -Dtest=CashfreePaymentGatewayIntegrationTests,CashfreeSecurityAndSchedulerUnitTests`):** **PASS** (`Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`, exit code `0`).
  - Verified HMAC-SHA256 webhook signature validation, tampered body rejection, stale/missing timestamp rejection, client checkout signature bypass rejection, amount mismatch rejection, multi-attempt order lookup, full refund transition (`REFUNDED`), and receipt generation.

---

## 2. Refund Integrity Matrix

| Check | Status | Evidence |
|---|---|---|
| Refund reference uniqueness (`REFUND_REF:{id}` + `[ref:{id}]`) | **PASS** | `StaffCollectionAccountabilityTests` & `CashfreePaymentGatewayIntegrationTests` |
| Transaction atomicity (`@Transactional`) | **PASS** | `DonationLifecycleService.processRefundEventInternal` + `recordRefundToLedger` |
| Partial refund handling (`PARTIALLY_REFUNDED`) | **PASS** | `netOnlineDonationAmount` nets `amount - refundedAmount` across project/org/staff summaries (`2500 - 500 = 2000`) |
| Full refund handling (`REFUNDED`) | **PASS** | `CashfreePaymentGatewayIntegrationTests` + `netOnlineDonationAmount` returns `0.00` |
| Failed refund handling (`refund_status=FAILED`) | **PASS** | `StaffCollectionAccountabilityTests`: balance unchanged (`2000.00`) |
| Duplicate refund webhook delivery | **PASS** | Returns `IGNORED_DUPLICATE*` with no duplicate ledger row |
| Refunds exceeding captured payment value | **PASS** | Guarded in `processRefundEventInternal` (`totalRefunded > payment.getAmount()` throws `IllegalStateException`) |
| Out-of-order uncaptured payment refund | **PASS** | Guarded in `processRefundEventInternal` (requires `SUCCESSFUL` or `PARTIALLY_REFUNDED`) |
| Live Cashfree sandbox API call | **BLOCKED** | Sandbox credentials unavailable locally |
