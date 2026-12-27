# MECT Collection System — Financial Integrity & Cashfree Audit Report (AUDIT 5 & AUDIT 6)

---

## 1. Ledger Semantics Classification

**Finding:** `financial_ledger_entries` is an **immutable event history log**, NOT a balanced double-entry debit/credit accounting ledger.

- Each row in `financial_ledger_entries` records a single business event (`ONLINE_DONATION_VERIFIED`, `CASH_COLLECTION_VERIFIED`, `CASH_HANDOVER_RECEIVED`, `BANK_DEPOSIT`, `EXPENSE_APPROVED`) with a single positive `amount` and string labels `source_account` / `destination_account` (`CollectionFinancialService.java` lines 555–577).
- There are no paired debit/credit postings, no trial-balance invariant (`SUM(debits) == SUM(credits)`), and no running account balance table.
- Financial summaries in `getProjectFinancialSummary` and `getOrganisationFinancialSummary` (`CollectionFinancialService.java` lines 425–534) aggregate directly from `donations`, `cash_collections`, `cash_handovers`, `bank_deposits`, and `project_expenses`, rather than from `financial_ledger_entries`.

---

## 2. Critical & High Financial Findings

### FIN-01 — Online Donation Refunds Are Never Posted to `financial_ledger_entries` and Partial Refunds Are Dropped from Totals

- **Severity:** **Critical**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/service/donation/DonationLifecycleService.java` (lines 1055–1070)
  - `backend/src/main/java/org/mahavirtrust/backend/service/collection/CollectionFinancialService.java` (lines 432–436, 483–487)
- **Actual Observed Behaviour:**
  - When Cashfree sends a refund webhook (`processRefundWebhook`), `DonationLifecycleService` updates `payment.refundedAmount`, sets `payment.status` and `donation.status` to `REFUNDED` or `PARTIALLY_REFUNDED`, and writes to `payment_reconciliation_logs`, **but never calls `CollectionFinancialService` to post a `REFUND_REVERSAL` entry to `financial_ledger_entries`**.
  - Furthermore, `getProjectFinancialSummary` (line 433) and `getOrganisationFinancialSummary` (line 484) filter donations strictly by `"SUCCESSFUL".equals(d.getStatus())`.
    - For a full refund (`REFUNDED`): `financial_ledger_entries` still shows `ONLINE_DONATION_VERIFIED` with no offsetting reversal, so `ledger.csv` overstates net funds.
    - For a partial refund (`PARTIALLY_REFUNDED`, e.g., INR 2,500 donation with INR 500 refunded): the summary query drops the entire INR 2,500 donation (`0` instead of `2,000`), causing the dashboard to understate verified funds by INR 2,000 while `financial_ledger_entries` still reports INR 2,500!
- **Risk:** Direct financial reporting inaccuracy between Cashfree settlements/refunds, `financial_ledger_entries` CSV exports, and project/organisation available balances.
- **Reproduction Steps:**
  1. Complete a Cashfree donation of INR 2,500.00 (`ONLINE_DONATION_VERIFIED` posted to ledger).
  2. Trigger a partial refund webhook of INR 500.00 -> `Donation.status` becomes `PARTIALLY_REFUNDED`.
  3. Call `GET /admin/collection/projects/{id}/summary` -> `onlineVerifiedTotal` drops from `2500.00` to `0.00`.
  4. Call `GET /admin/collection/reports/ledger.csv` -> still shows `+2500.00` with no refund entry.
- **Recommended Correction:**
  1. Add `recordRefundToLedger(Donation, BigDecimal refundedAmount, String refundRef, String actor)` in `CollectionFinancialService` (idempotent per refund reference) posting `ONLINE_DONATION_REFUNDED`.
  2. Call it from `DonationLifecycleService.processRefundWebhook`.
  3. Update summary queries to include `PARTIALLY_REFUNDED` donations netted by `payment.getRefundedAmount()` (or compute net from `Payment`).
- **Verification Required:**
  - Integration tests for both full refund (`REFUNDED`) and partial refund (`PARTIALLY_REFUNDED`) verifying `financial_ledger_entries`, `ledger.csv`, and `availableProjectBalance`.

---

### FIN-02 — Approved Expenses Can Overdraw Project Available Balance

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/service/collection/CollectionFinancialService.java` (lines 320–359)
- **Actual Observed Behaviour:**
  - `approveOrRejectExpense` checks separation of duties (`!submittedBy.equalsIgnoreCase(approverUsername)`) and `PENDING_APPROVAL` status, then approves the expense and posts `EXPENSE_APPROVED` **without checking whether `expense.amount <= availableProjectBalance`**.
