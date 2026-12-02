# MECT PHASE 31 — ERROR INVENTORY

**Project:** Mahaveer Educational & Charitable Trust (MECT)  
**Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Audit Date:** 2026-12-02

---

## 1. DISCOVERED & RESOLVED ISSUES

| Issue ID | Page / Route | Component | Screenshot | Root Cause | Severity | Correction Applied | Verification Method |
|---|---|---|---|---|---|---|---|
| **P31-01** | `/governance` | `src/app/governance/page.tsx` (lines 74, 79) | `audit/phase-31/after/after_governance_1440.png` | Legacy `statutoryCredentials` still displayed `ORG.ids.urn12A` (`AADTM5474FE20231`) and `ORG.ids.urn80G` (`AADTM5474FF20241`), exposing the 10-character PAN prefix `AADTM5474F`. | **High (Security/Privacy)** | Replaced URN strings with neutral `"Historical Order (29-01-2024)"` and linked to `/governance-transparency`. | `phase31_verify_after.mjs` (`hasPAN: false` on `/governance`) |
| **P31-02** | `/` (Homepage Section 08) | `src/components/sections/StatutoryGovernanceSection.tsx` (line 52) | `audit/phase-31/after/after_home_1440.png` | Card badge still displayed `"Deed Book 4, Vol 45, Pgs 32–48"` instead of concise label. | **Low (Content Hygiene)** | Updated badge to `"Registered Trust Deed"`. | `phase31_verify_after.mjs` + visual inspection |
| **P31-03** | `/` (`homepage-content.ts`) | `src/lib/homepage-content.ts` (line 198) | `audit/phase-31/after/after_home_1440.png` | `donorNotice` still referenced the legacy `"Statutory Disclosures page"` instead of the consolidated `/governance-transparency` page. | **Low (Navigation Consistency)** | Updated `donorNotice` title and text to reference **Governance & Transparency**. | `npm run build` + `phase31_verify_after.mjs` |
| **P31-04** | All 17 public routes | `Header.tsx`, `StatutoryTicker.tsx`, `Phase 31 discovery` | `audit/phase-31/before/` | Discovery script flagged `navClipped: true` due to scrolling ticker `<a>` tags inside `overflow-hidden` marquee; actual `<nav>` links had 0 clipping. | **Info (Audit Selector)** | Refined verification selector to inspect `header nav a, header nav button` across all 8 viewports (`0` clipped). | `phase31_verify_after.mjs` (`32/32` viewport checks passed) |

---

## 2. ZERO RUNTIME / CONSOLE / NETWORK / ASSET ERRORS

- **Console Errors:** `0` across all 17 public routes.
- **Uncaught Page Errors:** `0` across all 17 public routes.
- **Failed Requests:** `0` across all 17 public routes.
- **Broken Images (`naturalWidth === 0`):** `0` across all 17 public routes.
- **H1 Structure:** Exactly `1` `<h1>` per route (`17/17`).
