# MECT Collection System — PostgreSQL 18 Migration Rehearsal Report

**Branch:** `feat/mect-staff-collection-system`  
**Production Target Version (Verified):** PostgreSQL 18.7 (`postgres:18-alpine`, per [MECT_PHASE20_POSTGRESQL_DEPLOYMENT.md](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/reports/MECT_PHASE20_POSTGRESQL_DEPLOYMENT.md))  
**Rehearsal Engine:** Isolated local disposable **PostgreSQL 18.2 on x86_64-windows** (`C:\Program Files\PostgreSQL\18\bin\postgres.exe` on `localhost:55432`)  
**PostgreSQL 18.7 Status:** **NOT TESTED LOCALLY** — Docker Desktop daemon is stopped (`npipe:////./pipe/dockerDesktopLinuxEngine` unavailable) and local Windows PostgreSQL 18 installation is `18.2`.

---

## 1. Migration Discovery & Duplicate Check

- **SQL Migrations (`V1`–`V23`):** `backend/src/main/resources/db/migration/V1`..`V23__staff_collection_and_accountability_schema.sql` (**PASS**)
- **Java Migration (`V24`):** `backend/src/main/java/db/migration/V24__CollectionHardeningAndImmutability.java` (**PASS**)
- **Duplicate `V24` Check:** Confirmed **no** `V24*.sql` exists; only `V24__CollectionHardeningAndImmutability.java` is present. (**PASS**)

---

## 2. Fresh Installation (`V1`–`V24`) — **PASS**

Executed `mvn -f backend/pom.xml test -Dtest=StaffCollectionAccountabilityTests` against `jdbc:postgresql://localhost:55432/mect_rehearsal`:
- **Flyway Validation:** `Successfully validated 24 migrations`
- **Tests:** `3/3` passed (`endToEndStaffCollectionAndFinancialAccountability`, `securityRbacHardeningOverdraftHandoverCustodyAndRefundLedger`, `concurrencyAndDuplicateProtection`).

---

## 3. Staged Existing Database Upgrade (`V23 -> V24`) — **PASS**

Executed against isolated disposable database `jdbc:postgresql://localhost:55432/mect_v23_upgrade`:
1. Booted Spring Boot with `SPRING_FLYWAY_TARGET=23`; verified `flyway_schema_history` stopped at `23 | staff collection and accountability schema | t`.
2. Seeded synthetic realistic `V23` records:
   - `staff_profiles`: `1` (`MECT-ST-00001`)
   - `collection_projects`: `1` (`MECT-PRJ-00001`)
   - `project_assignments`: `1`
   - `staff_qr_identities`: `1` active (`active_tok_v23`), `1` revoked (`revoked_tok_v23`)
   - `cash_collections`: `1` (`MECT-CSH-2026-V2301`, `VERIFIED`, `1500.00`)
   - `cash_handovers`: `1` (`MECT-HND-2026-V2301`, `RECEIVED`), `cash_handover_items`: `1`
   - `donations`: `1` (`MECT-DON-2026-V2301`, `SUCCESSFUL`, `2500.00`)
   - `financial_ledger_entries`: `2` (`ONLINE_DONATION_VERIFIED`, `CASH_COLLECTION_VERIFIED`)
3. Booted Spring Boot without `SPRING_FLYWAY_TARGET` to execute `V23 -> V24` upgrade + Hibernate `ddl-auto: validate`.
4. **Post-Upgrade Verification Results:**
   - **Record Integrity:** `staff=1, projects=1, assigns=1, qr_active=1, qr_revoked=1, cash=1, handovers=1, hnd_items=1, donations=1, ledger=2` — **0 records lost**. (**PASS**)
   - **Flyway History:** `24 | CollectionHardeningAndImmutability | JDBC | t` — no duplicate execution. (**PASS**)
   - **`ON DELETE RESTRICT` (Handovers):** `DELETE FROM cash_handovers` rejected with `violates RESTRICT setting of foreign key constraint "fk_cash_handover_items_handover"`. (**PASS**)
   - **`ON DELETE RESTRICT` (Donations/Ledger):** `DELETE FROM donations` rejected with `violates RESTRICT setting of foreign key constraint "fk_ledger_donation"`. (**PASS**)
   - **Partial Unique Active QR:** Inserting a second `active = TRUE` row for `MECT-ST-00001` rejected with `duplicate key value violates unique constraint "uq_staff_qr_one_active_per_staff"`. (**PASS**)
   - **Sequence Future Identifiers:** Creating new staff and project via `/api/v1/admin/collection/staff` and `/projects` generated `MECT-ST-00002` and `MECT-PRJ-00002` without colliding with existing `V23` `MECT-ST-00001` / `MECT-PRJ-00001`. (**PASS**)
