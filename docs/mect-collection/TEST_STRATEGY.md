# MECT Collection Management System — Test Strategy

1. **Backend Integration & Security Tests (`StaffCollectionAccountabilityTests.java`):**
   - Staff creation (`MECT-ST-00001`), suspension (historical preservation), and RBAC (`ROLE_COLLECTION_STAFF` vs `ROLE_FINANCE_OFFICER` vs `ROLE_ADMIN`).
   - Project lifecycle (`DRAFT -> ACTIVE -> CLOSED`) and rejection of donations to `CLOSED` projects.
   - QR generation, validation, revocation, regeneration, and scan-does-not-create-donation invariant.
   - Cash collection lifecycle, multi-item handover, self-approval rejection (`403`), and discrepancy recording.
   - Online Cashfree donation with `staff_qr` + `collection_project_id` attribution, webhook verification, and duplicate-payment prevention.
   - Ledger invariants: `BigDecimal` precision, no double-counting across cash record -> handover -> bank deposit, unapproved expenses excluded from available project balance.
2. **Frontend Quality Gates & Playwright:**
   - `npm run check:confirm`, `npm run typecheck`, `npm run lint`, `npm run scan:secrets`, `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true npm run build`.
   - Playwright smoke tests for `/staff/login`, `/staff/dashboard`, `/admin/collection`, and `/donate?staff_qr=...`.
