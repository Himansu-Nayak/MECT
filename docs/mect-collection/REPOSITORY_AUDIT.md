# MECT Collection Management System — Repository Audit (Phase Zero)

- **Branch:** `feat/mect-staff-collection-system` (branched from `main` at `c065515`)
- **Frontend:** Next.js `16.4.6`, React `19.3.0`, TypeScript `5.7.0`, Tailwind CSS `v4`, Lucide icons, Playwright `1.65.0`
- **Backend:** Java `21`, Spring Boot `4.1.1`, Spring Security (stateless JWT + refresh tokens), Spring Data JPA (`hibernate.ddl-auto: validate`), Flyway (`V1`–`V22`), OpenPDF `2.0.3`, ZXing `3.5.3`
- **Database:** PostgreSQL in production (`postgres:18-alpine`); H2 PostgreSQL compatibility mode in `application-test.yml`

## Reusable Existing Infrastructure
1. **Identity & RBAC (`AdminUser`, `Role`, `SecurityConfig`, `JwtTokenProvider`, `AuditLogService`):**
   - `admin_users` (`V2__auth_and_audit_schema.sql`) supports `ROLE_SUPER_ADMIN`, `ROLE_TRUSTEE`, `ROLE_ADMIN`, `ROLE_FINANCE_OFFICER`, `ROLE_DONATION_VERIFICATION_OFFICER`, `ROLE_AUDITOR`, etc.
   - `ROLE_COLLECTION_STAFF` can be added cleanly to `Role.java` and `SecurityConfig.java` (`/staff/**`).
2. **Programmes & Donations (`DonationProgramme`, `Donation`, `Payment`, `DonationReceipt`):**
   - `donation_programmes` (`V8`, `V14`) stores active charitable programmes (`EDUCATION_LEARNING`, `WOMEN_EMPOWERMENT`, `SAFE_WATER_SANITATION`, `FOOD_SECURITY_RELIEF`, `COMMUNITY_WELFARE`, `GENERAL_FUND`, `HANUMAN_MURTI`).
   - `donations`, `payments`, `payment_events`, `payment_reconciliation_logs`, and `donation_receipts` already enforce `NUMERIC(12,2)` precision, `@Version` optimistic locking, Cashfree gateway verification, and OpenPDF receipt generation.
3. **Audit History (`AuditLog`, `AuditLogService`):**
   - Append-only `audit_logs` table already records `actor_username`, `action`, `resource_type`, `resource_id`, `ip_address`, `details`, and `created_at`.

## Observed Baseline & Constraints
- Pre-existing working-tree modifications (`WhatsAppWebhookService.java` formatting diff and `audit/secret_scan_report.json`) preserved untouched.
- Strict production freeze: all development and verification remain local until explicit owner authorization.
