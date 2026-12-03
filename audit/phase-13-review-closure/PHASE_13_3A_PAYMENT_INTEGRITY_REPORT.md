# PHASE 13.3A — PAYMENT INTEGRITY REPORT

## 1. Donation Ownership & Anti-Hijacking Controls
- **Eliminated Unauthenticated Contact Auto-Linking (`DonationLifecycleService.java`)**: Removed the unauthenticated `donorPhone` and `donorEmail` → `PortalUser` lookup in both `initiateWithGateway(...)` and `submitManualSbiUtrClaim(...)`. Guest donations now remain unlinked (`portalUser = null`) instead of attaching to a stranger's donor portal account.
- **Enforced Claim Ownership on `existingDonationReference` (`DonationLifecycleService.verifyClaimOwnership`)**:
  - For portal-owned donations (`donation.getPortalUser() != null`): requires `optionalPortalUserId != null && donation.getPortalUser().getId().equals(optionalPortalUserId)`, otherwise throws `AccessDeniedException` (HTTP 403).
  - For guest donations (`donation.getPortalUser() == null`): requires verified donor contact match (`donorEmail` or normalized `donorPhone` matching the stored donation record), otherwise throws `AccessDeniedException`.

## 2. Production Fail-Closed Manual Claim Route
- **Disabled Fallback Reference Generation in Production (`src/app/api/donations/claim/route.ts`)**: `ALLOW_DEV_FALLBACK === "true"` is now honoured strictly when `process.env.NODE_ENV !== "production"`. In production, backend unavailability always fails closed with HTTP `503`.

## 3. Cashfree Checkout & Google Sign-In CSP Alignment
- **Nginx CSP Updated (`docker/nginx/mect.org.in.conf`, `docker/nginx/staging.mect.org.in.conf`)**: Updated `script-src`, `img-src`, `connect-src`, `frame-src`, and `form-action` to allow Cashfree SDK (`https://sdk.cashfree.com`), Cashfree API/checkout (`https://api.cashfree.com`, `https://payments.cashfree.com`, `https://sandbox.cashfree.com`), and Google Identity Services (`https://accounts.google.com`).

## 4. Deployment Gate Integrity
- **Strict Exit-Code Halting (`scripts/deploy_production.py`, `scripts/deploy_staging.py`, `scripts/update_backend_production.py`)**: Any non-zero exit code during backup, Maven build, Docker build, or Nginx validation now halts deployment immediately before container recreation.
