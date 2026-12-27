# MECT — Controlled Staging Deployment Readiness

**Feature Branch:** `feat/mect-collection-workflow-completion`  
**Target Staging URL:** `https://staging.mect.org.in` (`https://staging-api.mect.org.in`)  
**Production URL (Untouched):** `https://mect.org.in`  
**VPS Host:** `200.97.161.128` (Ubuntu Hostinger KVM 4 — `160G` disk free of `193G`, `11Gi` RAM available of `15Gi`)  
**Deployment Freeze:** Active — no live production or staging VPS changes, DNS edits, commits, pushes, or merges were executed.

---

## 1. Current VPS Architecture (Read-Only Discovery)

| Environment | Directory | Docker Network | Containers & Images | Host Bindings | Database |
|---|---|---|---|---|---|
| **Production (Untouched)** | `/opt/mect` | `mect-network` | `mect-frontend:production`, `mect-backend`, `mect-postgres` (`postgres:18-alpine`) | `127.0.0.1:3001->3000`, `127.0.0.1:8081->8080`, `127.0.0.1:5433->5432` | `mect_db` |
| **Staging (Isolated)** | `/opt/mect-staging` | `mect-staging-network` | `mect-frontend:staging`, `mect-backend:staging`, `mect-postgres-staging` (`postgres:18-alpine`) | `127.0.0.1:3002->3000`, `127.0.0.1:8082->8080`, zero host DB ports (`5432/tcp` internal only) | `mect_staging_db` (currently at Flyway `V21`) |

- **Current Staging Health:** Frontend `http://127.0.0.1:3002/` → `200`; Backend `http://127.0.0.1:8082/api/v1/actuator/health` → `{"groups":["liveness","readiness"],"status":"UP"}`.
- **Current Staging Git State:** `/opt/mect-staging` is on `main...origin/main` (does not yet have `feat/mect-collection-workflow-completion`).

---

## 2. Staging Infrastructure, DNS, SSL & Nginx Requirements

### 2.1 DNS Requirements (`VERIFIED — ALREADY CONFIGURED`)
- `staging.mect.org.in` → Cloudflare Anycast `104.21.44.48`, `172.67.195.21`.
- `staging-api.mect.org.in` → Cloudflare Anycast `104.21.44.48`, `172.67.195.21`.
- No DNS modifications are required.

### 2.2 SSL Requirements (`VERIFIED — ALREADY INSTALLED`)
- `/etc/ssl/mect/fullchain.pem` and `/etc/ssl/mect/origin.key` (Cloudflare Origin CA wildcard covering `*.mect.org.in` and `mect.org.in`) are already present on the VPS.

### 2.3 Nginx Requirements (`ACTION RECOMMENDED ON CUTOVER`)
- Reference config: [docker/nginx/staging.mect.org.in.conf](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/docker/nginx/staging.mect.org.in.conf) (proxies `staging.mect.org.in` to `127.0.0.1:3002` and `/api/v1/` to `127.0.0.1:8082`, enforces Cloudflare IP allowlisting, `X-Robots-Tag: noindex, nofollow, noarchive`, and blocks `/api/v1/actuator/*` except `/health`).
- **Observed VPS Finding:** `nginx -t` currently reports `conflicting server name "staging.mect.org.in"` and `"staging-api.mect.org.in"` because **both** `/etc/nginx/sites-enabled/staging.mect.org.in` and `/etc/nginx/sites-enabled/staging.mect.org.in.conf` are symlinked. Remove the duplicate symlink during staging cutover and run `nginx -t && systemctl reload nginx`.

---

## 3. Docker & Environment Configuration Requirements

### 3.1 Compose Configuration ([compose.staging.yaml](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/compose.staging.yaml))
Updated locally in this preparation phase so `mect-backend-staging` receives all Cashfree sandbox variables:
- `CASHFREE_ENV: "SANDBOX"`
- `CASHFREE_API_VERSION: "${CASHFREE_API_VERSION:-2023-08-01}"`
- `CASHFREE_APP_ID: "${CASHFREE_APP_ID:-}"`
- `CASHFREE_SECRET_KEY: "${CASHFREE_SECRET_KEY:-}"`
- `CASHFREE_WEBHOOK_SECRET: "${CASHFREE_WEBHOOK_SECRET:-}"`
- `CASHFREE_RETURN_URL: "${CASHFREE_RETURN_URL:-https://staging.mect.org.in/donate?order_id={order_id}}"`
- `CASHFREE_NOTIFY_URL: "${CASHFREE_NOTIFY_URL:-https://staging-api.mect.org.in/api/v1/webhooks/payments/cashfree}"`

