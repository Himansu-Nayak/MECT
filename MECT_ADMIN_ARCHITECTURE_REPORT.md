# MECT Admin Architecture Report

**Date:** 2026-12-28
**Repository:** `https://github.com/Himansu-Nayak/MECT`

## 1. Old vs. New Information Architecture

### Previous Architecture
- Flat 14-item sidebar in `AdminClientLayout.tsx` without section grouping, search, collapse toggle, breadcrumbs, notification center, or profile menu.
- `/admin/collection` acted as a 1,555-line monolith housing Ledger, Payment Intelligence, Staff & QR, Projects, Cash/Handovers, Expenses/Deposits, and Tasks in tabs, and was absent from the main sidebar.

### New Modular Enterprise Architecture
- **Shared AdminShell (`src/app/admin/AdminClientLayout.tsx` & `src/components/admin/AdminNavigationConfig.ts`):**
  - Collapsible desktop sidebar (`264px` ↔ `72px`) + mobile drawer (`<768px`)
  - 6 logical sections (`Dashboard`, `Finance & Donations`, `Workforce Management`, `Projects & Programmes`, `Organization`, `System Administration`)
  - Real-time sidebar navigation filter (`Filter menu...`)
  - Top header with breadcrumbs (`resolveAdminBreadcrumbs`), live notification bell, and profile menu.
- **Preserved Legacy Routes:** All existing routes (`/admin`, `/admin/collection`, `/admin/donors`, `/admin/settings`, `/admin/whatsapp`, `/admin/cms`, `/admin/media`, `/admin/documents`, `/admin/scholarships`, `/admin/volunteers`, `/admin/inquiries`, `/admin/audit-logs`, `/admin/users`, `/admin/demo`) remain 100% intact.
