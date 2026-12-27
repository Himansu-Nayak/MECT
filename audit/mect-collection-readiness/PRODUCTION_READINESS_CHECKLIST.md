# MECT Collection System — Production Readiness Checklist (AUDIT 1–9)

**Branch:** `feat/mect-staff-collection-system`  
**Status:** **NO-GO** (Blocked by 1 Critical, 7 High findings, and unverified PostgreSQL 18 rehearsal)

| # | Gate / Requirement | Status | Evidence / Blocker |
|---|---|---|---|
| 1 | **AUDIT 1 — Git & Change Safety** | **PARTIAL / CAUTION** | Branch `feat/mect-staff-collection-system` verified; pre-existing unrelated diff in `WhatsAppWebhookService.java` and `audit/secret_scan_report.json` must be excluded before commit/merge (**GIT-01**). |
| 2 | **AUDIT 2 — V23 PostgreSQL 18 Rehearsal** | **BLOCKED** | Local Docker Desktop is stopped; only H2 `MODE=PostgreSQL` verified (**TEST-01**). |
| 3 | **AUDIT 2 — DB Constraints & Concurrency** | **FAIL** | Non-atomic `count()+1` code generation (**DB-01**), missing partial unique index on active QR (**DB-02**), and `ON DELETE CASCADE`/`SET NULL` on financial FKs (**DB-03**). |
| 4 | **AUDIT 3 — Backend RBAC & Authz** | **FAIL** | `AdminCollectionController` `GET` & CSV export endpoints lack `@PreAuthorize`, exposing financial/PII data to non-finance admin roles (**SEC-01**). |
| 5 | **AUDIT 4 — QR System Security** | **PASS (WITH NOTE)** | Opaque SHA-256 hashed tokens, revocation/regeneration, and scan non-mutation verified; confirm whether QR public project list should include unassigned projects (**SEC-02**). |
| 6 | **AUDIT 5 — Financial Correctness** | **FAIL** | Refunds do not post to `financial_ledger_entries` & partial refunds break summaries (**FIN-01**); expenses can overdraw project balance (**FIN-02**); `verifyCashCollection` can bypass `CashHandover` (**FIN-03**). |
| 7 | **AUDIT 6 — Cashfree Webhook & Refunds** | **PARTIAL** | HMAC signature, timestamp tolerance, and multi-attempt verification pass in tests; refund-to-ledger integration missing (**FIN-01**, **TEST-02**). |
| 8 | **AUDIT 7 — Frontend UI E2E** | **INCOMPLETE** | Build (`62/62`) & `8/8` smoke passed; full authenticated E2E flows on `/staff/*`, `/admin/collection`, and `/donate?staff_qr=...` not yet executed (**TEST-05**). |
| 9 | **AUDIT 8 — Automated Test Suite** | **PARTIAL** | `179/179` H2 tests pass, but critical security/financial/concurrency tests are missing (**TEST-02..04**). |
| 10 | **AUDIT 9 — Documentation & Board Decisions** | **PENDING OWNER** | `docs/mect-collection/IMPLEMENTATION_STATUS.md` notes Trust Board sign-off is still required for initial production project definitions (Hanuman Murti, M. Skhiya Setu, General Donations) and expense approval thresholds. |

## Required Actions Before Merge / Deployment
1. Fix **FIN-01**, **SEC-01**, **FIN-02**, **FIN-03**, **DB-01**, **DB-02**, and **DB-03** (via `V24` migration + service/controller updates).
2. Add missing backend integration tests (**TEST-02**, **TEST-03**, **TEST-04**) and authenticated Playwright E2E tests (**TEST-05**).
3. Start Docker Desktop and verify `V1`–`V24` against `postgres:18-alpine` (**TEST-01**).
4. Exclude `WhatsAppWebhookService.java` and `audit/secret_scan_report.json` when staging commits (**GIT-01**).
5. Obtain owner sign-off on **SEC-02** and initial production project seed values.
