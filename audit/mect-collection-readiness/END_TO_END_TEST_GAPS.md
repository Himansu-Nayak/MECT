# MECT Collection System — End-to-End Test & Verification Gaps (AUDIT 7 & AUDIT 8)

---

## 1. Observed Baseline Test Results (Prior to Read-Only Audit)

- **Backend Maven Suite (`mvn -f backend/pom.xml test`):** `179` tests run, `0` failures, `0` errors, `0` skipped — **executed on H2 `MODE=PostgreSQL`**, NOT PostgreSQL 18.
- **Frontend Static Gates:** `check:confirm`, `typecheck`, `eslint`, `scan:secrets`, and `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true npm run build` (`62/62` pages) passed.
- **Playwright Smoke:** `8/8` basic route load checks passed; **no authenticated interactive E2E flows were executed**.

---

## 2. Critical & High Test Gaps

### TEST-01 — PostgreSQL 18 Migration & Runtime Verification Blocked Locally

- **Severity:** **High**
- **Observed Behaviour:** Local Docker Desktop daemon is stopped (`open //./pipe/dockerDesktopLinuxEngine: The system cannot find the file specified.`), blocking execution of `V1`–`V23` against a real PostgreSQL 18 instance.
- **Risk:** PostgreSQL-specific SQL behaviour, index creation, and concurrency locking have not been verified against the production database engine version.
- **Recommended Correction:** Start Docker Desktop (or CI PostgreSQL 18 service) and run `StaffCollectionAccountabilityTests` + full `mvn test` against `postgres:18-alpine`.
- **Verification Required:** Green `mvn test` exit code `0` against PostgreSQL 18.

---

### TEST-02 — Missing Refund-to-Ledger & Partial-Refund Integration Tests

- **Severity:** **Critical** (paired with **FIN-01**)
- **Observed Behaviour:** `StaffCollectionAccountabilityTests` verifies `ONLINE_DONATION_VERIFIED` for a `PAID` Cashfree order, but has **no test** for `REFUNDED` or `PARTIALLY_REFUNDED` webhooks updating project/organisation summaries and `financial_ledger_entries`.
- **Recommended Correction:** Add integration tests in `StaffCollectionAccountabilityTests` covering full and partial Cashfree refunds.

---

### TEST-03 — Missing Non-Finance Admin RBAC Denial Tests

- **Severity:** **High** (paired with **SEC-01**)
- **Observed Behaviour:** `StaffCollectionAccountabilityTests` tests `ROLE_COLLECTION_STAFF` receiving `403` on `/admin/collection/staff`, but never tests `ROLE_CONTENT_ADMIN` or `ROLE_SUPPORT_ADMIN` against `/admin/collection/*` read/export endpoints.
- **Recommended Correction:** Add MockMvc tests asserting `403 Forbidden` for non-finance admin roles on all `/admin/collection/*` endpoints.

---

### TEST-04 — Missing Concurrency, Overdraft, and Disputed-Handover Tests

- **Severity:** **High** (paired with **DB-01**, **DB-02**, **FIN-02**, **FIN-03**)
- **Observed Behaviour:** No tests cover:
  - Concurrent staff/project registration (`MECT-ST-*` / `MECT-PRJ-*` code collision).
  - Expense approval exceeding `availableProjectBalance`.
  - Disputed cash handover (`receivedAmount != expectedAmount` -> `DISPUTED` -> `RECONCILED`) and blocking direct `verifyCashCollection` bypass.
  - Suspended staff attempting `POST /staff/handovers` or `GET /staff/dashboard`.
- **Recommended Correction:** Add dedicated integration tests for each of these scenarios.

---

### TEST-05 — Missing Authenticated Playwright E2E Coverage (AUDIT 7)

- **Severity:** **Medium**
- **Observed Behaviour:** The `8/8` Playwright smoke check only verified page rendering/status. Interactive UI workflows in `/staff/login`, `/staff/dashboard` (cash recording form, handover submission, QR PNG download, error/loading states), `/admin/collection` (staff registration, project creation, assignment, handover receipt, expense approval, bank deposit & reconciliation, CSV export), and `/donate?staff_qr=...` (mobile `360px`–`430px` & desktop `1440px`–`1920px`) have not been exercised end-to-end in a live browser against the backend.
- **Recommended Correction:** Add Playwright E2E tests covering the full staff, admin/finance, and public QR donation UI journeys at desktop (`1440px`) and mobile (`390px`) viewports.
