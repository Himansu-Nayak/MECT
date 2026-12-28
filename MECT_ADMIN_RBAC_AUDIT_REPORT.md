# MECT Admin RBAC Audit Report

**Date:** 2026-12-28

## Permission Matrix
| Module / Endpoint | Allowed Backend Roles (`@PreAuthorize`) | Notes |
|---|---|---|
| Finance & Payment Intelligence (`/admin/collection/payment-intelligence/**`, `/ledger`, `/reports/**`, `/reconciliation/**`) | `ROLE_SUPER_ADMIN`, `ROLE_TRUSTEE`, `ROLE_ADMIN`, `ROLE_FINANCE_OFFICER` | `ROLE_COLLECTION_STAFF` receives `403`; unauthenticated receives `401` |
| Workforce & Projects (`/admin/collection/staff/**`, `/projects/**`, `/designations/**`, `/expenses/**`, `/tasks/**`) | `ROLE_SUPER_ADMIN`, `ROLE_TRUSTEE`, `ROLE_ADMIN`, `ROLE_FINANCE_OFFICER` | Staff self-service uses `/staff/**` (`ROLE_COLLECTION_STAFF`) |
| Donations & UTR Queue (`/admin/donors/**`) | `ROLE_SUPER_ADMIN`, `ROLE_TRUSTEE`, `ROLE_ADMIN`, `ROLE_FINANCE_OFFICER`, `ROLE_DONATION_VERIFICATION_OFFICER`, `ROLE_AUDITOR` | Enforced on backend controllers |
| Users & Roles (`/admin/users/**`) | `ROLE_SUPER_ADMIN`, `ROLE_ADMIN` | Enforced on backend & hidden in sidebar for other roles |
| CMS / Media / Documents | `ROLE_SUPER_ADMIN`, `ROLE_ADMIN`, `ROLE_CONTENT_ADMIN`, `ROLE_AUDITOR` | Enforced on backend |
| Public APIs (`/payments/cashfree/verify`, `/public/collection/**`) | Public | `payerUpiId` is never exposed on public endpoints |
