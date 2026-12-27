# MECT Historical Donation Attribution Reconciliation Report

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution`
**Database Inspected (Read-Only):** `mect_db` on `mect-postgres` (`200.97.161.128`)

---

## 1. Policy & Safety Principles

- **Zero Fabrication / Zero Guessing:** Historical donations are NEVER attributed by donor name, email, phone number, amount, or date alone.
- **Immutability Preserved:** Existing `donations` financial amounts/statuses and existing `financial_ledger_entries` rows are never deleted or overwritten.
- **Auditability (`V26`):** `historical_attribution_reconciliations` records `donation_id`, `donation_reference`, previous/new `staff_id`, `project_id`, `qr_id`, `evidence_source`, `evidence_reference`, `reason`, `reconciled_by`, and `reconciled_at`, with uniqueness constraint `uq_hist_recon_donation_evidence` for idempotency.

---

## 2. Production Read-Only Discovery Findings

Read-only SQL inspection of `mect_db` established the exact historical state:

| Table / Query | Observed Count / State |
|---|---|
| `donations` (`EXPIRED GATEWAY_CHECKOUT`) | `33` (`0` staff, `0` project) |
| `donations` (`PENDING_VERIFICATION SBI_DIRECT`) | `8` (`0` staff, `0` project) |
| `donations` (`SUCCESSFUL GATEWAY_CHECKOUT`) | `10` (`0` staff, `0` project) |
| `collection_projects` | `0` rows |
| `staff_profiles` | `1` row (`id=1`, `MECT-ST-00001`, `ACTIVE`) |
| `staff_qr_identities` | `2` rows (`qr_id=1 active=f`, `qr_id=2 active=t`) |
| `financial_ledger_entries` | `2` rows (`MECT-LDG-2026-C3A335` for donation `53` ₹1.00; `MECT-LDG-2026-B93429` for donation `52` ₹1.00; both `ONLINE_DONATION_VERIFIED`, `staff_id = NULL`, `project_id = NULL`) |

### Inspecting the 10 Historical `SUCCESSFUL` Donations

The 10 historical `SUCCESSFUL` donations are:
- `MECT-DON-2026-AF3AC0`
- `MECT-DON-2026-225083`
- `MECT-DON-2026-0AA345`
- `MECT-DON-2026-A8D7A9`
- `MECT-DON-2026-B99BE1`
- `MECT-DON-2026-67436A`
- `MECT-DON-2026-3D6FEC`
- `MECT-DON-2026-1FBBE2`
- `MECT-DON-2026-CFB755`
- `MECT-DON-2026-54E195`

Inspection of `audit_logs` for `DONATION_INITIATED` showed details containing only `Programme=..., Amount=..., Provider=CASHFREE` with no QR token, staff code, or project code recorded. Furthermore, `collection_projects` currently contains `0` rows in production.

---

## 3. Classification & Reconciliation Disposition

- **Verifiably Attributable Historical Donations:** `0`
- **Unverifiable Historical Donations:** `10` (`UNVERIFIABLE` — no QR token, `staff_qr_id`, or project evidence exists in `donations`, `payments`, or `audit_logs`; cannot be safely guessed).
- **Ledger Entries (`MECT-DON-2026-AF3AC0`, `MECT-DON-2026-225083`):** Already present 1:1 (`MECT-LDG-2026-C3A335`, `MECT-LDG-2026-B93429`); the remaining 8 pre-date V23 collection ledger integration (`UNVERIFIABLE_ATTRIBUTION_MISSING_LEDGER` / historical pre-collection baseline; no automatic backfill executed without owner authorization).
- **Forward Prevention Implemented:**
  1. `DonationLifecycleService.initiateDonation` now logs `Staff=` and `Project=` in `DONATION_INITIATED` `audit_logs`.
  2. `V26__QrAttributionLedgerAndReconciliationHardening` adds `uq_ledger_one_verified_online_per_donation` (PostgreSQL) and `historical_attribution_reconciliations`.
  3. `HistoricalReconciliationService` provides `GET /api/admin/collection/reconciliation/dry-run` and `POST /api/admin/collection/reconciliation/execute` (restricted to `SUPER_ADMIN`, `TRUSTEE`, `ADMIN`, `FINANCE_OFFICER`) for future evidence-backed reconciliations.
