/**
 * MECT Centralized Institutional Disclosures Configuration
 * (`src/config/institutionalDisclosures.ts`)
 *
 * Single source of truth for approved, public-facing institutional & statutory disclosures.
 * STRICT SECURITY RULE:
 * - Never include sensitive tax identifiers (PAN), personal IDs, private contacts,
 *   or bank account credentials in this client-accessible disclosure config.
 * - All bank transfer credentials belong exclusively in `/donate` (`src/config/org.ts`).
 */

export interface InstitutionalOfficeRecord {
  readonly label: string;
  readonly address: string;
  readonly verificationNote: string;
}

export interface StatutoryRegistrationItem {
  readonly id: string;
  readonly title: string;
  readonly registrationNumber: string;
  readonly authority: string;
  readonly dateOrValidity: string;
  readonly status: string;
  readonly summary: string;
}

export interface OfficialPublicDocument {
  readonly id: string;
  readonly title: string;
  readonly issuingAuthority: string;
  readonly documentDate: string;
  readonly referenceNumber: string;
  readonly previewImageSrc: string | null;
  readonly downloadFileName: string | null;
  readonly availabilityNote: string;
}

export const DISCLOSURE_ROUTE = "/governance-transparency" as const;

export const INSTITUTIONAL_DISCLOSURES = {
  route: DISCLOSURE_ROUTE,
  pageTitle: "Governance & Transparency",
  pageSubtitle:
    "Single authoritative register of Mahaveer Educational & Charitable Trust's verified institutional identity, statutory registrations, official public documents, and governance disclosures.",

  identity: {
    legalName: "Mahaveer Educational & Charitable Trust",
    shortName: "MECT",
    legalStructure: "Irrevocable Public Charitable Trust (Indian Trusts Act, 1882)",
    trustDeedNumber: "40311302194",
    trustDeedBookVolume: "Book No. 4, Volume No. 45",
    subRegistrar: "District Sub-Registrar, Balangir, Government of Odisha",
    executedDate: "27 July 2013",
    registeredDate: "30 July 2013",
    managingTrustee: "Er. Japabandhu Kampa",
    managingTrusteeRole: "Founder Chairman cum Managing Trustee",
    honoraryMandate:
      "Under Trust Deed Clause XVI, all Trustees serve strictly in an honorary capacity without salary, sitting fees, or personal remuneration.",
  },

  offices: {
    registered: {
      label: "Registered Office (per Trust Deed Clause 3)",
      address: "Balangir, Odisha (PIN: 767001 / 767002)",
      verificationNote:
        "Trust Deed Clause 3 specifies At/Po/P.S/Dist-Balangir. Official filings list Rugudipara (767001) and Chandrasekhar Nagar (767001/767002); exact street standardization is pending owner confirmation.",
    } satisfies InstitutionalOfficeRecord,
    administrative: {
      label: "Administrative & Corporate Liaison Office",
      address:
        "A1, 3rd Floor, Plot No. 387, Lewis Plaza, Lewis Road, BJB Nagar, Bhubaneswar, Odisha – 751014",
      verificationNote: "Listed as Corporate Office on MECT official correspondence letterhead.",
    } satisfies InstitutionalOfficeRecord,
    operational: {
      label: "Field & Project Operations",
      address: "Balangir & Puīntalā Block, Western Odisha",
      verificationNote: "Community learning centres, vocational cohorts, and seasonal relief units.",
    } satisfies InstitutionalOfficeRecord,
  },

  registrations: [
    {
      id: "mca-csr1",
      title: "MCA Form CSR-1 Registration",
      registrationNumber: "CSR00081063",
      authority: "Office of the Registrar of Companies (ROC-Delhi), Ministry of Corporate Affairs",
      dateOrValidity: "Approved 09-11-2024 (SRN: N14617237)",
      status: "Active — Schedule VII Eligible",
      summary:
        "Registered under Section 135 of the Companies Act, 2013 and Companies (CSR Policy) Rules for undertaking CSR activities.",
    },
    {
      id: "ngo-darpan",
      title: "NITI Aayog NGO Darpan Enrollment",
      registrationNumber: "OR/2024/0466491",
      authority: "NITI Aayog, Government of India",
      dateOrValidity: "Enrolled (National Voluntary Sector Registry)",
      status: "Active Listing",
      summary:
        "Official Unique ID recorded on the NITI Aayog NGO Darpan portal in partnership with NIC.",
    },
    {
      id: "mosje-anudaan",
      title: "MoSJE e-Anudaan Portal Enrollment",
      registrationNumber: "OR/00040466",
      authority: "Ministry of Social Justice & Empowerment, Government of India",
      dateOrValidity: "Enrolled Organization ID",
      status: "Active Listing",
      summary:
        "Registered on the e-Anudaan social welfare organization registry.",
    },
  ] satisfies readonly StatutoryRegistrationItem[],

  documents: [
    {
      id: "doc-csr1-public",
      title: "MCA CSR-1 Registration Approval Letter (Sanitized Public Copy)",
      issuingAuthority: "Registrar of Companies, ROC-Delhi, Ministry of Corporate Affairs",
      documentDate: "09-11-2024",
      referenceNumber: "CSR00081063 (SRN: N14617237)",
      previewImageSrc: "/documents/mect-csr1-certificate-public.png",
      downloadFileName: "MECT-CSR1-Registration-CSR00081063-Public.png",
      availabilityNote:
        "Public copy with sensitive tax identifier (PAN) permanently redacted. Original digitally signed letter retained in Secretariat records.",
    },
    {
      id: "doc-trust-deed",
      title: "Registered Public Charitable Trust Deed",
      issuingAuthority: "District Sub-Registrar, Balangir, Government of Odisha",
      documentDate: "30-07-2013",
      referenceNumber: "Doc No. 40311302194 (Book 4, Vol 45)",
      previewImageSrc: null,
      downloadFileName: null,
      availabilityNote:
        "Original registered deed contains personal trustee identifiers and signatures; certified copy is available for formal inspection by appointment.",
    },
  ] satisfies readonly OfficialPublicDocument[],

  governanceDisclosures: [
    {
      title: "Honorary Non-Remunerative Governance (Clause XVI)",
      detail:
        "Trustees receive zero salary, sitting fees, or personal commissions. Only actual, documented, and vouched operational expenses may be reimbursed under Board ledger controls.",
    },
    {
      title: "Tax Exemption & Contribution Eligibility Notice (FY 2026–27)",
      detail:
        "Historical CBDT Form 10AC provisional orders (Section 12A & Section 80G) dated 29-01-2024 covered AY 2024–25 to AY 2026–27. Current tax deduction eligibility for FY 2026–27 remains subject to Chartered Accountant confirmation and applicable law.",
    },
    {
      title: "Direct Banking & Receipting Policy",
      detail:
        "MECT accepts voluntary contributions strictly through verified banking channels documented on the Donate page. Official serialized receipts are issued after ledger reconciliation.",
    },
    {
      title: "Public Records & Annual Audits",
      detail:
        "Annual accounts and statutory filings are maintained by the Secretariat. Scanned CA-signed annual financial statements will be published once finalized for public release.",
    },
  ],
} as const;
