# STAGE 1 — DOCUMENTARY VERIFICATION OF THE TALLEST-STATUE CLAIM

**Project:** Hanuman Murti Project  
**Requested Public-Facing Title:** `"Odisha’s Tallest Statue of Bajrangbali"`  
**Location:** Anilasari, Phitila, Balangir, Odisha  
**Landmark:** In Front of Mahaveer Vihar  
**Organisation:** Mahaveer Educational & Charitable Trust (MECT)  
**Audit Date:** 2026-12-02  

---

## 1.1 Verification Decision Summary

**Classification:** **STATUS C — UNVERIFIED**

**Rationale:**  
1. No primary project documentation in the repository (no Detailed Project Report, no sanctioned architectural drawings, no structural engineering specifications, no government clearances, and no Trust board resolution) establishes a verified or sanctioned height for MECT's Hanuman Murti Project.
2. Previous conceptual website copy referenced an unverified height range of `80–100 feet`, which has since been removed from public-facing copy pending documentary proof.
3. Comparative evidence from Odisha establishes that the **Abhaya Anjaneya Statue at Damanjodi (NALCO Township, Koraput District)** stands at **108 feet 9 inches (108.9 ft / ~33.1 m)** — meaning that if MECT's final sanctioned statue height were 80–100 feet, the superlative `"Odisha’s Tallest Statue of Bajrangbali"` would be **factually contradicted (Status D)**. Until sanctioned engineering drawings prove a strictly taller height under comparable measurement definitions (statue-only vs. statue-plus-pedestal), the claim remains **UNVERIFIED** and **must remain held for owner/trustee documentary sign-off prior to publication**.

---

## 1.2 Primary Documentary Evidence Audit (MECT Repository)

| Document / Artifact Type | Searched Locations | Finding |
|---|---|---|
| Detailed Project Report (DPR) | `public/documents/`, `content/`, `docs/`, `src/` | **NOT FOUND** |
| Sanctioned Architectural Drawings / Elevation Blueprints | `public/documents/`, `public/images/`, `docs/` | **NOT FOUND** (only conceptual 3D WebGL/SVG artwork in `HanumanMurti3DExperience.tsx`) |
| Structural Design / Soil Bearing Specifications | `docs/`, `content/` | **NOT FOUND** |
| Official Trust Board Resolution approving height/design | `public/documents/`, `content/` | **NOT FOUND** |
| Government / District Administration Permissions | `public/documents/`, `docs/` | **NOT FOUND** |
| Existing Official Documents in Repository | `public/documents/mect-csr1-certificate.png`, `mect-csr1-certificate-public.png` | CSR-1 Registration Certificate only (unrelated to Hanuman Murti dimensions) |

> **Note:** Previous website copy (`80–100 feet`) and AI-generated/promotional descriptions are **not** treated as documentary proof.

---

## 1.3 Comparative Odisha Hanuman Statue Evidence Matrix

| # | Statue Name | Location | District | Reported Height | Pedestal Included? | Status | Source & Date | Authoritative Assessment |
|---|---|---|---|---|---|---|---|---|
| 1 | **Abhaya Anjaneya Statue (NALCO Township)** | Damanjodi | Koraput | **108 ft 9 in (108.9 ft / ~33.1 m)** | Reported as overall statue/monument height in regional & travel documentation (pedestal breakdown not uniformly specified across secondary sources) | **Completed** (Inaugurated March 2017) | BhaktiBharat; AmazingTourIndia; AmaKoraput; IndiaTimes (March 2017 / secondary reporting) | Widely cited in Odisha reporting as the tallest completed Hanuman statue in Odisha; requires primary NALCO/temple engineering confirmation only if comparing statue-only vs. pedestal-included heights. |
| 2 | **Hanuman Vatika Statue** | Rourkela | Sundargarh | **75 ft (74 ft 9 in / ~23 m)** | Reported as statue height inside 13-acre complex | **Completed** (Inaugurated 1994 by CM Biju Patnaik) | Wikipedia (`Hanuman Vatika, Rourkela`); Svastika | Established public landmark; clearly shorter than Damanjodi (108.9 ft). |
| 3 | **Chandaka / Daruthenga Hanuman Statue** | Near Daruthenga / Chandaka | Khordha (Bhubaneswar) | **~48 ft** (unconfirmed local reporting) | Unspecified in secondary video sources | **Completed** | Regional video/local reporting | Secondary/non-authoritative estimate only; well below 108.9 ft. |
| 4 | **MECT Hanuman Murti Project** | Anilasari, Phitila (In Front of Mahaveer Vihar) | Balangir | **UNVERIFIED** (no DPR/blueprint; prior unverified website copy stated `80–100 ft`) | N/A (no sanctioned drawing) | **Planning / Feasibility** (not constructed) | MECT Repository (`src/app/campaigns/hanuman-murti/page.tsx`) | **Insufficient:** No primary engineering or Trust resolution height document exists in repo. |

---

## 1.4 Source Reliability & Evidence Gaps

### Missing Documents Required to Verify the Claim
1. **Sanctioned Architectural Elevation Drawing / DPR** issued by a licensed structural engineer or temple architect stating:
   - Exact **statue height** (feet/meters, excluding pedestal).
   - Exact **pedestal / plinth height** (feet/meters).
   - Exact **total monument height** (statue + pedestal).
2. **Official MECT Board Resolution** authorizing the final sanctioned dimensions and site plan at `Anilasari, Phitila, Balangir, Odisha`.
3. **Comparable Measurement Audit** confirming MECT's sanctioned statue-only (or total monument) height strictly exceeds Damanjodi's **108 ft 9 in** under identical measurement criteria.

---

## 1.5 Publication Safeguard & Recommendation

- **Current State:** The requested heading `"Odisha’s Tallest Statue of Bajrangbali"` is implemented in the local staging build per owner UI instruction, while unverified `80–100 ft` height claims have been removed from all public-facing pages.
- **Publication Hold:** Because the comparative claim is **STATUS C — UNVERIFIED** (and would be **CONTRADICTED** if the final height is under 108.9 ft), **do not publish `"Odisha’s Tallest Statue of Bajrangbali"` to production without either:**
  1. Supplying sanctioned DPR / engineering drawings confirming a height strictly greater than 108.9 ft, **OR**
  2. Switching the public-facing main heading to the neutral, factually accurate interim title: **`"Hanuman Murti Project"`** (with subtitle `"Sacred Cultural Landmark at Anilasari, Phitila, Balangir, Odisha"`).
