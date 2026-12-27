# MECT Collection Management System — Technical Architecture (Phase One)

## Domain Boundaries (Modular Monolith inside `mahavir-backend`)
1. **Identity & Staff Management (`/api/v1/admin/staff`, `/api/v1/staff/me`):**
   - `StaffProfile` linked `1:1` to `AdminUser` (`ROLE_COLLECTION_STAFF`).
   - Permanent, non-reusable `staff_code` (`MECT-ST-00001`, sequence-backed).
   - Activation/suspension preserves all historical collections, attributions, and audit logs.
2. **Project Management (`/api/v1/admin/projects`, `/api/v1/public/projects`):**
   - `CollectionProject` (`MECT-PRJ-00001`) with lifecycle `DRAFT -> PENDING_APPROVAL -> ACTIVE -> PAUSED -> CLOSED -> ARCHIVED`.
   - `ProjectAssignment` (`M:N` between `StaffProfile` and `CollectionProject`).
   - Optional `programme_id` link to `donation_programmes` for unified public/online Cashfree settlement.
3. **Staff QR Identity (`/api/v1/admin/staff/{id}/qr`, `/api/v1/staff/qr`, `/api/v1/public/qr/{token}`):**
   - One active `StaffQrIdentity` per staff member (`token_hash` SHA-256 stored; opaque URL `/donate?staff_qr=<token>`).
   - Revocation & regeneration preserve historical `QRTokenHistory` attribution while rejecting future scans of revoked tokens.
   - QR scan alone never records or confirms a donation.
4. **Cash Collection & Handover (`/api/v1/staff/cash-collections`, `/api/v1/staff/handovers`, `/api/v1/admin/handovers`):**
   - `CashCollection` lifecycle: `RECORDED -> SUBMITTED -> UNDER_VERIFICATION -> VERIFIED | REJECTED`.
   - `CashHandover` lifecycle: `DRAFT -> SUBMITTED -> RECEIVED | DISPUTED -> RECONCILED`.
   - Enforces separation of duties: submitting staff cannot verify or approve their own collections or handovers (`403 Forbidden`).
5. **Online Donations with Staff & Project Attribution:**
   - Reuses existing `DonationLifecycleService` + `CashfreePaymentGatewayService` (`POST /payments/cashfree/create-order`, webhook + server-side `verifyCashfreeOrderStatus`).
   - Stores `staff_id`, `staff_qr_id`, and `collection_project_id` on `donations` without trusting frontend redirect flags.
6. **Immutable Financial Ledger, Expenses & Reconciliation (`/api/v1/admin/ledger`, `/api/v1/admin/expenses`, `/api/v1/admin/deposits`):**
   - Append-only `financial_ledger_entries` (no silent updates/deletes; corrections via reversal entries).
   - Distinct measures: Recorded, Verified, Physically Received, Bank Deposited, Reconciled, Approved Expenses, Refunds/Adjustments, Available Project Balance.
   - `ProjectExpense` separates submission from Finance/Admin approval; unapproved expenses never reduce available project balance.
