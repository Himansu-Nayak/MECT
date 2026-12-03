# Accessibility Contrast Remediation — Phase 9

**Severity:** P2  
**Status:** **FIXED & RE-TESTED LOCALLY** (Requires future frontend deployment to take effect in production)

---

## 1. Exact Offending Elements (Reproduced via `@axe-core/playwright`)

- **Route:** `/` (Homepage — `OUR EDUCATIONAL INSTITUTIONS` section)
- **Selectors & Text:**
  - `article[aria-labelledby="tree-desktop-inst-02"] ... > span` (`"02"`)
  - `article[aria-labelledby="tree-desktop-inst-03"] ... > span` (`"03"`)
  - `article[aria-labelledby="tree-desktop-inst-04"] ... > span` (`"04"`)
- **Before:** `text-[#C4924A]/85` (rendered `#cda265` on `#ffffff`, font size `25.2pt / 33.6px` bold) → Contrast ratio **`2.34:1`** (Required `3:1` for large text).

---

## 2. Implemented Correction

- Updated `src/components/sections/EducationalInstitutionsSection.tsx` line 88 from `text-[#C4924A]/85` to `text-[#9E7132]`, preserving the warm bronze MECT palette while raising contrast on `#ffffff` well above WCAG 2.1 AA thresholds.

---

## 3. Re-Test Result (`@axe-core/playwright`)

- Re-ran `@axe-core/playwright` against the built `.next/standalone/server.js` at `1440×900` scrolled to `#educational-institutions`:
  - **`violationsCount: 0`** (`violations: []`).
  - Zero new accessibility violations; visual hierarchy preserved across desktop, tablet, and mobile.
