# CRM & ADMIN AUDIT (PHASE 6)

- **Admin Frontend Routes (`/admin/*`):** `/admin`, `/admin/login`, `/admin/audit-logs`, `/admin/cms`, `/admin/demo`, `/admin/documents`, `/admin/donors`, `/admin/inquiries`, `/admin/media`, `/admin/scholarships`, `/admin/settings`, `/admin/users`, `/admin/volunteers`, `/admin/whatsapp`.
- **Backend Controllers:** `AdminController`, `AdminDocumentController`, `AdminDonorController`, `AdminWhatsAppController`, `CmsAdminController`.
- **Access Control & Transactionality:** `@PreAuthorize` enforces role separation (`DONATION_VERIFICATION_OFFICER`, `CONTENT_ADMIN`, `APPLICATION_REVIEWER`, `VOLUNTEER_COORDINATOR`, `FINANCE_OFFICER`, `AUDITOR`, `TRUSTEE`, `ADMIN`, `SUPER_ADMIN`); read queries use `@Transactional(readOnly = true)` and state mutations use `@Transactional` + `AuditLogService` audit trails.
- **Rendered Check:** `/admin/login` and `/admin` rendered HTTP `200`, `0px` overflow, `0` console errors.
