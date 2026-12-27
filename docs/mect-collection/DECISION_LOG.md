# MECT Collection Management System — Decision Log

| ID | Decision | Rationale |
|---|---|---|
| DEC-001 | Reuse `admin_users` + `JwtTokenProvider` with new `ROLE_COLLECTION_STAFF` | Avoids duplicating auth, JWT, refresh-token, and lockout security controls. |
| DEC-002 | Store SHA-256 hash of QR token in `staff_qr_identities` + opaque URL `/donate?staff_qr=<token>` | Prevents exposing internal DB IDs or personal staff PII in QR URLs while enabling instant server-side validation and revocation. |
| DEC-003 | Add `V23__staff_collection_and_accountability_schema.sql` using H2-compatible PostgreSQL SQL | Matches `hibernate.ddl-auto: validate` and allows full Flyway + JPA verification in Maven tests. |
| DEC-004 | Separate `collection_projects` from `donation_programmes` with optional `programme_id` FK | Supports full project lifecycle (`DRAFT`..`ARCHIVED`), manager, funding target, and staff assignments without breaking existing public donation programmes. |
| DEC-005 | Immutable `financial_ledger_entries` with `BigDecimal` (`NUMERIC(12,2)`) | Guarantees zero double-counting and prevents silent modification of posted financial records. |
