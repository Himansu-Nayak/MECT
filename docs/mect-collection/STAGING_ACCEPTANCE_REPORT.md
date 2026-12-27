# MECT — Final Staging Acceptance & Financial Integrity Report

**Branch:** `feat/mect-collection-workflow-completion`  
**Production Freeze:** Active — no commits, pushes, merges, VPS changes, or production deployments were performed. Pre-existing user modifications (`WhatsAppWebhookService.java`, `audit/secret_scan_report.json`, and untracked audit/test scripts) were preserved untouched.

---

## 1. Executive Acceptance Summary

| Task | Scope | Status | Evidence Summary |
|---|---|---|---|
| **Task 1** | Duplicate financial transactions & concurrent UTR integrity | **VERIFIED** | Same donor, different donor, different staff/project, and 2-thread simultaneous UTR submissions all rejected with `4xx` (`409 Conflict` via `DuplicateResourceException`); DB confirmed 1 record per unique UTR; repeated claim verification rejected `4xx` with exactly 1 `ONLINE_DONATION_VERIFIED` ledger entry. |
| **Task 2** | Complete browser E2E acceptance coverage | **VERIFIED** | `20/20` Playwright checks passed against live Next.js (`3000`), Spring Boot (`8080`), and PostgreSQL 18.2 (`mect_e2e`), including project details, edit + reload persistence, multi-staff assignment, unassignment + QR scope removal, donor UI SBI/UPI claim, admin UI verification, staff/project totals, ledger project/staff filters, historical attribution after unassignment, and mobile `390px` layout. |
| **Task 3** | Full financial calculation & multi-view reconciliation | **VERIFIED** | `fullFinancialCalculationReconciliationAcrossAllViews` reconciled Organisation Summary, Project Summary, Staff Summary, Ledger (`9` distinct events), and CSV Export (`10` lines: header + `9` rows) across verified Cashfree payments, partial & full refunds, verified/pending/rejected SBI claims, verified/pending cash collections, handover, bank deposit, reconciliation, and approved expenses. |
| **Task 4** | Real Cashfree sandbox readiness | **BLOCKED** | `CASHFREE_APP_ID`, `CASHFREE_SECRET_KEY`, `CASHFREE_WEBHOOK_SECRET`, `CASHFREE_ENV`, and `CASHFREE_ENVIRONMENT` are unset locally and absent from `.env.local` and `backend/.env`. Live Cashfree sandbox checkout cannot execute locally; exact staging env vars documented below. |
| **Task 5** | Startup & E2E reliability | **VERIFIED** | Earlier exit-code-1 discrepancy resolved: `OtpAuthService` requires `OTP_HASH_PEPPER` (alongside `JWT_SECRET`), and `/api/donations/claim` forwards to `BACKEND_API_URL` (`http://127.0.0.1:8080` locally). Both health checks (`{"groups":["liveness","readiness"],"status":"UP"}` and HTTP `200`) and full E2E run succeeded. |

---

## 2. Task 1 — Duplicate Financial Transactions & Concurrency Verification (`VERIFIED`)

- **Test:** `StaffCollectionAccountabilityTests.duplicateUtrAndConcurrentClaimVerificationIntegrity` ([StaffCollectionAccountabilityTests.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/test/java/org/mahavirtrust/backend/StaffCollectionAccountabilityTests.java))
- **Code Hardening Applied:**
  - In [DonationLifecycleService.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/service/donation/DonationLifecycleService.java) (`submitManualSbiUtrClaim`), wrapped `manualClaimRepository.saveAndFlush(claim)` in `try / catch (DataIntegrityViolationException)` throwing `DuplicateResourceException` so simultaneous race-condition collisions return `409 Conflict` instead of `500`.
  - In [GlobalExceptionHandler.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/exception/GlobalExceptionHandler.java), added `@ExceptionHandler(DataIntegrityViolationException.class)` returning `409 Conflict`.
- **Verified Cases & Database Assertions:**
  1. **Same donor, same UTR** → `4xx`; `manualClaimRepository.count() == 1`, `donationRepository.count() == 1`.
  2. **Different donor, same UTR** → `4xx`; DB counts unchanged (`1`, `1`).
  3. **Different staff & project, same UTR** → `4xx`; DB counts unchanged (`1`, `1`).
  4. **Two simultaneous requests with the same fresh UTR** (`ExecutorService` + `CountDownLatch`) → exactly `1` HTTP `201`, `1` HTTP `409`, and `manualClaimRepository.findAll()` contains exactly `1` row matching `utrRace`.
  5. **Repeated manual-claim approval attempts** → 1st `200 OK`, 2nd & 3rd `4xx`; `ledgerRepository.findAll()` contains exactly `1` `ONLINE_DONATION_VERIFIED` entry.

