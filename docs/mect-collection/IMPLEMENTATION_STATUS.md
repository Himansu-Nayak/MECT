# MECT Collection Management System — Implementation Status

- **Branch:** `feat/mect-staff-collection-system` (uncommitted locally, production freeze respected)
- **Implemented & Verified:**
  - Flyway migration `V23__staff_collection_and_accountability_schema.sql` (`staff_profiles`, `collection_projects`, `project_assignments`, `staff_qr_identities`, `cash_collections`, `cash_handovers`, `cash_handover_items`, `project_expenses`, `bank_deposits`, `financial_ledger_entries`, and `donations` attribution columns).
  - `Role.ROLE_COLLECTION_STAFF` + `/staff/**` Spring Security RBAC.
  - `StaffAndProjectService` (staff registration `MECT-ST-00001`, suspension preserving history, project lifecycle `DRAFT`..`ARCHIVED`, staff-project assignments, SHA-256 hashed opaque QR tokens, ZXing PNG rendering, QR revocation/regeneration).
  - `CollectionFinancialService` (cash collection lifecycle, multi-item cash handover, discrepancy tracking, separation-of-duties enforcement, expense submission & approval, bank deposit & reconciliation, immutable `financial_ledger_entries`, CSV ledger export).
  - `DonationLifecycleService` & `InitiateDonationRequest` extension (online Cashfree QR + project attribution, closed-project rejection, idempotent `ONLINE_DONATION_VERIFIED` ledger posting).
  - Controllers: `PublicCollectionController`, `StaffCollectionController`, `AdminCollectionController`.
  - Frontend: `/staff/login`, `/staff/dashboard`, `/admin/collection`, `/admin` link, and `/donate?staff_qr=...` attribution & project selector in `DonationJourney.tsx`.
- **Remaining / Pending Business Decisions:**
  - Initial production project seed definitions (e.g., exact descriptions, targets, and dates for Hanuman Murti / M. Skhiya Setu / General Donations) and expense approval thresholds require Trust Board sign-off before production seeding.
  - Live production deployment awaits explicit owner authorization.
