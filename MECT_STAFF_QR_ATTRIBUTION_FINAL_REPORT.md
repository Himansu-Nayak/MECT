# MECT Staff QR Donation Attribution — Final Engineering, Reconciliation & Release Report

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution` (PR #5)
**Production Website:** `https://mect.org.in`
**Commits:** `dad4270`, `1a2a945`, `65ee479`, `b42d828`

---

## 1. Executive Summary

The MECT Staff QR Donation Attribution pipeline has been diagnosed, repaired, hardened at the database/service/UI layers, tested locally, rehearsed against PostgreSQL 18, and deployed to production (`/opt/mect`).

---

## 2. Implemented Changes

1. **Frontend Cashfree & Ledger Attribution (`src/lib/portal-api.ts`, `src/lib/collection-api.ts`, `src/app/admin/collection/page.tsx`):**
   - `initiateCashfreeOrder` forwards `staffQrToken` and `collectionProjectCode` on `POST /payments/cashfree/create-order`.
   - `LedgerFilterParams` and `src/app/admin/collection/page.tsx` add `donationReference` filtering and display `donationReference`, `projectName`/`projectCode`, and `staffName`/`staffCode`/`staffId` in the Admin Financial Ledger table.
2. **Backend Ledger, CSV Export & Audit Logging (`AdminCollectionController.java`, `CollectionFinancialService.java`, `DonationLifecycleService.java`):**
   - `GET /api/v1/admin/collection/ledger` and `GET /api/v1/admin/collection/reports/ledger.csv` accept `donationReference` filter and expose `donationReference`, `projectName`, `staffId`, `staffCode`, `staffName`.
   - `DonationLifecycleService.initiateDonation` records `Staff=` and `Project=` in `DONATION_INITIATED` `audit_logs`.
3. **Database Hardening & Historical Reconciliation (`V26__QrAttributionLedgerAndReconciliationHardening.java`, `HistoricalAttributionReconciliation.java`, `HistoricalReconciliationService.java`):**
   - `V26` creates PostgreSQL partial unique index `uq_ledger_one_verified_online_per_donation` on `financial_ledger_entries(donation_id) WHERE event_type = 'ONLINE_DONATION_VERIFIED' AND donation_id IS NOT NULL`, plus `historical_attribution_reconciliations` audit table with `uq_hist_recon_donation_evidence`.
   - `GET /api/v1/admin/collection/reconciliation/dry-run` and `POST /api/v1/admin/collection/reconciliation/execute` (restricted to `SUPER_ADMIN`, `TRUSTEE`, `ADMIN`, `FINANCE_OFFICER`) provide idempotent, evidence-backed reconciliation without ever guessing from donor name/phone/email/amount.

---

## 3. Verification Matrix

| Check | Status | Evidence / Scope |
|---|---|---|
| Backend Maven Suite (`mvn -f backend/pom.xml test`) | **PASS** | `188` tests run, `0` failures, `0` errors, `0` skipped (includes `cashfreeQrAttributionEndToEndAndLedgerDonationReferenceFilterAndCsv` & `historicalReconciliationDryRunExecuteAndRbac` with mocked Cashfree gateway) |
| Frontend TypeScript (`npm run typecheck`) | **PASS** | Exit code `0` |
| Frontend ESLint (`npm run lint`) | **PASS** | `0` errors (`10` pre-existing warnings in unrelated `.claude/worktrees` files) |
| Secret Scan (`npm run scan:secrets`) | **PASS** | Exit code `0`, `0` secrets in commit history or tracked files |
| Next.js Production Build (`npm run build`) | **PASS** | Exit code `0`, `62/62` static pages generated |
| PostgreSQL 18 `V26` Rehearsal (`mect_rehearsal_v26`) | **PASS** | Cloned from `pg_dump` backup `/opt/mect/backups/mect_db_pre_qr_v26_20261227_202754.sql`, applied `uq_ledger_one_verified_online_per_donation` & `historical_attribution_reconciliations`, dropped disposable DB |
| Production Deployment (`/opt/mect`) | **PASS** | `mect-backend` & `mect-frontend` healthy; Flyway `v26` applied (`00:00.030s`, `success=t`); `Started MahavirTrustBackendApplication in 12.896 seconds` |
| Live HTTPS & RBAC (`https://mect.org.in`) | **PASS** | `/donate` (`200`), `/admin/collection` (`200`), `/api/v1/public/collection/projects` (`200`), `/api/v1/admin/collection/ledger` unauth (`401`), `/api/v1/admin/collection/reconciliation/dry-run` unauth (`401`) |
| Historical Production Attribution Auto-Backfill | **NOT APPLICABLE** | `0` of `10` historical `SUCCESSFUL` donations had QR/staff/project evidence in `audit_logs` (`UNVERIFIABLE`); `0` guesses applied |
| Live Real-Money Cashfree Checkout in Automated Test | **BLOCKED** | Not executed as unattended real-money gateway test; Cashfree verification flow tested with mocked `CashfreePaymentGatewayService` in `StaffCollectionAccountabilityTests` |

---

## 4. Accompanying Reports

- [MECT_QR_ATTRIBUTION_BASELINE_REPORT.md](MECT_QR_ATTRIBUTION_BASELINE_REPORT.md)
- [MECT_HISTORICAL_DONATION_RECONCILIATION_REPORT.md](MECT_HISTORICAL_DONATION_RECONCILIATION_REPORT.md)
