# MECT — DISCLOSURE CONTENT INVENTORY

**Organisation:** Mahaveer Educational & Charitable Trust (MECT / MAHAVIR TRUST)  
**Canonical Configuration:** [`src/config/institutionalDisclosures.ts`](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/src/config/institutionalDisclosures.ts)  
**Authoritative Public Page:** `/governance-transparency` ([`src/app/governance-transparency/page.tsx`](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/src/app/governance-transparency/page.tsx))  
**Date:** 2026-12-02

---

## 1. CENTRALIZED PUBLIC DISCLOSURE SCHEMA

All approved, public-facing institutional disclosures are sourced from `INSTITUTIONAL_DISCLOSURES` in `src/config/institutionalDisclosures.ts`:

### A. Institutional Identity
- **Legal Name:** Mahaveer Educational & Charitable Trust (`MECT`)
- **Legal Structure:** Irrevocable Public Charitable Trust (Indian Trusts Act, 1882)
- **Trust Deed:** Document No. `40311302194` (Book No. 4, Volume No. 45)
- **Execution / Registration Dates:** Executed `27 July 2013` / Registered `30 July 2013`
- **Registering Authority:** District Sub-Registrar, Balangir, Government of Odisha
- **Managing Trustee:** Er. Japabandhu Kampa (Founder Chairman cum Managing Trustee)
- **Honorary Mandate:** Trust Deed Clause XVI — strictly non-remunerative honorary service.

### B. Distinguished Offices
| Office Type | Location | Documentary Basis & Verification Note |
|---|---|---|
| **Registered Office** | Balangir, Odisha (`PIN: 767001 / 767002`) | Trust Deed Clause 3 specifies `At/Po/P.S/Dist-Balangir`. Filings list Rugudipara (`767001`) and Chandrasekhar Nagar (`767001/767002`); exact street standardization flagged for owner verification. |
| **Administrative & Corporate Liaison Office** | A1, 3rd Floor, Plot No. 387, Lewis Plaza, Lewis Road, BJB Nagar, Bhubaneswar, Odisha – 751014 | Listed as Corporate Office on MECT official letterhead (`10-03-2025`). |
| **Field & Project Operations** | Balangir & Puīntalā Block, Western Odisha | Community learning centres, vocational cohorts, and seasonal relief units. |

### C. Approved Public Registrations (Non-Sensitive Only)
| Registry | Identifier | Authority | Date / Reference |
|---|---|---|---|
| **MCA Form CSR-1** | `CSR00081063` | Registrar of Companies (ROC-Delhi), Ministry of Corporate Affairs | Approved `09-11-2024` (SRN: `N14617237`) |
| **NITI Aayog NGO Darpan** | `OR/2024/0466491` | NITI Aayog, Government of India | Active National Voluntary Sector Registry |
| **MoSJE e-Anudaan** | `OR/00040466` | Ministry of Social Justice & Empowerment, Govt. of India | Active Organization ID |

### D. Official Public Documents
1. **MCA CSR-1 Registration Approval Letter (Sanitized Public Copy)**
   - **File:** `public/documents/mect-csr1-certificate-public.png`
   - **Download Name:** `MECT-CSR1-Registration-CSR00081063-Public.png`
   - **Redaction Status:** Sensitive tax identifier (`PAN`) permanently masked on flattened pixel buffer; original file `public/documents/mect-csr1-certificate.png` preserved unchanged.
2. **Registered Public Charitable Trust Deed**
   - **Reference:** Doc No. `40311302194` (`30-07-2013`, District Sub-Registrar, Balangir)
   - **Public Handling:** Not published as raw scan due to personal trustee identifiers, thumbprints, and signatures; certified physical inspection available by appointment.

---

## 2. SENSITIVE & RESTRICTED DATA SEGREGATION

| Data Category | Classification | Public Website Policy |
|---|---|---|
| **Trust PAN (`AADTM5474F`)** | **Sensitive** | Excluded from `institutionalDisclosures.ts`, global JSON-LD, `StatutoryStrip`, `Header`, `Footer`, `CsrRegistrationSection`, `login`, `register`, `about`, `contact`, `donate`, `governance`, `statutory-disclosures`, and redacted from public CSR-1 image. |
| **SBI Bank Account, IFSC & UPI (`33341302498`, `SBIN0001701`, `86971610172@sbi`)** | **Restricted (Donation Flow Only)** | Restricted exclusively to `/donate`. Removed from `/statutory-disclosures` and `Header` navigation drawer. |
| **12A / 80G Historical Orders (AY 2024-25 to AY 2026-27)** | **Historical / FY 2026-27 Unconfirmed** | Presented strictly with neutral CA-review notice on `/governance-transparency`; no current-year tax deduction claims made. |
| **Trust Deed Personal PII (Thumbprints, Photos, Signatures)** | **Confidential** | Retained offline / in Secretariat physical archive only. |
