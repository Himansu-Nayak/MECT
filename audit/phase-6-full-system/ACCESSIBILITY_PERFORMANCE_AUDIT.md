# ACCESSIBILITY, SEO & PERFORMANCE AUDIT (PHASE 6)

- **Accessibility (`@axe-core/playwright` WCAG 2.0/2.1 Level A & AA):** `0` violations across `27` rule passes (`EducationalInstitutionsSection` Server Component, unique `idPrefix` DOM IDs, `aria-hidden="true"` on decorative SVG connectors, `0` missing `alt` attributes).
- **SEO (`1440×900`):** `h1Count: 1`, `title: "Empowering Communities Across Odisha"`, `meta[name="description"]`: `154` chars, `canonical: "https://mect.org.in"`, `og:title: "Empowering Communities Across Odisha | MECT"`.
- **Performance (Local Standalone Server Navigation Timing):** `domContentLoadedMs: 1709`, `loadEventMs: 1869` (qualified as local standalone timing, not production CrUX CWV). Zero new client JS dependencies added.
