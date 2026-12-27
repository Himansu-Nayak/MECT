# MECT Collection Management System — Deployment Runbook

1. **Pre-Deployment Backup (Mandatory):**
   - Create a verified PostgreSQL dump on the production VPS before applying `V23__staff_collection_and_accountability_schema.sql` (`pg_dump` to `/opt/mect/backups/`).
   - Tag rollback Docker images (`mect-backend:rollback-...`, `mect-frontend:rollback-...`).
2. **Database Migration:**
   - Flyway automatically executes `V23__staff_collection_and_accountability_schema.sql` on `mect-backend` startup (additive tables + nullable FK columns on `donations`; zero destructive changes).
3. **Deployment Order:**
   - Merge approved branch to `main` and push to `origin`.
   - Rebuild and start `mect-backend` first; verify `/api/v1/actuator/health` is `UP` and `flyway_schema_history` shows `V23` success.
   - Rebuild `mect-frontend` with `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true` and restart.
4. **Post-Deployment Smoke Checks:**
   - Verify `/staff/login`, `/admin/collection`, `/donate`, and `/api/v1/public/collection/projects` return HTTP `200`.
   - Rollback plan: restore pre-deployment Docker image tags and PostgreSQL dump if any critical check fails.
