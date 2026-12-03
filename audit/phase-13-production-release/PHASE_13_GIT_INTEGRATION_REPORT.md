# Phase 13 Git Integration & Release Scope Report

**Source Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Target Branch:** `main` (`99c8b1c4cb400be82c02b724c1bfc87a2b9da439`)  
**Audited Baseline:** `792ecbaf983a97c0f4bdbb758c6a6539ff43f417` (`80` commits ahead of `main`, `0` behind, `705` changed files)  

---

## 1. Complete 80-Commit Classification (`main..792ecba`)

- **Mobile-First Simplification & 3D Optimization (Phase 11–12):** `ad8719e`, `643303b`, `792ecba`
- **Production Remediation (Phase 9):** `a8f7ad3` (WhatsApp logs DTO), `7c4225c` (WCAG AA numeral contrast), `441c4f5` (`/terms` & `/privacy` links), `7a9c2f2`
- **Institutional Tree & Hero Media:** `569a6af` (Educational Institutions Tree), `294b8c1` (Hero photos), `07fc246`
- **Donor Auth, OIDC, WhatsApp & Payment Unification:** `2d60ea6`, `2eaaeb0`, `3e9bfe5`, `393377d`, `e7cb94d`, `c2de835`, `9408051`, `dcffadc`, `985bec4`
- **Content Deduplication & Governance Consolidation:** `8f2bb7b`–`d38154f`
- **Database Migrations (`3` additive, idempotent, zero-downtime migrations):**
  - `V19__whatsapp_volunteer_and_inquiry_templates.sql`
  - `V20__google_oidc_and_donor_identity_linking.sql`
  - `V21__seed_staging_admin_and_payment_unification.sql`

---

## 2. Phase 13 Security Hardening Commit (Included Before PR Merge)

- `backend/src/main/java/org/mahavirtrust/backend/security/JwtTokenProvider.java`
- `backend/src/main/java/org/mahavirtrust/backend/service/portal/OtpAuthService.java`
- `backend/src/main/resources/application.yml`
- `backend/src/main/java/org/mahavirtrust/backend/service/payment/CashfreePaymentGatewayService.java`
- `backend/src/main/java/org/mahavirtrust/backend/controller/AdminDonorController.java`
- `backend/src/test/java/org/mahavirtrust/backend/StagingOtpHardeningAndSafetyTests.java`
- `compose.production.yaml`, `deploy_vps.ps1`, `deploy_vps.bat`
