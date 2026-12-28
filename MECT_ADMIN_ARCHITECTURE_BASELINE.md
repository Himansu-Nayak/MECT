# MECT Admin Architecture Baseline

**Date:** 2026-12-28
**Repository:** `https://github.com/Himansu-Nayak/MECT`
**Production:** `https://mect.org.in`

## 1. Existing Admin Routes Discovered
- `/admin` — Secretariat Executive Overview (`src/app/admin/page.tsx`)
- `/admin/collection` — Monolithic 1,555-line page combining Overview, Ledger, Payment Intelligence, Staff & QR, Projects & Assignments, Cash & Handovers, Expenses & Deposits, and Tasks (`src/app/admin/collection/page.tsx`)
- `/admin/donors` — Donations & SBI UTR Verification Queue
- `/admin/settings` — Payment Gateway & 80G Settings
- `/admin/whatsapp` — WhatsApp Notification Outbox & Logs
- `/admin/cms`, `/admin/media`, `/admin/documents` — Content & Public Documents
- `/admin/scholarships`, `/admin/volunteers`, `/admin/inquiries` — Beneficiary & Outreach Operations
- `/admin/audit-logs`, `/admin/users`, `/admin/demo`, `/admin/login` — System & Security

## 2. Backend Roles (`Role.java`)
`ROLE_SUPER_ADMIN`, `ROLE_TRUSTEE`, `ROLE_ADMIN`, `ROLE_APPLICATION_REVIEWER`, `ROLE_FINANCE_OFFICER`, `ROLE_VOLUNTEER_COORDINATOR`, `ROLE_CONTENT_ADMIN`, `ROLE_DONATION_VERIFICATION_OFFICER`, `ROLE_SUPPORT_ADMIN`, `ROLE_AUDITOR`, `ROLE_COLLECTION_STAFF`.

## 3. Target Modular Information Architecture
| Existing Feature | Target Module | Dedicated Route |
|---|---|---|
| Executive KPIs & Activity | A. Dashboard | `/admin` |
| Finance Summary & Split | B. Finance & Donations | `/admin/finance` |
| Donations & UTR Queue | B. Finance & Donations | `/admin/donors` |
| Cash Collections & Handovers | B. Finance & Donations | `/admin/finance/qr-collections` |
| Payer UPI & Payment Details | B. Finance & Donations | `/admin/finance/payment-intelligence` |
| Immutable Financial Ledger | B. Finance & Donations | `/admin/finance/ledger` |
| Financial Reports & CSV | B. Finance & Donations | `/admin/finance/reports` |
| Historical Reconciliation | B. Finance & Donations | `/admin/finance/reconciliation` |
| Staff Directory & Profiles | C. Workforce | `/admin/workforce/staff` |
| Designations | C. Workforce | `/admin/workforce/designations` |
| Staff Assignments | C. Workforce | `/admin/workforce/assignments` |
| Staff QR Management | C. Workforce | `/admin/workforce/qr` |
| Staff Expenses & Approvals | C. Workforce | `/admin/workforce/expenses` |
| Staff Accountability & Tasks | C. Workforce | `/admin/workforce/performance` |
| Projects & Tasks | D. Projects & Programmes | `/admin/projects` |
| Programmes & Targets | D. Projects & Programmes | `/admin/projects/programmes` |
| Project Financial Reports | D. Projects & Programmes | `/admin/projects/reports` |
| Trust Profile, Compliance, CSR | E. Organization | `/admin/organization` |
| Scholarships, Volunteers, Inquiries, Docs, CMS, Media | E. Organization | Existing dedicated routes |
| Users & Roles | F. System Administration | `/admin/users` |
| Audit Logs | F. System Administration | `/admin/audit-logs` |
| Payment & 80G Settings | F. System Administration | `/admin/settings` |
| WhatsApp Integrations | F. System Administration | `/admin/whatsapp` |
| System Health & API Status | F. System Administration | `/admin/system/health` |