---

## 3. Task 2 — Browser E2E Acceptance Coverage (`VERIFIED`)

- **Command:** `node "C:\Users\himan\.gemini\antigravity\brain\255a9b69-48ce-42ba-9f45-36878b63452e\scratch\e2e_workflow_completion.mjs"`
- **Stack:** Live Next.js (`http://localhost:3000`, `BACKEND_API_URL=http://127.0.0.1:8080`), Spring Boot (`http://localhost:8080/api/v1`), PostgreSQL 18.2 (`localhost:55432/mect_e2e`).
- **Result:** `20/20` checks **PASS** (exit code `0`, duration `56s`):
  1. Admin login & `/admin/collection` overview — `PASS`
  2. Admin register multiple staff via UI (`WF Staff One`, `WF Staff Two`) — `PASS`
  3. Admin View QR Card Modal — `PASS`
  4. Admin create project via UI — `PASS`
  5. Admin edit project via UI — `PASS`
  6. Open project details & verify persisted data after page reload — `PASS`
  7. Assign multiple staff & view assignment history (`MECT-ST-00130`, `MECT-ST-00131`) — `PASS`
  8. Unassign staff member via UI (`MECT-ST-00131`) — `PASS`
  9. Unassigned project absent from staff QR eligible list (`options=0`) — `PASS`
  10. Staff dashboard & Printable QR Card — `PASS`
  11. Staff cash collection & handover via UI — `PASS`
  12. Public QR scoped project auto-selected (`MECT-PRJ-00113`) — `PASS`
  13. Submit SBI/UPI claim via Donor UI (`UTRE2E1798388989958`) — `PASS`
  14. Verify SBI/UPI claim via Admin UI (`/admin/donors` → `Bank & UPI Transfer Verification`) — `PASS`
  15. Staff totals updated after SBI claim verification (`₹1,800` online, `₹1,500` cash) — `PASS`
  16. Filter financial ledger by project (`MECT-PRJ-00113`) — `PASS`
  17. Filter financial ledger by staff (`MECT-ST-00130`) — `PASS`
  18. Historical donations remain attributed after unassignment (`MECT-ST-00130 ₹1,800`) — `PASS`
  19. Mobile `390px` no-overflow: `/staff/login` — `PASS`
  20. Mobile `390px` no-overflow: `/donate?staff_qr=...` — `PASS`

---

## 4. Task 3 — Financial Calculation Reconciliation (`VERIFIED`)

- **Test:** `StaffCollectionAccountabilityTests.fullFinancialCalculationReconciliationAcrossAllViews`
- **Executed Dataset:**
  - Verified Cashfree online donation `₹5,000.00` + partial refund `₹1,200.00` (net `₹3,800.00`)
  - Verified Cashfree online donation `₹2,000.00` + full refund `₹2,000.00` (net `₹0.00`)
  - Verified SBI/UPI claim `₹1,800.00`
  - Pending SBI/UPI claim `₹900.00`
  - Rejected SBI/UPI claim `₹600.00`
  - Verified cash collection `₹1,500.00` (handover submitted & physically received `₹1,500.00`)
  - Pending cash collection `₹400.00` (`RECORDED`)
  - Bank deposit `₹1,500.00` + reconciled (`true`)
  - Approved expense `₹750.00`
