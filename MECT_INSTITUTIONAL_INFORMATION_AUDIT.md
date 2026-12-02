# MECT — INSTITUTIONAL INFORMATION AUDIT & DISCREPANCY INVENTORY

**Organisation:** Mahaveer Educational & Charitable Trust (MECT / MAHAVIR TRUST)  
**Production Website Inspected:** `https://mect.org.in/`  
**Repository:** `https://github.com/Himansu-Nayak/MECT` (branch `feat/complete-website-redefinition-and-deduplication`)  
**Audit Date:** 2026-12-01  
**Audit Scope:** Live public pages, desktop & mobile navigation, components, TypeScript/JSON config, and all repository PDF/image documents.

---

## 1. EXECUTIVE SUMMARY OF LIVE WEBSITE & REPOSITORY FINDINGS

An exhaustive scan of `https://mect.org.in/` (captured in `audit/mect-consolidation/before/live_before_scan.json`) and the repository codebase revealed **widespread duplication and public exposure of sensitive/statutory data**:

1. **Global Exposure via `StatutoryStrip.tsx`:** `SiteLayout.tsx` renders `<StatutoryStrip />` on **every public page**, exposing the Trust's **PAN (`AADTM5474F`)**, **MCA CSR-1 (`CSR00081063`)**, and **NGO Darpan (`OR/2024/0466491`)** across `/`, `/about`, `/donate`, `/contact`, `/programmes`, and all other routes.
2. **Header / Mobile Drawer Clutter & Bank Link Leak:** `Header.tsx` (`#fullscreen-editorial-overlay`) embeds the Trust Deed number (`40311302194`), NGO Darpan ID (`OR/2024/0466491`), CSR-1 ID (`CSR00081063`), and a direct `"View Official Bank Transfer Credentials"` link inside the navigation drawer.
3. **Unredacted Certificate Exposure:** `public/documents/mect-csr1-certificate.png` (displayed and downloadable in `CsrRegistrationSection.tsx`) contains the Trust's **PAN (`AADTM5474F`)** and **Balangir address** directly in the image.
4. **Bank Account Credentials Outside Donation Flow:** `src/app/statutory-disclosures/page.tsx` (lines 365–378) publicly prints the SBI Account Number (`33341302498`), IFSC (`SBIN0001701`), and UPI ID (`86971610172@sbi`) outside the `/donate` portal.
5. **Address Conflict Across Site & Documents:** `src/config/org.ts` and `content/org.ts` label the Bhubaneswar Lewis Plaza address as `addresses.registered` (`Headquarters & Secretariat`), contradicting the **Registered Trust Deed**, **MCA CSR-1 letter**, and **Income Tax Form 10AC orders**, all of which establish **Balangir, Odisha** as the Registered Office and **Bhubaneswar** as the Corporate/Administrative Office.
6. **JSON-LD Metadata Exposure:** `src/app/layout.tsx` injects `taxID: AADTM5474F` and all statutory identifiers globally into `<head>` on every page.

---

## 2. MASTER AUDIT INVENTORY TABLE

