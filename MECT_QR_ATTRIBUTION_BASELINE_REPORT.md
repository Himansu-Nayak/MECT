# MECT Staff QR Donation Attribution — Baseline Report

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution` (PR #5, base `be89798d9b81bd21899448de64062e3e5e4b4789`, head `65ee479`)
**Production Domain:** `https://mect.org.in`
**Author:** MECT Engineering Audit

---

## 1. Current Architecture

The MECT Staff QR Donation Attribution pipeline spans:

1. **Public QR Entry (`src/components/donation/DonationJourney.tsx`):**
   - Reads `staff_qr` from URL query parameters (`searchParams.get("staff_qr")`).
   - Calls `resolveStaffQrToken(staffQrParam)` (`GET /api/public/collection/qr/{token}`), receiving staff identity (`staffCode`, `staffName`, `designation`) and eligible assigned active public projects (`projects`).
   - Auto-selects the project if exactly 1 eligible project exists; requires donor selection if multiple exist.
2. **Frontend Checkout Helpers (`src/lib/portal-api.ts` & `/api/donations/claim`):**
   - `initiateCashfreeOrder(payload, token)` (`src/lib/portal-api.ts:510–545`) sends `POST /api/donations/cashfree/create-order` with `staffQrToken` and `collectionProjectCode`.
   - `handlePaymentSubmit` (`DonationJourney.tsx:385–415`) sends `POST /api/donations/claim` (SBI/UPI manual transfer) with `staffQrToken` and `collectionProjectCode`.
3. **Backend Attribution & Payment Lifecycle (`DonationLifecycleService.java`):**
   - `initiateDonation(...)` (`lines 215–315`) invokes `applyStaffAndProjectAttribution(donation, req.staffQrToken(), req.collectionProjectCode())` (`lines 1652–1686`).
   - `validateActiveQrToken(staffQrToken)` verifies the token exists, is `active = true`, `revokedAt == null`, and the linked `StaffProfile` is `ACTIVE`.
   - `validateStaffAssignedToProject(staff, project)` verifies an active assignment (`unassignedAt IS NULL`) exists for `(staff, project)`, and `CollectionProject` is `ACTIVE` and `publicVisible = true`.
   - `confirmSuccessfulPaymentInternal(...)` (`lines 760–817`) and `verifyCashfreeOrderStatus(...)` (`lines 380–445`) mark `Donation` & `Payment` `SUCCESSFUL`, call `collectionFinancialService.recordVerifiedOnlineDonationToLedger(donation, actor)`, and issue the receipt.
4. **Financial Ledger & Reporting (`CollectionFinancialService.java`, `AdminCollectionController.java`, `src/app/admin/collection/page.tsx`):**
   - `FinancialLedgerEntry` links `donation`, `staff`, and `project`.
   - `GET /api/admin/collection/ledger` returns `projectCode`, `projectName`, `staffId`, `staffCode`, `staffName`.
   - `src/app/admin/collection/page.tsx` renders staff and project columns in the Admin Financial Ledger table.

---

## 2. Confirmed Root Causes & Existing PR #5 Fixes

1. **Cashfree Payload Stripping (Fixed in PR #5 commit `dad4270`):**
   - Previously, `initiateCashfreeOrder` in `src/lib/portal-api.ts` reconstructed the JSON request body without `staffQrToken` and `collectionProjectCode`, causing Cashfree donations initiated from a staff QR URL to persist `staff_id = NULL` and `collection_project_id = NULL`.
   - PR #5 (`dad4270`) added `staffQrToken` and `collectionProjectCode` to `initiateCashfreeOrder`.
2. **Admin Ledger Staff/Project Display (Fixed in PR #5 commits `1a2a945` & `65ee479`):**
   - `AdminCollectionController.java` (`lines 958–966`) added `projectName`, `staffId`, `staffName` to `/admin/collection/ledger` responses, and `src/app/admin/collection/page.tsx` (`lines 345–352`) updated the ledger table UI.

---

## 3. Remaining Gaps Identified

1. **Ledger `donationReference` Visibility, Filtering & CSV Export Completeness:**
   - `GET /admin/collection/ledger` and `CollectionFinancialService.getFilteredLedgerEntries(...)` do not yet expose `donationReference` or support filtering by `donationReference`.
   - `CollectionFinancialService.exportFilteredLedgerCsv(...)` outputs `EntryReference,EventType,Amount,Currency,SourceAccount,DestinationAccount,ProjectCode,StaffCode,Actor,CreatedAt,Notes` and omits `DonationReference`, `ProjectName`, `StaffName`, and `StaffId`.
2. **Database-Level Ledger Uniqueness for Online Donations (`V26`):**
   - `V24__CollectionHardeningAndImmutability.java` enforces `uq_staff_qr_one_active_per_staff` and FK constraints, but lacks a PostgreSQL partial unique index preventing duplicate `ONLINE_DONATION_VERIFIED` ledger rows per `donation_id` under concurrent gateway/webhook calls.
3. **Historical Donation Attribution Auditability & Reconciliation:**
   - Read-only inspection of production `mect_db` (`mect-postgres`) showed:
     - `donations`: `33` `EXPIRED GATEWAY_CHECKOUT`, `8` `PENDING_VERIFICATION SBI_DIRECT`, `10` `SUCCESSFUL GATEWAY_CHECKOUT` — all with `staff_id = NULL`, `collection_project_id = NULL`.
     - `collection_projects`: `0` rows in production.
     - `staff_profiles`: `1` staff (`id=1`, `MECT-ST-00001`, `ACTIVE`), `2` QR rows (`qr_id=1 active=f`, `qr_id=2 active=t`).
     - `financial_ledger_entries`: `2` `ONLINE_DONATION_VERIFIED` rows (donations `52` and `53`, ₹1.00 each, `staff_id = NULL`, `project_id = NULL`).
     - `audit_logs`: `DONATION_INITIATED` entries record only `Programme=..., Amount=..., Provider=CASHFREE` without QR token/staff/project evidence.
   - Because no authoritative QR/project attribution evidence exists for the 10 historical `SUCCESSFUL` donations, none can be guessed or auto-attributed (`UNVERIFIABLE`). An explicit `HistoricalReconciliationService` + `historical_attribution_reconciliations` audit table + dry-run/execute endpoints are needed for safe, auditable reconciliation when verifiable evidence exists, and `DONATION_INITIATED` audit logs should record `Staff=` and `Project=` going forward.
4. **End-to-End Automated Test Coverage:**
   - Automated tests in `StaffCollectionAccountabilityTests.java` and Playwright E2E need explicit assertions covering Cashfree attribution end-to-end (including webhook idempotency, ledger `donationReference` filtering, CSV export columns, and historical reconciliation RBAC/dry-run).

---

## 4. Security & Deployment Risks

- **Attribution Tampering Risk:** Mitigated on backend via `applyStaffAndProjectAttribution` (ignores client-supplied staff IDs; resolves only from active `staffQrToken` and verifies active `StaffProjectAssignment` + `ACTIVE` `publicVisible` project).
- **Historical Data Risk:** Must never alter/delete historical financial records or infer attribution from donor name/phone/email/amount/date.
- **Production Deployment Risk:** Pre-deploy `pg_dump` backup + isolated `V26` migration rehearsal on PostgreSQL 18.2 required before deploying `/opt/mect`.
