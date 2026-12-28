# MECT Admin Payment Intelligence Report

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution` (commit `95859e5`)

## 1. Backend API & Access Control
- **Service (`AdminPaymentIntelligenceService.java`):**
  - Aggregates donation, payment (`payerUpiId`, `paymentMethodType`, `upiChannel`, `cfOrderId`, `providerOrderId`, `providerPaymentId`, `bankReference`, `paymentTimestamp`), donor details, staff attribution (`staffId`, `staffCode`, `staffName`), collection project (`projectCode`, `projectName`), programme, and purpose.
  - Records `ADMIN_UPI_SEARCH` and `ADMIN_PAYMENT_DETAIL_VIEWED` audit logs.
- **Controller (`AdminCollectionController.java`):**
  - `GET /api/v1/admin/collection/payment-intelligence` (supports `donationReference`, `payerUpiId`, `staffCode`, `projectCode`, `status`, `dateFrom`, `dateTo`)
  - `GET /api/v1/admin/collection/payment-intelligence/{donationReference}`
  - `GET /api/v1/admin/collection/reports/payment-intelligence.csv`
  - All three restricted with `@PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")`.
  - Also added `payerUpiId` and `bankReference` to `/admin/collection/ledger` and `/admin/collection/reports/ledger.csv`.

## 2. Admin UI (`src/app/admin/collection/page.tsx`, `src/lib/collection-api.ts`)
- Added **Payment Intelligence** tab with filters (`Donation Ref`, `Payer UPI ID`, `Staff Code`, `Project Code`, `Status`, `Date From`, `Date To`), **Export Payment Intelligence CSV**, desktop table + mobile card layout, and **Complete Payment Intelligence Record** modal displaying `Not provided by payment provider` when unavailable.

## 3. Verification Status
| Requirement | Status | Evidence |
|---|---|---|
| Admin search by `payerUpiId` & `donationReference` | **PASS** | `StaffCollectionAccountabilityTests.payerUpiCaptureAndAdminPaymentIntelligenceRbac` |
| Complete donation payment detail modal & CSV export | **PASS** | `admin/collection/page.tsx` + `payment-intelligence.csv` test |
| RBAC (`ROLE_COLLECTION_STAFF` & public endpoints blocked from `payerUpiId`) | **PASS** | `403` for `ROLE_COLLECTION_STAFF`; public `/payments/cashfree/verify` verified not to contain `payerUpiId`; live unauth returns `401` |
