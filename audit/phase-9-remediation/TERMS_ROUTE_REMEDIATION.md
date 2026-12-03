# Terms Route & Prefetch Remediation — Phase 9

**Severity:** P3  
**Status:** **FIXED & RE-TESTED LOCALLY** (Requires future frontend deployment to take effect in production)

---

## 1. Root Cause

Phase 8 observed `404` Next.js prefetch requests to `/terms-and-conditions?_rsc=...` on `/register`, `/portal/dashboard`, `/portal/receipts`, and `/admin/login`.
Source search (`git grep -n "terms-and-conditions" src/`) located 3 references to `/terms-and-conditions` and 1 reference to `/privacy-policy` (actual routes are `/terms` and `/privacy`):
- `src/app/login/page.tsx:129` (`/terms-and-conditions`)
- `src/app/register/page.tsx:131` (`/terms-and-conditions`)
- `src/components/auth/ProgressiveDonorAuth.tsx:769` (`/terms-and-conditions`)
- `src/components/auth/ProgressiveDonorAuth.tsx:773` (`/privacy-policy`)

---

## 2. Implemented Correction & Verification

- Updated all 3 `/terms-and-conditions` links to `/terms` and `/privacy-policy` to `/privacy`.
- Verified `/terms`, `/privacy`, and `/admin/login` return `HTTP 200` with `0` `404` prefetch errors.