- **Risk:** A Finance Officer can approve expenses exceeding a project's verified funds, producing a negative `availableProjectBalance` and spending unverified or other projects' funds.
- **Reproduction Steps:**
  1. Project has INR 1,000 verified balance.
  2. Submit expense for INR 5,000 -> `PENDING_APPROVAL`.
  3. Approve expense as Finance Officer -> succeeds (`200 OK`); `availableProjectBalance` becomes `-4000.00`.
- **Recommended Correction:**
  - Inside `approveOrRejectExpense` (within the `@Transactional` boundary), lock/compute `availableProjectBalance` for the project and reject approval (`IllegalStateException`) if `expense.getAmount().compareTo(availableBalance) > 0` (unless an explicit Trust Board overdraft override policy exists).
- **Verification Required:**
  - Integration test attempting to approve an expense larger than `availableProjectBalance` and asserting rejection + unchanged balance.

---

### FIN-03 — `verifyCashCollection` Bypasses `CashHandover` Physical Custody Workflow

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/service/collection/CollectionFinancialService.java` (lines 116–157, 179–181)
- **Actual Observed Behaviour:**
  - `verifyCashCollection` permits an admin/finance officer to mark a `RECORDED` or `SUBMITTED` `CashCollection` directly as `VERIFIED` (posting `CASH_COLLECTION_VERIFIED` to the ledger) without any `CashHandover` record.
  - Once `VERIFIED`, `submitHandover` (lines 179–181) rejects that collection (`status ineligible for handover: VERIFIED`), permanently detaching it from physical cash handover and bank deposit reconciliation.
  - Additionally, if a collection is inside a `DISPUTED` handover (`UNDER_VERIFICATION` status), `verifyCashCollection` can still be called directly to mark it `VERIFIED` without resolving the handover dispute.
- **Risk:** Verified cash totals can include cash never physically handed over to the treasury, and disputed handovers can be bypassed.
- **Reproduction Steps:**
  1. Staff records cash (`RECORDED`).
  2. Finance calls `POST /admin/collection/cash-collections/{id}/verify` with `{"approved":true}` -> status becomes `VERIFIED`.
  3. Staff attempts `POST /staff/handovers` with that collection ID -> fails with `status ineligible for handover: VERIFIED`.
- **Recommended Correction:**
  - Require cash collections to be verified via `receiveHandover` (or block `verifyCashCollection` on `RECORDED` / handover-linked `UNDER_VERIFICATION` items unless explicitly resolving a handover).
- **Verification Required:**
  - Integration test confirming direct verification cannot bypass handover custody or disputed handovers.

---

## 3. Cashfree Integration Audit (AUDIT 6)

- **Signature Verification (`CashfreeSecurityAndSchedulerUnitTests.java` lines 53–76):**
  - Verified HMAC-SHA256 Base64 signature over `timestamp + rawBody` with configurable timestamp tolerance (`300s`).
  - Tampered body, missing/empty timestamp, and stale timestamp (`> tolerance`) are rejected.
  - Client checkout signature bypass (`verifyCheckoutSignature`) always returns `false`, forcing server-to-server `GET /orders/{id}` + `GET /orders/{id}/payments` verification.
- **Multi-Attempt & Amount/Currency Parsing (`CashfreeSecurityAndSchedulerUnitTests.java` lines 78–100, `CashfreePaymentGatewayIntegrationTests.java`):**
  - Multi-attempt selection and decimal amount parsing are covered in unit/integration tests.
- **Gaps Identified:**
  - **Out-of-order / Refund -> Ledger integration** is not covered (see **FIN-01**).
  - Real Cashfree sandbox live credentials were not invoked (read-only audit rule #7; mocked/fixture tests used).