| Information | Existing Locations (Files & Routes) | Source Document | Classification | Required Action |
|---|---|---|---|---|
| **Trust Identity & Founding** | `Header.tsx`, `Footer.tsx`, `CinematicHero.tsx`, `InstitutionalStorySection.tsx`, `about/page.tsx`, `layout.tsx`, `content/org.ts` | Registered Trust Deed No. `40311302194` (executed `27-07-2013`, registered `30-07-2013`, Balangir Sub-Registrar) | **Public** | Keep concise name/tagline in Header & Footer; move full deed metadata to `/governance-transparency` |
| **PAN (`AADTM5474F`)** | `StatutoryStrip.tsx` (every page), `layout.tsx` (JSON-LD), `CsrRegistrationSection.tsx`, `StatutoryGovernanceSection.tsx`, `TailoredParticipationPathwaysSection.tsx`, `about-content.ts`, `statutory-disclosures/page.tsx`, `governance/page.tsx`, `ReportsLibrarySection.tsx`, `public/documents/mect-csr1-certificate.png` | Income Tax PAN Card (`MECT Proposal - Jindal_compressed (1).pdf` p. 27) & MCA CSR-1 Letter | **Sensitive** | **Remove from all public pages, JSON-LD, and summaries; redact from public CSR-1 certificate copy** |
| **MCA CSR-1 (`CSR00081063`, SRN `N14617237`, `09-11-2024`)** | `StatutoryStrip.tsx` (every page), `Header.tsx` (drawer), `layout.tsx`, `CsrRegistrationSection.tsx`, `StatutoryGovernanceSection.tsx`, `TailoredParticipationPathwaysSection.tsx`, `csr-partnerships/page.tsx`, `contact/page.tsx`, `governance/page.tsx`, `statutory-disclosures/page.tsx` | MCA ROC-Delhi Approval Letter (`public/documents/mect-csr1-certificate.png` & PDF p. 28) | **Official** | **Consolidate into `/governance-transparency` + concise summary/link in `/csr-partnerships`** |
| **NGO Darpan (`OR/2024/0466491`)** | `StatutoryStrip.tsx` (every page), `Header.tsx` (drawer), `layout.tsx`, `homepage-content.ts` (marquee), `StatutoryGovernanceSection.tsx`, `CsrRegistrationSection.tsx`, `governance/page.tsx`, `statutory-disclosures/page.tsx`, `about-content.ts` | NITI Aayog Certificate of Enrollment (`MECT Proposal - Jindal_compressed (1).pdf` p. 33) | **Official** | **Consolidate into `/governance-transparency` only; remove from header/drawer/marquee/other pages** |
| **MoSJE e-Anudaan (`OR/00040466`)** | `homepage-content.ts` (marquee), `CsrRegistrationSection.tsx`, `StatutoryGovernanceSection.tsx`, `statutory-disclosures/page.tsx` | MoSJE Certificate of Enrollment (`MECT Proposal - Jindal_compressed (1).pdf` p. 34) | **Official** | **Consolidate into `/governance-transparency` only** |
| **Section 12A & 80G Orders (`AADTM5474FE20231` / `AADTM5474FF20241`, `29-01-2024`, AY 2024-25 to AY 2026-27)** | `layout.tsx`, `homepage-content.ts`, `CsrRegistrationSection.tsx`, `StatutoryGovernanceSection.tsx`, `governance/page.tsx`, `statutory-disclosures/page.tsx`, `donate/page.tsx`, `about-content.ts`, `TaxStatusNotice.tsx` | CBDT Form 10AC Orders (`MECT Proposal - Jindal_compressed (1).pdf` pp. 29–32) | **Official / Historical (FY 2026-27 Unconfirmed)** | **Consolidate historical record & neutral notice in `/governance-transparency`; remove URN/DIN numbers from general pages** |
| **Office Addresses (Balangir vs Bhubaneswar)** | `src/config/org.ts`, `content/org.ts`, `Footer.tsx`, `contact/page.tsx`, `about/page.tsx`, `governance/page.tsx`, `StatutoryGovernanceSection.tsx`, `ClosingTrustPledgeSection.tsx`, `layout.tsx` | Trust Deed Clause 3 (Balangir), MCA CSR-1 (Balangir `767001`), Form 10AC (Balangir `767002`), Proposal Letterhead p. 1 (Regd: Balangir, Corp: Bhubaneswar `751014`) | **Verify / Discrepancy** | **Correct mislabeling: Balangir = Registered Office (flag street/PIN variants for owner); Bhubaneswar = Administrative/Corporate Office** |
| **Helpline (`+91 94382 95223`) & Email (`mectbbsr13@gmail.com`)** | `Header.tsx` (drawer), `Footer.tsx`, `contact/page.tsx`, `ClosingTrustPledgeSection.tsx`, `about/page.tsx`, `src/config/org.ts`, `content/org.ts` | Owner-designated in `OWNER_DECISIONS.md`; proposal p. 1 lists `mect27072013@gmail.com`; Annual Report cover p. 35 lists `mectpuintala@gmail.com` | **Contact (Owner-Approved)** | **Keep primary contact in `/contact` & clean Footer; flag email variants (`mectbbsr13@gmail.com` vs `mect27072013@gmail.com`) for owner** |
| **SBI Bank & UPI Credentials (`33341302498`, `SBIN0001701`, `86971610172@sbi`)** | `DonationJourney.tsx`, `donate/page.tsx`, `statutory-disclosures/page.tsx` (line 365), `Header.tsx` (drawer link), `src/config/org.ts`, `content/org.ts`, `src/lib/content-registry.ts` | Owner passbook verification pending (`OWNER_DECISIONS.md`) | **Restricted / Donation Only** | **Restrict exclusively to `/donate`; remove from `/statutory-disclosures` and `Header.tsx` drawer** |

