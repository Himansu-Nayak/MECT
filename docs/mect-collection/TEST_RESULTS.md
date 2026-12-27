# MECT Collection Management System — Test Results

## Backend (`mvn -f backend/pom.xml test`)
- **Result:** **PASS** — `Tests run: 179, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- **Dedicated Integration & Security Suite (`StaffCollectionAccountabilityTests`):**
  - Staff registration (`MECT-ST-00001`) + automatic QR issuance + suspension preserving historical records.
  - Project lifecycle (`ACTIVE` vs `CLOSED`), staff assignment enforcement (`403` for unassigned staff), and `400 Bad Request` rejection for online donations to `CLOSED` projects.
  - Public QR resolution (`GET /public/collection/qr/{token}`), scan-does-not-create-donation invariant, QR regeneration invalidating old token (`404`), and QR PNG download (`image/png`).
  - Cash collection lifecycle (`RECORDED/SUBMITTED -> UNDER_VERIFICATION -> VERIFIED`), unique receipt number (`MECT-CR-...`), separation-of-duties (`403` on self-approval of cash or expense), and multi-item handover.
  - Online Cashfree attribution + verified settlement (`2500.00`) + cash verified (`1500.00`) = `4000.00` without double counting; unapproved expense (`400.00`) excluded from `availableProjectBalance` until Finance Officer approval (`3600.00`).
  - Bank deposit recording & CSV ledger export (`/admin/collection/reports/ledger.csv`).

## Frontend Quality Gates
- `npm run check:confirm`: **PASS** (`0` unresolved `{{CONFIRM: ...}}` markers)
- `npm run typecheck` (`tsc --noEmit`): **PASS** (`0` errors)
- `npx eslint` on all modified frontend files: **PASS** (`0` errors, `0` warnings)
- `npm run scan:secrets`: **PASS** (`0` secrets in commit history or tracked working tree)
- `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true npm run build`: **PASS** (`62/62` static pages generated, including `/staff/login`, `/staff/dashboard`, `/admin/collection`)
