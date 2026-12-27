# MECT Collection System — Security & Authorisation Findings (AUDIT 3 & AUDIT 4)

---

## SEC-01 — Missing Method-Level `@PreAuthorize` on `AdminCollectionController` Read & CSV Export Endpoints

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/config/SecurityConfig.java` (lines 75–95, `/admin/**` permits all 10 admin roles)
  - `backend/src/main/java/org/mahavirtrust/backend/controller/AdminCollectionController.java`:
    - `GET /admin/collection/summary` (lines 116–120)
    - `GET /admin/collection/staff` (lines 122–141)
    - `GET /admin/collection/projects` (lines 195–214)
    - `GET /admin/collection/projects/{id}/summary` (lines 259–263)
    - `GET /admin/collection/cash-collections` (lines 265–284)
    - `GET /admin/collection/handovers`
    - `GET /admin/collection/expenses`
    - `GET /admin/collection/deposits` (lines 406–419)
    - `GET /admin/collection/ledger` (lines 447–464)
    - `GET /admin/collection/reports/ledger.csv` (lines 466–473)
- **Actual Observed Behaviour:**
  - Mutating endpoints in `AdminCollectionController` use `@PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN',...)")`, but all 10 `GET` read/export endpoints have **no** `@PreAuthorize` annotation.
  - Because `SecurityConfig` permits any of the 10 admin roles on `/admin/**`, roles with zero financial authority (e.g., `ROLE_CONTENT_ADMIN`, `ROLE_APPLICATION_REVIEWER`, `ROLE_VOLUNTEER_COORDINATOR`, `ROLE_SUPPORT_ADMIN`) can read all staff PII (phone, email, QR token, donation URL), all project financial summaries, and export the entire trust financial ledger CSV.
- **Risk:** Horizontal/vertical privilege escalation exposing sensitive donor/staff PII and organisational financial records to non-finance administrative accounts.
- **Reproduction Steps:**
  1. Authenticate as a user with `ROLE_CONTENT_ADMIN` or `ROLE_SUPPORT_ADMIN`.
  2. Call `GET /admin/collection/reports/ledger.csv` or `GET /admin/collection/staff` with that Bearer token.
  3. Observe `200 OK` with full ledger CSV / staff PII and QR tokens.
- **Recommended Correction:**
  - Add `@PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")` (or a narrower finance-only subset for `/ledger` and `/reports/ledger.csv`) on all `GET` endpoints in `AdminCollectionController`, or at class level with specific overrides.
- **Verification Required:**
  - Add MockMvc security tests verifying `ROLE_CONTENT_ADMIN` and `ROLE_SUPPORT_ADMIN` receive `403 Forbidden` on `/admin/collection/summary`, `/admin/collection/staff`, `/admin/collection/ledger`, and `/admin/collection/reports/ledger.csv`.

---

## SEC-02 — QR Attribution Project Scope vs Staff Project Assignment

- **Severity:** **Medium**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/controller/PublicCollectionController.java` (lines 41–60)
  - `backend/src/main/java/org/mahavirtrust/backend/service/collection/CollectionFinancialService.java` (lines 84–90)
- **Actual Observed Behaviour:**
  - For cash collections (`CollectionFinancialService.recordCashCollection`, lines 84–90), staff can only record cash for projects where they have an active `ProjectAssignment`.
  - For public QR scans (`PublicCollectionController.resolveStaffQr`, lines 44–47), the endpoint returns **all** `ACTIVE` and `publicVisible` projects across the Trust, rather than filtering to projects assigned to that staff member.
- **Risk:** If business policy expects a staff member's QR to attribute donations only to projects they are assigned to, donors can attribute an online donation to any active public project under that staff member's code. (Note: `docs/mect-collection/DECISION_LOG.md` and requirements state donors can select the project they wish to support, so this may be intentional, but the discrepancy with cash assignment enforcement is undocumented.)
- **Reproduction Steps:**
  1. Assign `staff_A` only to `PRJ-01`. Ensure `PRJ-02` is `ACTIVE` and `publicVisible=true`.
  2. Call `GET /public/collection/qr/{staffAToken}` -> both `PRJ-01` and `PRJ-02` are returned.
  3. Initiate Cashfree order with `staffQrToken={staffAToken}` and `collectionProjectCode=PRJ-02` -> accepted.
- **Recommended Correction:**
  - Confirm with Trust leadership whether online QR donations should allow any active public project or only assigned projects; if restricted, filter `resolveStaffQr` and `DonationLifecycleService` by `ProjectAssignment`.
- **Verification Required:**
  - Owner decision recorded in `DECISION_LOG.md`, plus integration test asserting the chosen rule.

---

## SEC-03 — Verified Controls (Passed Inspection)

The following security controls were inspected in source code and verified as correctly enforced in the backend:

1. **Suspended Staff Enforcement (`JwtAuthenticationFilter.java` lines 1–70, `CollectionFinancialService.java` lines 76–79):**
   - `JwtAuthenticationFilter` checks `userDetails.isEnabled() && userDetails.isAccountNonLocked()` on every request.
   - `StaffAndProjectService.updateStaffStatus` sets `AdminUser.enabled` / lock state, and `recordCashCollection` explicitly rejects non-`ACTIVE` staff.
2. **Self-Approval Prevention (`CollectionFinancialService.java` lines 124–127, 224–227, 329–332):**
   - Staff cannot verify their own `CashCollection` (`AccessDeniedException`).
   - Staff cannot receive their own `CashHandover` (`AccessDeniedException`).
   - Expense submitter cannot approve their own `ProjectExpense` (`AccessDeniedException`).
3. **Closed Project Rejection (`CollectionFinancialService.java` lines 81–83; `StaffCollectionAccountabilityTests.java` lines 269–279):**
   - Both cash recording and online Cashfree order initiation reject non-`ACTIVE` projects.
4. **QR Token Security (`StaffAndProjectService.java` lines 309–321; `PublicCollectionController.java`):**
   - Uses 24-byte `SecureRandom` Base64URL token, stores SHA-256 `tokenHash`, never exposes internal DB IDs in URLs (`/donate?staff_qr=<token>`), invalidates old tokens on regeneration/revocation, and QR scan (`GET /public/collection/qr/{token}`) never mutates financial tables or grants staff privileges.
5. **Unauthenticated & Cross-Role Isolation (`SecurityConfig.java` lines 75–95):**
   - `/staff/**` requires `ROLE_COLLECTION_STAFF` (or Trust admin/finance roles); `ROLE_COLLECTION_STAFF` receives `403 Forbidden` on `/admin/**`.
