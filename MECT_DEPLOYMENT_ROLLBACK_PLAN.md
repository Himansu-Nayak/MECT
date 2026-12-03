# MECT DEPLOYMENT & ROLLBACK PLAN (PHASE 30)

**Target Production:** `https://mect.org.in/` (Hostinger KVM 4 VPS — `200.97.161.128`)  
**Scope:** Frontend-only release (`mect-frontend:production`). Zero backend (`mect-backend`), database (`mect-postgres`), or co-tenant (`oho-tech`) changes.

---

## 1. DEPLOYMENT PREREQUISITES

1. Explicit owner sign-off on `MECT_OWNER_ACCEPTANCE_CHECKLIST.md`.
2. Commit and push all verified consolidation changes on `feat/complete-website-redefinition-and-deduplication` to `origin`.
3. Confirm `mect-backend` and `mect-postgres` are healthy on the VPS before rebuilding `mect-frontend`.

---

## 2. CONTROLLED DEPLOYMENT PROCEDURE (ON APPROVAL ONLY)

1. Sync `/opt/mect/frontend` to the approved release commit SHA on `feat/complete-website-redefinition-and-deduplication`.
2. Tag the current running `mect-frontend:production` image as `mect-frontend:rollback-a1272e0` before rebuilding:
   ```bash
   docker tag mect-frontend:production mect-frontend:rollback-a1272e0
   ```
3. Rebuild and restart **only** `mect-frontend`:
   ```bash
   cd /opt/mect
   docker compose -f compose.production.yaml --env-file .env.production build mect-frontend
   docker rm -f mect-frontend
   docker compose -f compose.production.yaml --env-file .env.production up -d --no-deps mect-frontend
   ```
4. Verify live health (`https://mect.org.in/`, `/governance-transparency`, `/donate`, `/contact`, `/memories-gallery`, mobile sticky header & drawer).

---

## 3. IMMEDIATE ROLLBACK PROCEDURE

If any regression, broken route, or unexpected behavior occurs after deployment:

1. Restore the previous frontend image tag (`mect-frontend:rollback-a1272e0`) and recreate the container:
   ```bash
   cd /opt/mect
   docker tag mect-frontend:rollback-a1272e0 mect-frontend:production
   docker rm -f mect-frontend
   docker compose -f compose.production.yaml --env-file .env.production up -d --no-deps --no-build mect-frontend
   ```
2. Revert `/opt/mect/frontend` checkout to the previous commit (`a1272e0`):
   ```bash
   git -C /opt/mect/frontend checkout a1272e0fa2b62b86d33d073230f3a7223cda46e2
   ```
3. Confirm `docker ps` shows `mect-frontend` healthy and `https://mect.org.in/` returns HTTP `200`.
4. **Database Rollback:** Not applicable — zero database schema or data changes are included in this release.
