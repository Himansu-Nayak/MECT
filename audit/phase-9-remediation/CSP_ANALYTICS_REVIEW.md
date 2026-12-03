# CSP & Cloudflare Analytics Review — Phase 9

**Severity:** P3  
**Status:** **ACCEPTED AS AN INTENTIONAL LIMITATION (STRICT CSP PRESERVED)**

---

## 1. Investigation Summary

- **Blocked Script:** `https://static.cloudflareinsights.com/beacon.min.js`
- **Active CSP (`next.config.ts` & `/etc/nginx/sites-enabled/mect.org.in`):**
  `script-src 'self' 'unsafe-inline' https://sdk.cashfree.com https://accounts.google.com`
- **Origin:** Injected automatically by Cloudflare's proxy (optional Cloudflare Web Analytics), not by MECT application code.
- **Functional Impact:** **None.** Blocking `beacon.min.js` has zero impact on Next.js hydration, Educational Institutions, Donor Portal, Cashfree payments, or AI assistant.

---

## 2. Decision

- Preserved the restrictive CSP without adding wildcards (`*`) or `unsafe-eval`.
- Documented as an accepted optional analytics limitation. If desired, the owner may disable Cloudflare Web Analytics auto-injection in the Cloudflare Dashboard for `mect.org.in`.
