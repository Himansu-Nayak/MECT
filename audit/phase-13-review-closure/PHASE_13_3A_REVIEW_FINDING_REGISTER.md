# PHASE 13.3A — PR #4 REVIEW FINDING REGISTER

- **Repository:** `Himansu-Nayak/MECT`
- **Pull Request:** `#4` (`feat/complete-website-redefinition-and-deduplication` → `main`)
- **Baseline Reviewed HEAD:** `035efa32519935b1d1fcf41384623072257f8484`
- **Remediation Commits:** `8a59142`, `b5d9688`, `2780be5`
- **Total Threads Reconciled:** `21 / 21` (100% resolved)

| # | GraphQL Thread ID | File & Line | Reviewer | Severity | Summary | Commit | Status |
|---|---|---|---|---|---|---|---|
| 1 | `PRRT_kwDOVDdmt86_Bvcu` | `compose.staging.yaml:61` | `qodo-code-review` | High (Security) | Staging deterministic OTP enabled with public `123456` fallback | `8a59142` | Resolved |
| 2 | `PRRT_kwDOVDdmt86_Bvcx` | `WhatsAppWebhookService.java:172` | `qodo-code-review` | Critical (Security) | WhatsApp inbound `START` also granted SMS consent | `8a59142` | Resolved |
| 3 | `PRRT_kwDOVDdmt86_Bvc3` | `ProgressiveDonorAuth.tsx:737` | `qodo-code-review` | Medium (Correctness) | Auth form discarded `whatsappConsent` checkbox on OTP verify | `8a59142`, `b5d9688` | Resolved |
| 4 | `PRRT_kwDOVDdmt86_Bvc5` | `Header.tsx:95` | `qodo-code-review` | Medium (Correctness) | Mobile section `#fragment` links did not match target DOM IDs | `b5d9688` | Resolved |
| 5 | `PRRT_kwDOVDdmt86_Bvc8` | `src/app/login/page.tsx:22` | `qodo-code-review` | Medium (Correctness) | `?email=...` login links opened the phone OTP form | `b5d9688` | Resolved |
| 6 | `PRRT_kwDOVDdmt86_BvdE` | `scripts/deploy_staging.py:8` | `qodo-code-review` | High (Security) | Paramiko `AutoAddPolicy()` accepted unverified SSH host keys | `2780be5` | Resolved |
| 7 | `PRRT_kwDOVDdmt86_BvdI` | `scripts/check_payment_config.py:11` | `qodo-code-review` | High (Security) | `SELECT * FROM payment_configurations` printed secret keys | `2780be5` | Resolved |
| 8 | `PRRT_kwDOVDdmt86_BvdO` | `DonationController.java:109` | `qodo-code-review` | Critical (Security) | Unauthenticated/unauthorized callers could attach UTR claims to others' donations | `8a59142` | Resolved |
| 9 | `PRRT_kwDOVDdmt86_BvdS` | `DonationLifecycleService.java:216` | `qodo-code-review` | Critical (Security) | Guest donations auto-linked to strangers' `PortalUser` by phone/email | `8a59142` | Resolved |
| 10 | `PRRT_kwDOVDdmt86_BvdV` | `scripts/e2e_synthetic_verification.py:87` | `qodo-code-review` | Critical (Security) | Hardcoded staging super-admin password committed in repo | `2780be5` | Resolved |
| 11 | `PRRT_kwDOVDdmt86_Bvdd` | `V21__seed_staging_admin_and_payment_unification.sql:7` | `qodo-code-review` | Critical (Security) | Fixed super-admin login seeded across all environments | `8a59142` | Resolved |
| 12 | `PRRT_kwDOVDdmt86_Bvdm` | `docker/nginx/mect.org.in.conf:63` | `qodo-code-review` | Critical (Correctness) | Production Nginx CSP blocked Cashfree SDK, API, and checkout frames | `b5d9688` | Resolved |
| 13 | `PRRT_kwDOVDdmt86_Bvdt` | `DefaultGoogleTokenVerifier.java:136` | `qodo-code-review` | Critical (Security) | Audience validation skipped when `GOOGLE_CLIENT_ID` was blank | `8a59142` | Resolved |
| 14 | `PRRT_kwDOVDdmt86_Bvd1` | `ProgressiveDonorAuth.tsx:166` | `qodo-code-review` | Medium (Correctness) | Google Sign-In used `window.prompt()` and dummy token fallback | `b5d9688` | Resolved |
| 15 | `PRRT_kwDOVDdmt86_Bvd5` | `ProgressiveDonorAuth.tsx:141` | `qodo-code-review` | High (Security) | `next` parameter vulnerable to `//` and `/\` open redirects | `b5d9688` | Resolved |
| 16 | `PRRT_kwDOVDdmt86_Bvd_` | `src/app/api/donations/claim/route.ts:182` | `qodo-code-review` | High (Reliability) | `ALLOW_DEV_FALLBACK=true` could mint fake `MECT-SBI-*` references in production | `b5d9688` | Resolved |
| 17 | `PRRT_kwDOVDdmt86_BveH` | `scripts/deploy_production.py:73` | `qodo-code-review` | High (Reliability) | Failed production builds/backups continued to `docker compose up` | `2780be5` | Resolved |
| 18 | `PRRT_kwDOVDdmt86_BveM` | `GlobalExceptionHandler.java:200` | `qodo-code-review` | Low (Security) | Malformed JSON handler exposed Jackson parser exception internals | `8a59142` | Resolved |
| 19 | `PRRT_kwDOVDdmt86_Bv55` | `V21__seed_staging_admin_and_payment_unification.sql:6` | `chatgpt-codex-connector` | P1 (Security) | V21 seeded fixed admin credentials on fresh/reset production DBs | `8a59142` | Resolved |
| 20 | `PRRT_kwDOVDdmt86_Bv5_` | `DonationController.java:90` | `chatgpt-codex-connector` | P2 (Security) | Manual UTR claim endpoint lacked ownership check on `existingDonationReference` | `8a59142` | Resolved |
| 21 | `PRRT_kwDOVDdmt86_Bv6F` | `ProgressiveDonorAuth.tsx:163` | `chatgpt-codex-connector` | P2 (Correctness) | Google Sign-In prompted for pasted tokens instead of Google Identity Services | `b5d9688` | Resolved |