---

## 3. INSPECTION OF REPOSITORY DOCUMENTS & PDFS

| Document File | Issuing Authority & Date | Key Identifiers & Address on Document | Sensitive / Confidential Content | Website Alignment & Action |
|---|---|---|---|---|
| `public/documents/mect-csr1-certificate.png` | **MCA / Registrar of Companies (ROC-Delhi)**, `09-11-2024` (digitally signed `2024-11-19`) | `CSR00081063`, `SRN-N14617237`, `PAN: AADTM5474F`; Address: `CHANDRASEKHAR NAGAR, POST. RAJEDNRA COLLAGE, BALANGIR, OR, 767001` | **Exposes `PAN : AADTM5474F`** | **Keep original unchanged; create sanitized public PNG (`mect-csr1-certificate-public.png`) with PAN permanently masked out** |
| `MECT Proposal - Jindal_compressed (1).pdf` (71 pages, repo root — not in `public/`) | Composite dossier: Proposal (`10/03/2025`), Trust Deed (`27-07-2013` / `30-07-2013`), PAN card, CSR-1 (`09-11-2024`), 12A/80G Form 10AC (`29-01-2024`), Darpan (`OR/2024/0466491`), e-Anudaan (`OR/00040466`), Annual Reports 2021–24 | Deed No. `40311302194`, Book 4 Vol 45; Registered Office: `At/Po/P.S/Dist-Balangir` (Deed Clause 3) / `Rugudipara, Balangir-767001` (Letterhead) / `Chandrasekhar Nagar, Balangir-767002` (Form 10AC); Corp Office: `Lewis Plaza, Bhubaneswar-751014` | **Contains trustees' thumbprints, passport photos, signatures, personal addresses, PAN card scan, and third-party text artifacts (p. 48/64)** | **Internal reference dossier only — never publish raw PDF publicly** |
| `src/BPUT EXAMS - RESULTS.pdf` | Biju Patnaik University of Technology (unrelated academic exam result PDF) | Unrelated to MECT trust disclosures | Student exam records | **Stray file in `src/` — not linked anywhere; leave untouched or archive** |

---

## 4. PHASE 2 — ADDRESS & STATUTORY DISCREPANCIES FLAGGED FOR OWNER VERIFICATION

1. **Registered Office vs Administrative Office (RESOLVED IN STRUCTURE, STREET VARIANT FLAGGED):**
   - **Verified from Trust Deed Clause 3 & Government Certificates:** The **Registered Office** is in **Balangir, Odisha** (NOT Bhubaneswar).
   - **Unresolved Balangir Street/PIN Variants (Flagged for Owner):**
     - Trust Deed Clause 3: `At/Po/P.S/Dist-Balangir, State of Orissa`
     - Proposal Letterhead (10/03/2025) & Annual Reports (2021–24): `Near Sai Mandir, Rugudipara, Balangir-767001 (Odisha)`
     - MCA CSR-1 Letter (09-11-2024): `Chandrasekhar Nagar, Post. Rajendra College, Balangir, OR, 767001`
     - CBDT Form 10AC 12A/80G Orders (29-01-2024): `Plot No 1592/9994 Kampa Tower, Near LIC Office, Chandrasekhar Nagar, Rajendra College S.O, Balangir, Odisha - 767002`
   - **Verified Administrative / Corporate Office:** `A1, 3rd Floor, Plot No. 387, Lewis Plaza, Lewis Road, BJB Nagar, Bhubaneswar, Odisha – 751014`.
2. **Email Address Variants (Flagged for Owner):**
   - Website & `src/config/org.ts`: `mectbbsr13@gmail.com` (and `mect220@gmail.com` in `scholarshipIntake`).
   - Proposal Letterhead (10/03/2025): `mect27072013@gmail.com`.
   - Annual Report Covers (2021–24): `mectpuintala@gmail.com`.
3. **FY 2026-27 Section 12A / 80G Status (Flagged for CA/Owner):**
   - Form 10AC provisional orders dated `29-01-2024` cover **AY 2024-25 to AY 2026-27** (ending FY 2025-26). Current FY 2026-27 renewal/regularization under the Income-tax Act remains **unconfirmed**; neutral wording is enforced.
4. **Helpline Number (`+91 94382 95223`):**
   - Owner-approved in `OWNER_DECISIONS.md`; documentary telecom/SIM verification remains pending.
