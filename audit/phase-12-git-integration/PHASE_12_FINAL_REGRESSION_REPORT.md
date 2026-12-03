# Phase 12 Final Regression Report

**Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Base Commit:** `7a9c2f2669882d2e10150a988c54b1b63b89dfcc`  
**Owner Approval Record:**
- Phase 11 implementation: **COMPLETED**
- Phase 11.1 visual audit: **PASSED**
- Owner visual approval: **APPROVED**
- Git commit & push: **NOT YET AUTHORIZED**
- Production deployment: **NOT AUTHORIZED (STRICTLY ON HOLD)**

---

## 1. Quality & Build Gates

| Gate | Command | Exit Code | Result |
|---|---|---|---|
| Confirm Markers | `npm run check:confirm` | `0` | **PASS** (`0` unresolved `{{CONFIRM: ...}}` markers) |
| TypeScript | `npm run typecheck` | `0` | **PASS** (`0` errors) |
| ESLint | `npm run lint` | `0` | **PASS** (`0` errors; `10` pre-existing warnings in `.claude/worktrees` & chart files) |
| Secrets Scan | `npm run scan:secrets` | `0` | **PASS** (`0` secrets in tracked working tree) |
| Next.js Build | `npm run build` | `0` | **PASS** (`59/59` static/SSG pages compiled) |

---

## 2. Functional, Accessibility & 14-Width Regression (`phase12_regression_data.json`)

- **Mobile Navigation (`390×844`):** All 7 categories (`ABOUT US`, `OUR WORK`, `CAMPAIGNS`, `GET INVOLVED`, `IMPACT & TRANSPARENCY`, `MEDIA & RESOURCES`, `CONTACT US`) expand with `aria-expanded="true"`, `Escape` closes the panel and restores focus (`escapeRestoredFocus: true`).
- **Floating Contact Bar:** `Quick Contact Shortcuts` renders `https://wa.me/919438295223`, `tel:+919438295223`, and `mailto:mectbbsr13@gmail.com`.
- **Donation Page (`/donate`):** Renders SBI/UPI/Cashfree options cleanly (`hasSbiOrUpi: true`, `overflow: false`).
- **3D Experience (`/campaigns/hanuman-murti`):** Mobile shows `"Load Interactive 3D View"` (`mobilePreviewButtonVisible: true`) and activates `<canvas>` on click (`canvasVisibleAfterClick: true`).
- **Internal Routes (`/programmes`, `/about`, `/governance`, `/statutory-disclosures`, `/contact`, `/terms`, `/privacy`):** All `HTTP 200`, `0` `pageerror`s.
- **14 Responsive Widths (`320, 344, 360, 375, 390, 393, 412, 430, 480, 768, 1024, 1280, 1440, 1920`):** `0` overflow, `0` broken images, `0` `pageerror`s.
- **Accessibility (`@axe-core/playwright`):** `0` violations on mobile (`390×844`) and `0` violations on desktop (`1440×900`).
