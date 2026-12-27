# MECT Collection System — Database & V23 Migration Review (AUDIT 2)

**Migration Reviewed:** `backend/src/main/resources/db/migration/V23__staff_collection_and_accountability_schema.sql`

---

## 1. PostgreSQL 18 Isolated Execution Status

- **Attempted Command:** `docker run --rm -d ... postgres:18-alpine` + Maven `StaffCollectionAccountabilityTests` against `localhost:55432`.
- **Observed Result:** **BLOCKED / UNVERIFIED ON POSTGRESQL 18.** Local Docker Desktop daemon is not running (`open //./pipe/dockerDesktopLinuxEngine: The system cannot find the file specified.`).
- **What Was Verified:** `V1` through `V23` executed and passed Hibernate `ddl-auto: validate` inside Maven (`179/179` tests) using H2 in `MODE=PostgreSQL`. Real PostgreSQL 18 execution remains required before production deployment.

---

## 2. Database Findings

### DB-01 — Non-Atomic `StaffCode` and `ProjectCode` Generation (Concurrency Race)

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/java/org/mahavirtrust/backend/service/collection/StaffAndProjectService.java`:
    - `generateNextStaffCode()` (lines 323–331)
    - `generateNextProjectCode()` (lines 333–341)
- **Actual Observed Behaviour:**
  - Both methods compute `count() + 1` in Java, format `MECT-ST-%05d` / `MECT-PRJ-%05d`, and probe `findByStaffCode` / `findByProjectCode` before `save()`.
- **Risk:** Two concurrent admin requests registering staff or creating projects simultaneously will read the same `count()`, generate the same code, and one transaction will fail with a `DataIntegrityViolationException` (`UNIQUE` constraint violation on `staff_code` / `project_code`).
- **Reproduction Steps:**
  1. Send two concurrent `POST /admin/collection/staff` requests in parallel.
  2. Both read `staffProfileRepository.count() == N`, both attempt to insert `MECT-ST-000(N+1)`.
  3. Second commit fails with unique constraint violation.
- **Recommended Correction:**
  - Create dedicated PostgreSQL sequences in a follow-up migration (`V24`), e.g. `CREATE SEQUENCE staff_code_seq START WITH 1; CREATE SEQUENCE project_code_seq START WITH 1;`, and fetch `nextval(...)` atomically from the database.
- **Verification Required:**
  - Concurrency test (multi-threaded `POST /admin/collection/staff` and `/projects`) against PostgreSQL 18 verifying 0 constraint failures and unique sequential codes.

---

### DB-02 — "One Active QR Per Staff" Not Enforced by Database Unique Constraint

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/resources/db/migration/V23__staff_collection_and_accountability_schema.sql` (line 55: `CREATE INDEX idx_staff_qr_staff_active ON staff_qr_identities(staff_id, active);`)
- **Actual Observed Behaviour:**
  - `V23` creates a non-unique index on `(staff_id, active)`. Enforcement relies solely on application-level deactivation before inserting a new `StaffQrIdentity`.
- **Risk:** Under concurrent `regenerateStaffQr` calls or manual SQL operations, two rows for the same `staff_id` can have `active = TRUE`, causing `qrRepository.findByStaff_IdAndActiveTrue(staffId)` (`Optional<StaffQrIdentity>`) to throw `IncorrectResultSizeDataAccessException` and break `/staff/dashboard` and `/admin/collection/staff`.
- **Reproduction Steps:**
  1. Insert two rows in `staff_qr_identities` with the same `staff_id` and `active = TRUE`.
  2. Call `GET /staff/dashboard` -> `500 Internal Server Error` (`NonUniqueResultException`).
- **Recommended Correction:**
  - Add a PostgreSQL partial unique index in `V24`:
    `CREATE UNIQUE INDEX uq_staff_qr_one_active_per_staff ON staff_qr_identities(staff_id) WHERE active = TRUE;`
    (Note: keep H2 test compatibility in mind via a Flyway PostgreSQL-only callback or Hibernate/Liquibase/profile guard if H2 `MODE=PostgreSQL` does not parse `WHERE active = TRUE`.)
- **Verification Required:**
  - Verify against PostgreSQL 18 that inserting a second `active = TRUE` row for the same `staff_id` is rejected at the DB level.

---

### DB-03 — `ON DELETE CASCADE` and `ON DELETE SET NULL` on Financial Tables

- **Severity:** **High**
- **Exact File & Line Reference:**
  - `backend/src/main/resources/db/migration/V23__staff_collection_and_accountability_schema.sql`:
    - Line 117: `handover_id BIGINT NOT NULL REFERENCES cash_handovers(id) ON DELETE CASCADE` (in `cash_handover_items`)
    - Line 177: `donation_id BIGINT REFERENCES donations(id) ON DELETE SET NULL` (in `financial_ledger_entries`)
- **Actual Observed Behaviour:**
  - Deleting a `cash_handovers` row cascades and deletes `cash_handover_items`.
  - Deleting a `donations` row nulls out `financial_ledger_entries.donation_id`.
- **Risk:** Violates strict financial immutability ("never cascade-delete verified financial records") and risks orphaned/untraceable ledger entries if a parent row is ever deleted at the DB level.
- **Reproduction Steps:**
  1. Inspect `V23` lines 117 and 177.
- **Recommended Correction:**
  - In `V24`, replace `ON DELETE CASCADE` and `ON DELETE SET NULL` on financial tables with `ON DELETE RESTRICT` (PostgreSQL default `NO ACTION` / `RESTRICT`), and optionally add a PostgreSQL `BEFORE UPDATE OR DELETE` trigger on `financial_ledger_entries` to enforce append-only immutability at the DB layer.
- **Verification Required:**
  - PostgreSQL 18 test confirming `DELETE` on referenced `cash_handovers` or `donations` is rejected by FK constraint.

---

## 3. Schema Checks Passed (Static Inspection)

- **Monetary Precision:** All amount columns (`funding_target`, `amount`, `expected_amount`, `received_amount`, `discrepancy_amount`) use `NUMERIC(12,2)` (no floating-point types).
- **Timestamps:** All timestamps use `TIMESTAMPTZ`.
- **Foreign Keys & Indexes:** Proper FKs and lookup indexes exist for `staff_id`, `project_id`, `token_hash`, `collection_reference`, `handover_reference`, `expense_reference`, `deposit_reference`, and `entry_reference`.
