# MECT Collection System — Executive Production Readiness Audit Report

**Branch Audited:** `feat/mect-staff-collection-system` (against base `main` at `c065515`)  
**Audit Type:** Independent Read-Only Post-Implementation Audit (AUDIT 1–9)  
**Overall Verdict:** **NOT READY FOR PRODUCTION MERGE/DEPLOY — REMEDIATION REQUIRED**

---

## 1. Executive Summary

An independent read-only audit of the MECT Staff Collection, Project Funding & Financial Accountability System was conducted across Git state, Flyway migration `V23`, Spring Security & RBAC, QR identity handling, financial/ledger accounting, Cashfree webhook & refund handling, frontend routes, automated test coverage, and documentation.

While the core vertical slice demonstrates sound architectural choices (reusing `admin_users` + `JwtTokenProvider`, SHA-256 hashed opaque QR tokens, `NUMERIC(12,2)` `BigDecimal` currency handling, and separation-of-duties checks on cash verification and expense approval), **several Critical/High financial, security, and database concurrency defects** were identified that must be remediated before merging to `main` or deploying to production.

---

## 2. Summary of Findings by Severity

| ID | Severity | Area | Summary | Report |
|---|---|---|---|---|
| **FIN-01** | **Critical** | Financial / Cashfree | `DonationLifecycleService.processRefundWebhook` updates `Donation.status` to `REFUNDED` / `PARTIALLY_REFUNDED` without posting a `REFUND_REVERSAL` entry to `financial_ledger_entries`, and summary queries drop `PARTIALLY_REFUNDED` donations instead of subtracting `refundedAmount`. | [FINANCIAL_INTEGRITY_REPORT.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/FINANCIAL_INTEGRITY_REPORT.md) |
| **SEC-01** | **High** | Security / RBAC | `AdminCollectionController` read and CSV export endpoints (`GET /summary`, `/staff`, `/projects`, `/projects/{id}/summary`, `/cash-collections`, `/handovers`, `/expenses`, `/deposits`, `/ledger`, `/reports/ledger.csv`) lack `@PreAuthorize`, allowing non-finance admin roles (`ROLE_CONTENT_ADMIN`, `ROLE_APPLICATION_REVIEWER`, `ROLE_VOLUNTEER_COORDINATOR`, `ROLE_SUPPORT_ADMIN`) to read and export all financial data and staff PII. | [SECURITY_FINDINGS.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/SECURITY_FINDINGS.md) |
| **FIN-02** | **High** | Financial / Accounting | `financial_ledger_entries` is an **immutable event history log** (1 row per event), NOT balanced double-entry debit/credit accounting; additionally, `approveOrRejectExpense` does not check `availableProjectBalance`, allowing project overdrafts. | [FINANCIAL_INTEGRITY_REPORT.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/FINANCIAL_INTEGRITY_REPORT.md) |
| **FIN-03** | **High** | Financial / Cash Custody | `verifyCashCollection` allows verifying a `RECORDED` cash collection directly without a `CashHandover`, bypassing physical custody tracking and preventing it from ever entering `submitHandover`. | [FINANCIAL_INTEGRITY_REPORT.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/FINANCIAL_INTEGRITY_REPORT.md) |
| **DB-01** | **High** | Database / Concurrency | `StaffAndProjectService.generateNextStaffCode()` and `generateNextProjectCode()` use non-atomic `count() + 1` in Java without sequences or lock synchronization, causing `ConstraintViolationException` under concurrent creation. | [DATABASE_MIGRATION_REVIEW.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/DATABASE_MIGRATION_REVIEW.md) |
| **DB-02** | **High** | Database / Constraints | `staff_qr_identities` uses a non-unique index `idx_staff_qr_staff_active` instead of a PostgreSQL partial unique index (`WHERE active = TRUE`), leaving the "one active QR per staff" invariant unenforced at the DB layer. | [DATABASE_MIGRATION_REVIEW.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/DATABASE_MIGRATION_REVIEW.md) |
| **DB-03** | **High** | Database / Immutability | `V23` defines `cash_handover_items.handover_id ... ON DELETE CASCADE` and `financial_ledger_entries.donation_id ... ON DELETE SET NULL`, violating strict financial record immutability. | [DATABASE_MIGRATION_REVIEW.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/DATABASE_MIGRATION_REVIEW.md) |
| **TEST-01** | **High** | QA / Verification | Local Docker Desktop daemon is not running (`npipe:////./pipe/dockerDesktopLinuxEngine` unavailable), so `V1`–`V23` could NOT be verified against an isolated PostgreSQL 18 instance (tested on H2 `MODE=PostgreSQL` only). | [DATABASE_MIGRATION_REVIEW.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/DATABASE_MIGRATION_REVIEW.md) |
| **SEC-02** | **Medium** | QR / Attribution | `PublicCollectionController.resolveStaffQr` returns all `ACTIVE` `publicVisible` projects regardless of `project_assignments`; while intentional per `DEC-004` ("donors can select the project"), this differs from staff cash assignment enforcement and should be explicitly confirmed. | [SECURITY_FINDINGS.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/SECURITY_FINDINGS.md) |
| **GIT-01** | **Medium** | Git Hygiene | Pre-existing unrelated whitespace diff in `WhatsAppWebhookService.java` and `audit/secret_scan_report.json` remain in the working tree and must be excluded before committing/merging `feat/mect-staff-collection-system`. | [PRODUCTION_READINESS_CHECKLIST.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/audit/mect-collection-readiness/PRODUCTION_READINESS_CHECKLIST.md) |

---

## 3. Audit Scope & Verification Status

- **AUDIT 1 (Git & Change Safety):** Completed. 11 modified tracked files + untracked collection files verified on `feat/mect-staff-collection-system`.
- **AUDIT 2 (Database & V23):** Static SQL & JPA mapping review completed; **PostgreSQL 18 container execution BLOCKED** (Docker Desktop stopped).
- **AUDIT 3 (Auth & Authz):** Completed across `SecurityConfig`, `JwtAuthenticationFilter`, `StaffCollectionController`, and `AdminCollectionController`.
- **AUDIT 4 (QR System):** Completed across `StaffAndProjectService`, `PublicCollectionController`, and `StaffCollectionController`.
- **AUDIT 5 (Financial Correctness):** Completed across `CollectionFinancialService` and `DonationLifecycleService`.
- **AUDIT 6 (Cashfree):** Static & test suite review completed (`CashfreeSecurityAndSchedulerUnitTests`, `CashfreePaymentGatewayIntegrationTests`).
- **AUDIT 7 (Frontend):** Inspected `/staff/login`, `/staff/dashboard`, `/admin/collection`, and `DonationJourney.tsx`.
- **AUDIT 8 (Automated Testing):** Existing test coverage audited; E2E UI & refund/overdraft/RBAC gaps documented.
- **AUDIT 9 (Documentation):** Inspected `docs/mect-collection/*`; pending board/owner decisions noted.

---

## 4. Recommended Next Step

Do **NOT** merge or deploy. Review the Critical and High findings in the linked reports, authorize targeted remediation on `feat/mect-staff-collection-system`, and start Docker Desktop to execute isolated PostgreSQL 18 migration rehearsal before final sign-off.
