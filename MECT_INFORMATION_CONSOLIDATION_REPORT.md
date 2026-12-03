# MECT — INFORMATION CONSOLIDATION & ACCEPTANCE REPORT

**Organisation:** Mahaveer Educational & Charitable Trust (MECT / MAHAVIR TRUST)  
**Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Report Date:** 2026-12-02  
**Deployment Status:** **NOT DEPLOYED (Stopped locally per strict Phase 8 rules pending owner review)**

---

## 1. EXECUTIVE SUMMARY

The MECT website has been audited and consolidated into **one authoritative institutional disclosure section** at `/governance-transparency` (**Governance & Transparency**), backed by a single centralized public configuration (`src/config/institutionalDisclosures.ts`).

All sensitive tax identifiers (`PAN: AADTM5474F`, including PAN-prefixed `12A`/`80G` URNs/DINs), duplicated statutory numbers, and misplaced banking details have been removed from general pages, the header/mobile navigation drawer, footer, and global JSON-LD metadata. A permanently redacted public copy of the MCA CSR-1 approval letter (`public/documents/mect-csr1-certificate-public.png`) was generated while preserving the original file unchanged.

---

## 2. MODIFIED & CREATED FILES

### Created Files
- `src/config/institutionalDisclosures.ts` — Centralized single source of truth for approved public institutional disclosures (zero PAN or bank credentials).
- `src/app/governance-transparency/page.tsx` — Dedicated authoritative **Governance & Transparency** page (4 structured sections: Institutional Identity, Statutory Registrations, Official Documents, Governance Disclosures).
- `src/components/governance/GovernanceTransparencyDocuments.tsx` — Interactive document preview modal & download component for sanitized public records.
- `public/documents/mect-csr1-certificate-public.png` — Flattened, permanently redacted public copy of the MCA CSR-1 letter (`PAN : [REDACTED FOR PUBLIC DISCLOSURE]`).
- `MECT_INSTITUTIONAL_INFORMATION_AUDIT.md` — Phase 1–2 audit & discrepancy inventory.
- `MECT_DISCLOSURE_CONTENT_INVENTORY.md` — Canonical disclosure content & security segregation inventory.
- `MECT_INFORMATION_CONSOLIDATION_REPORT.md` — Final consolidation & acceptance report.
- `scripts/audit/capture_before_consolidation.mjs`, `scripts/audit/redact_csr1_public.mjs`, `scripts/audit/verify_consolidation_after.mjs` — Reproducible audit, redaction, and QA scripts.

### Modified Files
- `src/config/org.ts` & `content/org.ts` — Corrected `addresses.registered` to **Balangir, Odisha** (per Trust Deed Clause 3) and `addresses.administrative` / `corporateLiaison` to **Bhubaneswar, Odisha (Lewis Plaza)**.
- `src/components/layout/StatutoryStrip.tsx` — Removed global PAN, CSR-1, and NGO Darpan strings from every page; replaced with concise link to `/governance-transparency`.
- `src/app/layout.tsx` — Removed `taxID` (PAN) and statutory identifier array from global JSON-LD.
- `src/components/Header.tsx` — Removed Trust Deed number, NGO Darpan ID, CSR-1 ID, and `"View Official Bank Transfer Credentials"` card from the navigation drawer; added `Governance & Transparency` link.
- `src/components/Footer.tsx` — Updated office labels (Registered Office: Balangir; Administrative Office: Bhubaneswar), removed redundant statutory repetition, and linked to `/governance-transparency`.
- `content/compliance.ts` — Pointed `TaxStatusNotice` CTA to `/governance-transparency`.
- `src/lib/config.ts` & `src/lib/routes.ts` — Added `/governance-transparency` as canonical governance navigation entry.
- `src/lib/homepage-content.ts` — Removed `OR/00040466`, `OR/2024/0466491`, and `AY 2024-25 to AY 2026-27` from homepage marquee.
- `src/components/sections/TailoredParticipationPathwaysSection.tsx` & `src/components/sections/ClosingTrustPledgeSection.tsx` — Removed PAN and CSR-1 badges from homepage cards; added `Governance & Transparency` CTA.
- `src/components/sections/CsrRegistrationSection.tsx` & `src/app/csr-partnerships/page.tsx` — Removed PAN, 12A URN/DIN, and duplicate cards; switched certificate preview/download to `/documents/mect-csr1-certificate-public.png`; linked to `/governance-transparency`.
- `src/app/statutory-disclosures/page.tsx` & `src/components/sections/ReportsLibrarySection.tsx` — Removed PAN card, PAN-prefixed 12A/80G URNs/DINs, and SBI bank account/IFSC/UPI credentials (now restricted to `/donate`).
- `src/app/governance/page.tsx` & `src/components/sections/StatutoryGovernanceSection.tsx` — Removed PAN card and linked to `/governance-transparency`.
- `src/app/about/page.tsx`, `src/lib/about-content.ts`, `src/app/donate/page.tsx`, `src/app/contact/page.tsx`, `src/app/login/page.tsx`, `src/app/register/page.tsx` — Removed PAN, URNs, and duplicate statutory badges; linked to `/governance-transparency`.

---

## 3. REMOVED DUPLICATE CONTENT & CANONICAL LOCATION

