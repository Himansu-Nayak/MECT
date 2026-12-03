# MECT PHASE 31 — PDF & DOCUMENT FORENSIC CLEANUP REPORT

**Audit Date:** 2026-12-02  
**Scope:** All PDFs, certificate images, modal previews, and download links across the repository and public routes.

---

## 1. INVENTORY OF REPOSITORY DOCUMENTS & CERTIFICATES

| File Path | Publicly Served? | Inspection Findings | Action & Verification |
|---|---|---|---|
| `public/documents/mect-csr1-certificate.png` | **No** (Original backup preserved unchanged) | Official MCA ROC-Delhi CSR-1 letter (`CSR00081063`, `09-11-2024`, `SRN-N14617237`). Contains `PAN : AADTM5474F`. | Preserved untouched as original backup; **0** public route references remain (`hasUnredactedCert: false` across all 17 routes). |
| `public/documents/mect-csr1-certificate-public.png` | **Yes** (`/governance-transparency` & `/csr-partnerships`) | Flattened raster PNG generated via `scripts/audit/redact_csr1_public.mjs`. Original PAN pixels permanently overwritten with `PAN : [REDACTED FOR PUBLIC DISCLOSURE]`. | Verified visually and via Playwright modal/download check (`2/2 PASS`). |
| `public/reports/` | Empty | All synthetic PDFs were previously purged. | Verified empty; no stale PDFs or thumbnails. |
| `MECT Proposal - Jindal_compressed (1).pdf` | **No** (Repo root internal dossier only) | 71-page composite dossier containing scanned Trust Deed, PAN card, 12A/80G Form 10AC, CSR-1, Darpan, e-Anudaan, and Annual Reports. | Preserved untouched offline; never linked or served publicly. |
| `src/BPUT EXAMS - RESULTS.pdf` | **No** (Unlinked stray file in `src/`) | Unrelated university exam result PDF. | Preserved untouched per strict no-auto-delete rule; not served publicly. |

---

## 2. VERIFICATION OF PREVIOUSLY REQUESTED REMOVALS

1. **Public PAN / Certificate Redaction:** Permanently removed from `mect-csr1-certificate-public.png` at pixel level (not a CSS overlay); zero unrecoverable/hidden text layers (PNG has no text layer).
2. **Homepage & Section Cleanups:** Duplicate `13+ Years` cards, `Since 2013` story footer, `Clause XVI` floating plaques, `Archival Register` badges, `Physical Public Registry` cards, and `Deed Book 4, Vol 45, Pgs 32–48` badge removed; single short story card (*A Journey Built on Compassion*) verified in place.
3. **Preview & Download Consistency (`2/2 PASS`):**
   - `/governance-transparency`: Modal preview & download link both use `/documents/mect-csr1-certificate-public.png` (`MECT-CSR1-Registration-CSR00081063-Public.png`).
   - `/csr-partnerships`: Modal preview & download link both use `/documents/mect-csr1-certificate-public.png` (`MECT-CSR1-Registration-CSR00081063-Public.png`).
