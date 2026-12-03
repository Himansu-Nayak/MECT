# Full Website Regression — Phase 9

**Baseline Production Release:** `07fc246101a558aca04367a6523b40e1b7caaffa` (`https://mect.org.in/`)  
**Remediated Local Build:** `.next/standalone/server.js` (`7c4225c` + `441c4f5`)

---

## 1. Regression Coverage

- **Live Baseline (Phase 8):** All `26/26` public routes, `4/4` legacy redirects, `/login`, `/register`, `/portal/*` auth redirects, `/admin/*` auth redirects, and `404` handling verified on `https://mect.org.in/`.
- **Post-Fix Verification (Phase 9 Local Standalone Build):**
  - `/terms`, `/privacy`, `/admin/login`: `HTTP 200`, `0` broken links, `0` `/terms-and-conditions` `404`s.
  - `/` across all 9 viewports (`1920×1080` to `360×800`): `0` horizontal overflow, `0` broken images, `0` duplicate DOM IDs, `0` page errors.
  - `@axe-core/playwright` on `/`: `0` violations (`violationsCount: 0`).
  - *(Note: On the local `npm run build` standalone server without `ENABLE_DONOR_PORTAL=true` in `.env.local`, `/login` and `/register` returned `404` as designed by `src/config/portal.ts`. In production Docker builds, `Dockerfile` sets `ENABLE_DONOR_PORTAL=true` and `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true`.)*
