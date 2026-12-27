# MECT Collection System — Final Pre-Merge Checklist

**Branch:** `feat/mect-staff-collection-system`

| # | Gate / Verification | Status | Evidence / Notes |
|---|---|---|---|
| 1 | **PostgreSQL 18.2 Fresh Install (`V1`–`V24`)** | **PASS** | `3/3` `StaffCollectionAccountabilityTests` on `localhost:55432/mect_rehearsal` |
| 2 | **PostgreSQL 18.2 Staged Upgrade (`V23 -> V24`)** | **PASS** | Populated `mect_v23_upgrade`: 0 records lost, `ON DELETE RESTRICT` enforced, `uq_staff_qr_one_active_per_staff` enforced, `MECT-ST-00002` & `MECT-PRJ-00002` generated |
| 3 | **PostgreSQL 18.7 Exact Patch Verification** | **NOT TESTED** | Local Windows PG is `18.2` and Docker Desktop is stopped (production uses `postgres:18-alpine` 18.7) |
| 4 | **Full Backend Maven Suite** | **PASS** | `mvn -f backend/pom.xml test`: `181` run, `0` failures, `0` errors, `0` skipped, exit code `0` |
| 5 | **Cashfree Fixture & Signature Tests** | **PASS** | `CashfreePaymentGatewayIntegrationTests` + `CashfreeSecurityAndSchedulerUnitTests`: `7/7` passed, exit code `0` |
| 6 | **Live Cashfree Sandbox Checkout** | **BLOCKED** | Sandbox credentials (`CASHFREE_APP_ID`, `CASHFREE_SECRET_KEY`, `CASHFREE_WEBHOOK_SECRET`) unavailable locally |
| 7 | **Authenticated Playwright E2E** | **PASS (15/15 non-gateway)** | `15 PASS`, `1 BLOCKED` (`C2` live sandbox checkout), `0 FAIL`, exit code `0` |
| 8 | **`npm run check:confirm`** | **PASS** | `0` unresolved markers, exit code `0` |
| 9 | **`npm run typecheck`** | **PASS** | `tsc --noEmit`, `0` errors, exit code `0` |
| 10 | **ESLint on Modified Frontend Files** | **PASS** | `0` errors, exit code `0` |
| 11 | **`npm run scan:secrets`** | **PASS** | `0` secrets in history/tracked files (run prior to final report edits; `audit/secret_scan_report.json` preserved untouched thereafter) |
| 12 | **Production Frontend Build** | **PASS** | `62/62` static pages, exit code `0` |
| 13 | **Git Hygiene (`git diff --check`)** | **PASS** | Exit code `0`; `WhatsAppWebhookService.java` and `audit/secret_scan_report.json` preserved |

---

## Owner Merge Readiness Assessment

**Verdict:** **READY FOR OWNER MERGE APPROVAL (to `main`)** with the following explicit production prerequisites before any production deployment:

1. **Stage & Commit Exclusions:** Stage only the MECT Collection feature files; explicitly exclude `backend/.../WhatsAppWebhookService.java` and `audit/secret_scan_report.json`.
2. **Production PostgreSQL 18.7 Backup & Upgrade Check:** Take a verified `pg_dump` backup on the VPS before running `V23 -> V24` on `mect-postgres` (18.7-alpine).
3. **Cashfree Production/Sandbox Smoke Verification:** Verify live Cashfree order creation and signed webhook delivery using authorized credentials in staging/production after deployment.
4. **Trust Board Content & Policy Sign-Off:** Confirm initial production project records (Hanuman Murti, M. Skhiya Setu, General Donations) and whether public QR donations should display all active public projects (`SEC-02`) or only staff-assigned projects.