| Removed Content | Previous Locations | New Canonical Location |
|---|---|---|
| PAN (`AADTM5474F`) & PAN-prefixed URNs/DINs | `StatutoryStrip`, `layout.tsx`, `CsrRegistrationSection`, `TailoredParticipationPathwaysSection`, `StatutoryGovernanceSection`, `statutory-disclosures`, `governance`, `about-content`, `donate`, `login`, `register`, `ReportsLibrarySection`, `mect-csr1-certificate.png` | **Removed from all public pages**; redacted in `mect-csr1-certificate-public.png` (original preserved offline/in `public/documents/mect-csr1-certificate.png`) |
| MCA CSR-1 (`CSR00081063`), NGO Darpan (`OR/2024/0466491`), e-Anudaan (`OR/00040466`) | `StatutoryStrip`, `Header` drawer, `layout.tsx`, `homepage-content`, `contact`, `login`, `register`, `about-content` | `/governance-transparency` (with concise CSR summary on `/csr-partnerships`) |
| SBI Account (`33341302498`), IFSC (`SBIN0001701`), UPI (`86971610172@sbi`) & Bank Link | `statutory-disclosures/page.tsx` & `Header` navigation drawer | **Exclusively `/donate`** |

---

## 4. UNRESOLVED DOCUMENTARY DISCREPANCIES (FLAGGED FOR OWNER)

1. **Balangir Registered Office Street/PIN Variant:** Trust Deed Clause 3 states `At/Po/P.S/Dist-Balangir`; Proposal Letterhead & Annual Reports state `Near Sai Mandir, Rugudipara, Balangir-767001`; MCA CSR-1 states `Chandrasekhar Nagar, Post. Rajendra College, Balangir, 767001`; Form 10AC states `Plot No 1592/9994 Kampa Tower, Near LIC Office, Chandrasekhar Nagar, Balangir-767002`.
2. **Official Email Variants:** Website uses `mectbbsr13@gmail.com` (and `mect220@gmail.com` in scholarship intake); Proposal Letterhead (10/03/2025) uses `mect27072013@gmail.com`; Annual Report covers use `mectpuintala@gmail.com`.
3. **FY 2026–27 12A/80G Status:** Form 10AC provisional orders dated `29-01-2024` covered AY 2024–25 to AY 2026–27; FY 2026–27 status remains pending CA confirmation.
4. **Helpline Documentary Proof (`+91 94382 95223`):** Owner-designated in `OWNER_DECISIONS.md`; telecom/SIM documentary proof pending.

---

## 5. TEST, BUILD & QA RESULTS

- `npm run check:confirm`: **PASS** (0 unresolved markers)
- `npm run typecheck` (`tsc --noEmit`): **PASS** (0 errors)
- `npm run lint` (`eslint .`): **PASS** (0 errors; 5 pre-existing hook warnings in `.claude/worktrees/`)
- `npm run build` (`next build --webpack`): **PASS** (59/59 static & dynamic routes compiled)
- **Playwright AFTER QA (`scripts/audit/verify_consolidation_after.mjs`):**
  - Zero PAN (`AADTM5474F`) across `/`, `/governance-transparency`, `/csr-partnerships`, `/statutory-disclosures`, `/about`, `/donate`, `/contact`: **PASS (7/7)**
  - Bank credentials removed from `/statutory-disclosures`: **PASS**
  - `/governance-transparency` sanitized certificate modal preview & public download link (`/documents/mect-csr1-certificate-public.png`): **PASS**
  - Mobile drawer clean (no Darpan/CSR-1/bank link; includes `Governance & Transparency`): **PASS**
  - Zero horizontal overflow across `360px`, `390px`, `768px`, `1024px`, `1440px`: **PASS (5/5)**

### Before-and-After Screenshots
- **Before:** `audit/mect-consolidation/before/` (`01_homepage_desktop.png` … `08_mobile_drawer_before.png`)
- **After:** `audit/mect-consolidation/after/` (`01_homepage_after.png` … `10_mobile_drawer_after.png`)

---

## 6. FINAL ACCEPTANCE MATRIX

| ID | Acceptance Requirement | Status |
|---|---|---|
| 01 | Complete website and repository audit completed | **PASS** |
| 02 | Existing official PDFs inspected | **PASS** |
| 03 | Duplicate statutory information identified | **PASS** |
| 04 | Address discrepancies investigated | **PASS** |
| 05 | Sensitive information removed from public summaries | **PASS** |
| 06 | Original official documents preserved | **PASS** |
| 07 | Governance & Transparency section created or properly restructured | **PASS** |
| 08 | Approved registration information consolidated | **PASS** |
| 09 | Duplicate header information removed | **PASS** |
| 10 | Duplicate mobile drawer information removed | **PASS** |
| 11 | Duplicate footer information removed | **PASS** |
| 12 | Duplicate CSR page information removed | **PASS** |
| 13 | Other pages checked for repeated information | **PASS** |
| 14 | Bank credentials restricted to the appropriate donation area | **PASS** |
| 15 | Existing website content and functionalities preserved | **PASS** |
| 16 | Responsive visual QA completed | **PASS** |
| 17 | All existing quality gates passed | **PASS** |
| 18 | Before-and-after screenshots captured | **PASS** |