- **Reconciled Outputs Across All Views:**
  - **Organisation Summary (`/admin/collection/summary`):** `onlineVerifiedTotal=5600.00`, `refundsTotal=3200.00`, `pendingOnlineClaimsTotal=900.00`, `cashVerifiedTotal=1500.00`, `cashRecordedPendingTotal=400.00`, `totalVerifiedDonations=7100.00`, `physicallyReceivedCashTotal=1500.00`, `cashBankDepositedTotal=1500.00`, `cashBankReconciledTotal=1500.00`, `approvedExpensesTotal=750.00`, `availableNetBalance=6350.00`.
  - **Project Summary (`/admin/collection/projects/{id}/summary`):** `onlineVerifiedTotal=5600.00`, `refundsTotal=3200.00`, `pendingOnlineClaimsTotal=900.00`, `cashVerifiedTotal=1500.00`, `cashPendingVerificationTotal=400.00`, `totalVerifiedDonations=7100.00`, `bankDepositedTotal=1500.00`, `bankReconciledTotal=1500.00`, `approvedExpensesTotal=750.00`, `availableProjectBalance=6350.00`.
  - **Staff Report (`/admin/collection/reports/staff`):** `onlineVerifiedTotal=5600.00`, `cashVerifiedTotal=1500.00`, `verifiedTotal=7100.00`, `pendingTotal=1300.00` (`900 + 400`), `rejectedTotal=600.00`.
  - **Ledger (`/admin/collection/ledger`) & CSV (`/admin/collection/reports/ledger.csv`):** Exactly `9` ledger entries (`3` `ONLINE_DONATION_VERIFIED`, `2` `ONLINE_DONATION_REFUNDED`, `1` `CASH_COLLECTION_VERIFIED`, `1` `BANK_DEPOSIT_RECORDED`, `1` `BANK_DEPOSIT_RECONCILED`, `1` `EXPENSE_APPROVED`) and `10` CSV lines (header + `9` rows).

---

## 5. Task 4 — Real Cashfree Sandbox Readiness (`BLOCKED`)

- **Local Credential Inspection:** `CASHFREE_APP_ID`, `CASHFREE_SECRET_KEY`, `CASHFREE_WEBHOOK_SECRET`, `CASHFREE_ENV`, and `CASHFREE_ENVIRONMENT` are unset in the environment and absent from `.env.local` and `backend/.env`.
- **Required Staging Configuration** (from [application.yml](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/resources/application.yml#L87-L94)):
  - `CASHFREE_APP_ID`
  - `CASHFREE_SECRET_KEY`
  - `CASHFREE_ENV=SANDBOX`
  - `CASHFREE_API_VERSION=2023-08-01`
  - `CASHFREE_WEBHOOK_SECRET`
  - `CASHFREE_WEBHOOK_TOLERANCE_SECONDS=300`
  - `CASHFREE_RETURN_URL=https://<staging-domain>/donate?order_id={order_id}`
  - `CASHFREE_NOTIFY_URL=https://<staging-domain>/api/v1/webhooks/payments/cashfree`

---

## 6. Task 5 — Startup & E2E Reliability (`VERIFIED`)

- **Root Cause of Earlier Exit-Code-1 Discrepancy:**
  1. `OtpAuthService` throws `IllegalStateException: app.otp.pepper (OTP_HASH_PEPPER) must be explicitly configured` if `OTP_HASH_PEPPER` is unset when starting Spring Boot in the `default` profile.
  2. Next.js `/api/donations/claim` defaults `BACKEND_API_URL` to `http://mect-backend:8080` (Docker hostname); running locally outside Docker requires `BACKEND_API_URL=http://127.0.0.1:8080`.
- **Verified Stack & Health Checks:**
  - **PostgreSQL 18.2:** `postgres.exe -D "$env:TEMP\mect_pg18_rehearsal" -p 55432` listening on `127.0.0.1:55432` (`mect_rehearsal` for integration tests, `mect_e2e` for Playwright E2E).
  - **Backend Health (`http://localhost:8080/api/v1/actuator/health`):** `{"groups":["liveness","readiness"],"status":"UP"}`.
  - **Frontend Health (`http://localhost:3000/staff/login`):** HTTP `200`.

---

## 7. Automated Quality Gate Summary

| Check | Target | Result | Exit Code |
|---|---|---|---|
| `mvn -f backend/pom.xml test` | Full backend suite (H2 `MODE=PostgreSQL`) | `184` passed, `0` failed, `0` skipped | `0` |
| `mvn -f backend/pom.xml test -Dtest=StaffCollectionAccountabilityTests` | PostgreSQL 18.2 (`mect_rehearsal`) | `6` passed, `0` failed, `0` skipped | `0` |
| `node ".../e2e_workflow_completion.mjs"` | Live Next.js + Spring Boot + PostgreSQL 18.2 (`mect_e2e`) | `20/20` passed | `0` |
| `git diff --check` | Working tree whitespace check | Passed | `0` |
| `npm run check:confirm` | Confirm markers | `0` unresolved markers | `0` |
| `npm run typecheck` | TypeScript (`tsc --noEmit`) | Passed | `0` |
