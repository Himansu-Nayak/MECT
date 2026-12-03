# STAGE 2 — COMPLETE GIT FORENSIC REVIEW

**Repository:** `https://github.com/Himanshu-Nayak/MECT` (local workspace `MAHAVIR TRUST`)  
**Branch:** `feat/complete-website-redefinition-and-deduplication`  
**HEAD Commit:** `a1272e0` (`fix(header): restore sticky header on desktop/mobile and fix fullscreen menu overlay`)  
**Upstream Tracking:** `origin/feat/complete-website-redefinition-and-deduplication`  
**Staged Changes:** None (`git diff --cached --stat` is empty)  
**Git Integrity (`git diff --check`):** 0 whitespace/conflict errors (5 LF/CRLF line-ending notices on Windows working tree)  

---

## 2.1 Classification of Working-Tree Changes

### GROUP A — HANUMAN MURTI APPROVED CHANGES (8 Tracked Files)
| File | Original Functionality | Current Change | Reason / Scope | Risk | Commit Ready? |
|---|---|---|---|---|---|
| `src/components/sections/DifferentiatedCampaignsSection.tsx` | Campaign 02 card (`Proposed Cultural Landmark`, `Proposed 80–100-Foot Hanuman Murti`) | Updated to `HANUMAN MURTI PROJECT`, `Odisha’s Tallest Statue of Bajrangbali`, dedicated Location & Landmark panel (`Anilasari, Phitila, Balangir, Odisha` / `In Front of Mahaveer Vihar`), framed 3D viewport header, structured `HANUMAN_MURTI` disclosure, antique-gold CTAs | Hanuman Murti UI/UX & content refinement | Low (UI-only) | Yes (subject to Stage 1 heading approval) |
| `src/components/campaigns/HanumanMurti3DExperience.tsx` | 3D viewport (`Proposed Monument • 80–100 Ft`, `80–100 FT ELEVATION`) | Updated hero badge to `ODISHA'S TALLEST STATUE OF BAJRANGBALI`, flex-wrap header (no overlap), `MONUMENTAL ELEVATION`, updated caption & `aria-label` | 3D viewport consistency & overlap fix | Low | Yes |
| `src/app/campaigns/hanuman-murti/page.tsx` | Campaign detail page with `Proposed 80–100-Foot` copy | Updated hero, overview, metadata, milestones, FAQs, and Location/Landmark panel; removed unverified `80–100-foot` labels | Campaign detail page alignment | Low | Yes |
| `src/components/layout/StatutoryTicker.tsx` | Global ticker (`Hanuman Murti (80–100 Ft)`, `Proposed 80–100-foot`) | Updated shortcut to `Hanuman Murti Project` and announcement text to approved project wording | Global announcement ticker consistency | Low | Yes |
| `src/app/campaigns/page.tsx` | Campaigns directory card (`Proposed Monument • 80–100 Ft`) | Updated badge, heading, location/landmark, and metadata | Directory consistency | Low | Yes |
| `src/components/donation/DonationJourney.tsx` | `HANUMAN_MURTI` programme option (`Proposed 80–100-foot`) | Updated `name` and `description` to approved project identity & location | Donation flow consistency | Low (payment logic untouched) | Yes |
| `src/lib/config.ts` | Nav menu item (`The Grand Hanuman Murti Project`, `80–100 ft`) | Updated nav label & description | Navigation metadata consistency | Low | Yes |
| `src/lib/routes.ts` | Route registry entry (`CAMPAIGN_HANUMAN_MURTI`) | Updated route label, SEO title, and description | Route metadata consistency | Low | Yes |

### GROUP B — PHASE 30/31 CONSOLIDATION & HEADER/DISCLOSURE CHANGES (22 Tracked Files + 3 Untracked App Paths)
| Scope | Files | Functionality & Status | Commit Ready? |
|---|---|---|---|
| **Central Institutional Disclosures** | `src/config/institutionalDisclosures.ts` (new), `content/org.ts`, `content/compliance.ts`, `src/config/org.ts` | Authoritative single-source institutional disclosures (registered/admin office, CSR-1, 12A/80G, contact, redacted bank/statutory refs) | Yes (Phase 30/31 complete) |
| **Governance & Transparency Page** | `src/app/governance-transparency/` (new), `src/components/governance/` (new), `src/app/governance/page.tsx`, `src/app/statutory-disclosures/page.tsx`, `src/components/sections/StatutoryGovernanceSection.tsx`, `src/components/sections/CsrRegistrationSection.tsx`, `src/components/sections/ReportsLibrarySection.tsx` | Consolidated institutional disclosure hub & deduplicated statutory banners | Yes |
| **Header, Footer & Layout Polish** | `src/components/Header.tsx`, `src/components/Footer.tsx`, `src/components/layout/StatutoryStrip.tsx`, `src/app/layout.tsx` | Sticky header, fullscreen mobile menu, consolidated footer disclosures | Yes |
| **Page Content Deduplication** | `src/app/about/page.tsx`, `src/app/contact/page.tsx`, `src/app/csr-partnerships/page.tsx`, `src/app/donate/page.tsx`, `src/app/login/page.tsx`, `src/app/register/page.tsx`, `src/components/sections/ClosingTrustPledgeSection.tsx`, `src/components/sections/TailoredParticipationPathwaysSection.tsx`, `src/lib/about-content.ts`, `src/lib/homepage-content.ts` | Removed duplicate statutory/deed/registry notices and aligned links to `/governance-transparency` | Yes |
| **Public CSR-1 Redacted Asset** | `public/documents/mect-csr1-certificate-public.png` (new) | Redacted public-safe CSR-1 image | Yes |

### GROUP C — UNRELATED / REVIEW-SEPARATELY TRACKED CHANGES
- `audit/secret_scan_report.json` (modified): Updated secret scan report from Phase 30/31. Contains only masked/redacted patterns (`AIDA...[REDACTED 16 chars]`, `gsk_...[REDACTED 52 chars]`). Should be grouped with audit documentation, not application code commits.

### GROUP D — UNTRACKED AUDIT ARTIFACTS & SCRIPTS
- **Top-level Phase 30/31 Reports (`MECT_*.md`):** 10 markdown audit/acceptance/rollback reports. Preserve in repo docs commit or archive per owner preference.
- **Audit Directories (`audit/hanuman-murti-correction/`, `audit/mect-consolidation/`, `audit/mect-content-cleanup/`, `audit/mect-final-production-acceptance/`, `audit/mect-phase-30-release/`, `audit/phase-31/`):** Screenshots, verification JSONs, and acceptance reports. Preserve as QA evidence; exclude raw temporary screenshots from app code commits unless desired in an audit docs commit.
- **Ad-hoc Audit & Debug Scripts (`scripts/*.py`, `scripts/*.mjs`, `scripts/audit/`, `scripts/__pycache__/`):** Exclude `__pycache__/` completely; review/commit only permanent QA scripts if desired.

---

## 2.2 Secret & Security Review

- **Tracked `git diff` scan:** 0 real secrets, API keys, passwords, or private keys introduced in code. Only masked/redacted strings exist in `audit/secret_scan_report.json`.
- **Untracked `.env.local`:** Properly gitignored (`tracked: false`); contains runtime environment keys and must **never** be staged or committed.
- **Public CSR-1 Asset:** `public/documents/mect-csr1-certificate-public.png` is the redacted public version.