### 3.2 Staging Environment Variables (`/opt/mect-staging/.env.staging`)
Already present on VPS: `SPRING_PROFILES_ACTIVE`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET`, `JWT_ACCESS_VALIDITY`, `JWT_REFRESH_VALIDITY`, `OTP_HASH_PEPPER`, `OTP_DETERMINISTIC_TEST_ENABLED`, `OTP_DETERMINISTIC_TEST_CODE`, `APP_PUBLIC_BASE_URL`, `GOOGLE_CLIENT_ID`, `RESEND_API_KEY`, `RESEND_FROM_NOTIFICATIONS`, `RESEND_FROM_DONATIONS`, `SMS_PROVIDER`, `PAYMENT_PROVIDER`, `PAYMENT_SANDBOX_MODE`, `CASHFREE_ENV`, `CASHFREE_API_VERSION`, `WHATSAPP_ENABLED`, `AI_ENGINE_MODE`, `GROQ_API_KEY`, `GROQ_MODEL`.

**Missing keys to add to `/opt/mect-staging/.env.staging` (values supplied securely by owner, never committed):**
- `CASHFREE_APP_ID=<staging-sandbox-app-id>`
- `CASHFREE_SECRET_KEY=<staging-sandbox-secret-key>`
- `CASHFREE_WEBHOOK_SECRET=<staging-sandbox-webhook-secret>`
- `CASHFREE_RETURN_URL=https://staging.mect.org.in/donate?order_id={order_id}`
- `CASHFREE_NOTIFY_URL=https://staging-api.mect.org.in/api/v1/webhooks/payments/cashfree`

Frontend build/runtime variables (already configured in `compose.staging.yaml`):
- `NEXT_PUBLIC_API_BASE_URL=https://staging.mect.org.in/api/v1`
- `NEXT_PUBLIC_API_URL=https://staging.mect.org.in/api/v1`
- `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true`
- `BACKEND_API_URL=http://mect-backend-staging:8080`

---

## 4. Database Migration & Build Rehearsal

- **Current Staging DB Version:** `mect_staging_db` is at Flyway `V21` (`seed staging admin and payment unification`).
- **Pending Migrations on `feat/mect-collection-workflow-completion`:**
  1. [V22__revoke_default_seeded_admin_hash.sql](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/resources/db/migration/V22__revoke_default_seeded_admin_hash.sql)
  2. [V23__staff_collection_and_accountability_schema.sql](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/resources/db/migration/V23__staff_collection_and_accountability_schema.sql)
  3. [V24__CollectionHardeningAndImmutability.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/db/migration/V24__CollectionHardeningAndImmutability.java)
- **Local Rehearsal Evidence:**
  - `mvn -f backend/pom.xml package -DskipTests` succeeded (`mahavir-backend-0.1.0-SNAPSHOT.jar` built, exit code `0`).
  - Flyway `V1`–`V24` + `StaffCollectionAccountabilityTests` (`6/6`) passed on isolated local PostgreSQL 18.2 (`mect_rehearsal`, exit code `0`).
  - Full backend Maven suite (`184/184`), frontend production build (`62/62` pages), `git diff --check`, and Playwright E2E (`20/20`) all passed.

---

## 5. Backup & Rollback Procedure (Staging)

1. **Pre-Deployment Staging DB Backup:**
   ```bash
   mkdir -p /opt/mect-staging/backups
   docker exec mect-postgres-staging pg_dump -U mect_staging_user -d mect_staging_db > "/opt/mect-staging/backups/mect_staging_pre_deploy_$(date +%Y%m%d_%H%M%S).sql"
   ```
2. **Controlled Staging Rollout (only after explicit owner authorization to push/deploy):**
   ```bash
   cd /opt/mect-staging
   git fetch origin && git checkout feat/mect-collection-workflow-completion && git pull origin feat/mect-collection-workflow-completion
   docker compose -f compose.staging.yaml --env-file .env.staging up -d --build
   ```
3. **Rollback:**
   - Stop staging app containers (`docker compose -f compose.staging.yaml stop mect-frontend-staging mect-backend-staging`), restore the SQL backup into `mect_staging_db`, check out the previous commit on `/opt/mect-staging`, and rebuild/start `compose.staging.yaml`. Production (`mect-postgres`, `mect-backend`, `mect-frontend`) remains untouched throughout.

---

## 6. Actual Blockers Before Live Staging Acceptance

1. **Authorization Gate:** `feat/mect-collection-workflow-completion` is local-only; owner approval is required to commit, push, and deploy to `/opt/mect-staging`.
2. **Cashfree Sandbox Credentials:** `CASHFREE_APP_ID`, `CASHFREE_SECRET_KEY`, and `CASHFREE_WEBHOOK_SECRET` must be added to `/opt/mect-staging/.env.staging` before executing live Cashfree sandbox checkout + webhook tests on `https://staging.mect.org.in`.
3. **Nginx Duplicate Symlink:** Remove the redundant symlink (`/etc/nginx/sites-enabled/staging.mect.org.in` or `staging.mect.org.in.conf`) on cutover to clear `conflicting server name` warnings.
