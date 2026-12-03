# DEPLOYMENT READINESS REPORT (PHASE 6)

> **Production Gate:** No VPS SSH, Docker, Nginx, or production DB operations were executed in Phase 6.

- **Release Classification:** **Frontend-only (`mect-frontend:production`)** — `0` backend Java files and `0` Flyway migrations were modified.
- **Topology (`compose.production.yaml`):** `mect-postgres` (`postgres:18-alpine`, `127.0.0.1:5433:5432`), `mect-backend:production` (`127.0.0.1:8081:8080`), `mect-frontend:production` (`127.0.0.1:3001:3000`), Nginx TLS reverse proxy for `https://mect.org.in/`.
- **Backup & Rollback:** Tag `mect-frontend:rollback-2a86100` prior to rebuilding `mect-frontend`; rollback via `--no-deps --no-build` and `git checkout 2a86100`.
- **Post-Deploy Smoke Tests:** `docker ps` healthy check + HTTP `200` on `/`, `/campaigns`, `/campaigns/hanuman-murti`, `/donate`, `/governance-transparency`, plus visual spot-check of `#hero` carousel and `#educational-institutions` tree.
