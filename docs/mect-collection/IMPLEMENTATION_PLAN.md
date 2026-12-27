# MECT Collection Management System — Implementation Plan

- **P0 — Foundation (Migration `V23__staff_collection_and_accountability_schema.sql`):**
  - `Role.ROLE_COLLECTION_STAFF`, `SecurityConfig` `/staff/**` protection.
  - `StaffProfile`, `CollectionProject`, `ProjectAssignment`, `StaffQrIdentity` + services & admin/staff/public endpoints.
- **P1 — Core Collection & Attribution:**
  - Extend `Donation` (`staff_id`, `staff_qr_id`, `collection_project_id`) & Cashfree initiation/verification for QR attribution.
  - `CashCollection`, `CashHandover`, `CashHandoverItem` with separation-of-duties enforcement.
  - Verified receipt generation for cash collections via existing OpenPDF receipt service / unique sequence.
- **P2 — Financial Ledger, Expenses, Bank Deposits & Reports:**
  - `FinancialLedgerEntry` (immutable append-only), `BankDeposit`, `ProjectExpense`.
  - Staff-wise, project-wise, daily/monthly, handover, deposit, expense, and ledger summary reports + CSV export.
- **P3 — Frontend Dashboards & Public QR Donation Flow:**
  - `/staff/login` & `/staff/dashboard` (personal QR download, assigned projects, cash collection entry, handover submission, collection history).
  - `/admin/collection` (staff management, project lifecycle, QR management, handover verification, expense approval, bank deposits, financial ledger & CSV reports).
  - `/donate?staff_qr=...` attribution banner + active project selector integrated into `DonationJourney`.
- **P4 — Comprehensive Testing & Verification:**
  - JUnit/MockMvc backend integration & security/invariant tests (`mvn -f backend/pom.xml test`).
  - Frontend `typecheck`, `lint`, `scan:secrets`, `next build`, and Playwright E2E checks.
