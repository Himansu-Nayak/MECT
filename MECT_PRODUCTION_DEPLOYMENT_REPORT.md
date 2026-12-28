# MECT Production Deployment Report (`V27` Release)

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution` (commit `95859e5`)
**Target:** `https://mect.org.in` (`/opt/mect` on `200.97.161.128`)

## 1. Pre-Deployment Gates
- **Backend Tests (`mvn -f backend/pom.xml test`):** **PASS** (`189` run, `0` failures, `0` errors, `0` skipped)
- **Frontend Checks (`typecheck`, `lint`, `scan:secrets`, `build`):** **PASS**
- **Pre-Deploy Database Backup:** `/opt/mect/backups/mect_db_pre_upi_v27_20261228_055213.sql` (`766K`)
- **Disposable PostgreSQL `V27` Rehearsal (`mect_rehearsal_v27`):** **PASS** (`V27_REHEARSAL_OK`)

## 2. Rollout & Live Verification
- Uploaded `release_95859e5.tar.gz` and `mahavir-backend-0.1.0-SNAPSHOT.jar` (`/opt/mect/mahavir-backend-95859e5.jar`).
- Rebuilt and recreated `mect-backend` and `mect-frontend` via `docker compose --env-file .env.production -f compose.production.yaml up -d --build mect-backend mect-frontend`.
- Verified live container health, Flyway `v27` (`PayerUpiIdentityAndPaymentIntelligence`), and public HTTPS endpoints (`https://mect.org.in/`, `/donate`, `/admin/collection`, and unauthenticated RBAC on `/api/v1/admin/collection/payment-intelligence` and `/reports/payment-intelligence.csv`).
