# DEPLOYMENT READINESS PLAN (PHASE 5)

> **Authorization Notice:** Planning document only. Zero production operations have been executed.

## 1. Intended Release Scope (Frontend-Only)
- **Target Service:** `mect-frontend:production` (`127.0.0.1:3001:3000` in `compose.production.yaml` on Hostinger KVM 4 VPS).
- **Application Files (Subject to Owner Scope Approval):**
  - Category A: `src/components/sections/EducationalInstitutionsSection.tsx`, `src/app/page.tsx`
  - Category D (Separate Feature): `src/components/sections/CinematicHero.tsx`, `public/images/hero/mect-institutional-delegation-01.jpg`, `public/images/hero/mect-institutional-reception-02.jpg`

## 2. Dependencies & Environment Requirements
- Zero new npm dependencies added (`package.json` and `package-lock.json` unchanged).
- Existing `.env.production` on VPS and `mect-backend:production` / `mect-postgres` remain untouched.

## 3. Production Backup & Rollback Strategy (`MECT_DEPLOYMENT_ROLLBACK_PLAN.md`)
1. Before rebuilding `mect-frontend`, tag the currently running live image:
   `docker tag mect-frontend:production mect-frontend:rollback-2a86100`
2. **Rollback:** If any regression occurs, restore the previous image tag and recreate only `mect-frontend` (`--no-deps --no-build`), and reset `/opt/mect/frontend` checkout to `2a86100`.

## 4. Deployment Preconditions
1. Explicit owner sign-off on `OWNER_DECISION_REGISTER.md` (including Category D hero photos inclusion).
2. Clean, committed, pushed state on `feat/complete-website-redefinition-and-deduplication` (excluding `scripts/__pycache__/` and local audit artifacts if not desired in repo).
3. Verify `mect-backend` and `mect-postgres` are `(healthy)` before rebuilding `mect-frontend`.

## 5. Database Migrations & Service Impact
- **Database Migrations:** None (`0` schema or data changes).
- **Container Impact:** Rebuild/restart **only** `mect-frontend` (`docker compose -f compose.production.yaml --env-file .env.production build mect-frontend && docker rm -f mect-frontend && docker compose up -d --no-deps mect-frontend`).

## 6. Health Checks, Smoke Tests & Post-Deployment Verification
- `docker ps` confirms `mect-frontend` `(healthy)`.
- Live HTTP `200` checks on `https://mect.org.in/`, `/campaigns`, `/campaigns/hanuman-murti`, `/donate`, `/governance-transparency`.
- Visual spot-check of `#hero` carousel and `#educational-institutions` tree on desktop and mobile.
