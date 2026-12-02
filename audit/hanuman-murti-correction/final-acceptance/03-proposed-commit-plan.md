# STAGE 2 — PROPOSED COMMIT SEPARATION PLAN

> **Safeguard Notice:** No `git add`, `git commit`, `git push`, or `git merge` commands have been executed. This plan is a non-destructive recommendation for owner approval.

---

## Recommended Future Commits (Ordered)

### Commit 1 — Phase 30/31 Institutional Information Consolidation & Disclosures
- **Scope:** Authoritative institutional disclosure config, `/governance-transparency` hub, redacted CSR-1 public image, and statutory deduplication across pages/sections.
- **Files:**
  - `src/config/institutionalDisclosures.ts`
  - `src/app/governance-transparency/`
  - `src/components/governance/`
  - `public/documents/mect-csr1-certificate-public.png`
  - `content/org.ts`, `content/compliance.ts`, `src/config/org.ts`
  - `src/app/about/page.tsx`, `src/app/contact/page.tsx`, `src/app/csr-partnerships/page.tsx`, `src/app/donate/page.tsx`, `src/app/governance/page.tsx`, `src/app/login/page.tsx`, `src/app/register/page.tsx`, `src/app/statutory-disclosures/page.tsx`, `src/app/layout.tsx`
  - `src/components/Footer.tsx`, `src/components/Header.tsx`, `src/components/layout/StatutoryStrip.tsx`
  - `src/components/sections/ClosingTrustPledgeSection.tsx`, `src/components/sections/CsrRegistrationSection.tsx`, `src/components/sections/ReportsLibrarySection.tsx`, `src/components/sections/StatutoryGovernanceSection.tsx`, `src/components/sections/TailoredParticipationPathwaysSection.tsx`
  - `src/lib/about-content.ts`, `src/lib/homepage-content.ts`

### Commit 2 — Hanuman Murti Project UI/UX Refinement & 3D Viewport Consistency
- **Scope:** Homepage Campaign 02 card redesign, dedicated Location & Landmark panel (`Anilasari, Phitila, Balangir, Odisha` / `In Front of Mahaveer Vihar`), 3D viewport frame & overlay update, and campaign detail page alignment.
- **Pre-condition:** Owner decision on Stage 1 publication wording (`"Odisha’s Tallest Statue of Bajrangbali"` vs. neutral interim `"Hanuman Murti Project"`).
- **Files:**
  - `src/components/sections/DifferentiatedCampaignsSection.tsx`
  - `src/components/campaigns/HanumanMurti3DExperience.tsx`
  - `src/app/campaigns/hanuman-murti/page.tsx`

### Commit 3 — Global Announcement Ticker & Public-Facing Hanuman Murti Consistency
- **Scope:** Removal of `80–100 Ft` / `Proposed Monument` from ticker, campaigns directory, donation programme selector, nav config, and route registry.
- **Files:**
  - `src/components/layout/StatutoryTicker.tsx`
  - `src/app/campaigns/page.tsx`
  - `src/components/donation/DonationJourney.tsx`
  - `src/lib/config.ts`
  - `src/lib/routes.ts`

### Commit 4 — Audit Reports & Permanent QA Evidence (Optional / Separate Docs Commit)
- **Scope:** Markdown acceptance reports (`MECT_*.md`, `audit/hanuman-murti-correction/final-acceptance/*.md`, `audit/secret_scan_report.json`) — **excluding** `scripts/__pycache__/` and any temporary/redundant binary dumps.
