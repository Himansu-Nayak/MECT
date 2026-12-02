# MECT OWNER ACCEPTANCE CHECKLIST (PHASE 30)

**Organisation:** Mahaveer Educational & Charitable Trust (MECT / MAHAVIR TRUST)  
**Target Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Canonical Disclosures Route:** `/governance-transparency`

---

## 1. TECHNICAL & SECURITY VERIFICATION (COMPLETED)

- [x] `npm run check:confirm` passed (0 unresolved `{{CONFIRM}}` markers)
- [x] `npm run typecheck` passed (0 TypeScript errors)
- [x] `npm run lint` passed (0 ESLint errors)
- [x] `npm run scan:secrets` passed (0 secrets in tracked working tree)
- [x] `npm run build` passed (59/59 routes compiled cleanly)
- [x] Dedicated `/governance-transparency` page created and verified across `360px`, `390px`, `768px`, `1024px`, `1440px` (0px overflow, sticky header `top: 0`)
- [x] PAN (`AADTM5474F`) removed from all general pages, header, footer, and global JSON-LD
- [x] Sanitized public CSR-1 certificate (`public/documents/mect-csr1-certificate-public.png`) created with PAN permanently redacted; original preserved unchanged
- [x] Bank account, IFSC, and UPI credentials restricted exclusively to `/donate`
- [x] Mobile drawer cleaned (removed Darpan, CSR-1, Deed No., and bank link; added `Governance & Transparency`)

---

## 2. OWNER DECISIONS & SIGN-OFF REQUIRED BEFORE DEPLOYMENT

- [ ] **1. Balangir Registered Office Standardization:** Confirm which street/PIN should be displayed as the canonical Registered Office line (`Rugudipara, Balangir – 767001` per letterhead vs `Chandrasekhar Nagar, Balangir – 767001 / 767002` per MCA CSR-1 & Form 10AC).
- [ ] **2. Official Email Confirmation:** Confirm whether `mectbbsr13@gmail.com` is the sole official public email (vs `mect27072013@gmail.com` / `mectpuintala@gmail.com` / `mect220@gmail.com`).
- [ ] **3. Helpline Verification (`+91 94382 95223`):** Confirm telecom/SIM documentation for `+91 94382 95223`.
- [ ] **4. SBI Bank Passbook Verification:** Confirm Account `33341302498`, IFSC `SBIN0001701`, and UPI `86971610172@sbi` against the physical SBI passbook.
- [ ] **5. FY 2026–27 Section 12A & 80G Status:** Confirm with Chartered Accountant whether provisional Form 10AC orders (`AY 2024-25 to AY 2026-27`) have been renewed for FY 2026–27 (neutral unconfirmed notice remains active until confirmed).
- [ ] **6. Legacy `/governance` URN Cleanup (Optional Pre-Release Polish):** Approve removing the PAN-prefixed `12A`/`80G` URNs (`AADTM5474FE20231` / `AADTM5474FF20241`) from `src/app/governance/page.tsx` lines 74 & 79 so 0 PAN-prefixed strings remain anywhere.
- [ ] **7. Commit & Deploy Approval:** Approve committing the verified consolidation changes to `feat/complete-website-redefinition-and-deduplication`, pushing to GitHub, and deploying `mect-frontend:production` to the Hostinger VPS.
