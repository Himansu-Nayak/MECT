# PHASE 13.3A — AUTOMATED REGRESSION REPORT

## 1. Backend Test Suite (`mvn -f backend/pom.xml test`)
- **Result:** `Tests run: 178, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- **New Security Regression Suite:** `Phase13ReviewClosureSecurityTests` (5 tests):
  - `googleTokenVerifier_blankClientId_failsClosed`
  - `globalExceptionHandler_malformedJson_doesNotLeakParserInternals`
  - `whatsappConsentUpdate_preservesSmsConsent`
  - `guestManualClaim_withStrangerEmailOrPhone_doesNotLinkToStrangerPortalUser`
  - `submitManualSbiUtrClaim_existingPortalDonation_rejectsUnauthorizedCaller`
- **Compilation Fix:** Fixed pre-existing entity/field typo in `StagingOtpHardeningAndSafetyTests.test17_simulatedReceiptDisplaysStagingDisclaimerBanner` (`DonationProgramme`, removed non-existent `setCreatedAt`).

## 2. Frontend Quality, Security & Build Gates
- `npm run check:confirm`: **PASS** (`0 unresolved {{CONFIRM: ...}} markers found`)
- `npm run typecheck`: **PASS** (`tsc --noEmit`, 0 errors)
- `npm run lint`: **PASS** (`eslint .`, 0 errors, 10 pre-existing hook warnings in unrelated chart/worktree files)
- `npm run scan:secrets`: **PASS** (`Zero secrets detected in tracked git repository files`)
- `npm run build`: **PASS** (59/59 static pages + dynamic API routes compiled cleanly)

## 3. Infrastructure & Browser Verification
- `docker compose -f compose.production.yaml config -q`: **PASS** (`exit code 0`)
- `docker compose -f compose.staging.yaml config -q`: **PASS** (`exit code 0`)
- **Playwright Mobile Fragment Verification (390x844 against built Next.js server):** **PASS** on all 13 `#fragment` links (`/about#heritage`, `/about#mission`, `/governance#leadership`, `/programmes#education`, `/programmes#women-empowerment`, `/programmes#water`, `/programmes#food-relief`, `/programmes#sports-extracurricular`, `/programmes#community-welfare`, `/campaigns#free-education-200`, `/csr-partnerships#inquiry`, `/impact#metrics`, `/contact#inquiry-form`).
