# MECT Admin Responsive UX Report

**Date:** 2026-12-28

## Responsive Shell & Module UX Standards
- **Desktop (`>=768px`):** Sticky collapsible sidebar (`264px` ↔ `72px`), section headers, live menu search, breadcrumb top bar, notification dropdown, profile menu.
- **Mobile (`320px–767px`):** Slide-over navigation drawer (`w-72 max-w-[85vw]`) with backdrop, responsive single-column filter grids, mobile card layouts on Payment Intelligence, `overflow-x-auto` tables for financial ledgers, `break-words`/`break-all` wrapping for long references/UPI IDs/emails, and `overflow-x: clip` on `html, body`.
- **Confirmation Prompts:** Financial & destructive actions (cash verification, handover receipt, bank deposit reconciliation, staff status changes, QR regeneration/revocation, staff unassignment) prompt explicit confirmation before execution.
