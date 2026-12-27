# MECT Collection Management System — Confirmed Requirements

1. **Staff Capacity & Identity:** Unlimited staff accounts (`MECT-ST-00001`), each with individual login, role `ROLE_COLLECTION_STAFF`, and one active unique QR identity.
2. **QR Attribution:** Scannable QR opens `/donate?staff_qr=<opaque_token>`, validates staff attribution server-side, lets donor choose an active project, and never embeds personal/credential data or counts a scan as payment.
3. **Projects:** Dynamic projects (`MECT-PRJ-00001`) with lifecycle states (`DRAFT`, `PENDING_APPROVAL`, `ACTIVE`, `PAUSED`, `CLOSED`, `ARCHIVED`) and multi-staff assignments. Closed/inactive projects reject new donations.
4. **Collection Channels:** Cash (with multi-item handover & receiving-officer confirmation) and Online (Cashfree gateway with server-side webhook/API verification).
5. **Receipts:** Unique serialized receipt numbers generated only upon verified settlement/verification; clear distinction from payment initiation or handover acknowledgement; no unauthorized 80G claims.
6. **Financial Accountability:** `NUMERIC(12,2)` / `BigDecimal` arithmetic only; immutable ledger entries; separation of duties (no self-approval); project-wise & staff-wise reports and CSV exports.
