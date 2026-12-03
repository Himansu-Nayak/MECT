# ALL ROUTES AUDIT (PHASE 6)

Discovered `49` `page.tsx` routes and `4` Next.js API routes. Tested `29` representative routes against `.next/standalone/server.js` (`phase6_routes_and_vp.json`):

- **23 Public Routes (HTTP 200, `0px` overflow, `0` console errors):**
  `/`, `/about`, `/programmes`, `/campaigns`, `/campaigns/hanuman-murti`, `/donate`, `/governance`, `/governance-transparency`, `/statutory-disclosures`, `/impact`, `/memories-gallery`, `/reports`, `/stories`, `/faq`, `/contact`, `/volunteer`, `/csr-partnerships`, `/scholarships`, `/scholarships/apply`, `/scholarships/track`, `/privacy`, `/terms`, `/accessibility`.
- **Admin Routes Tested (HTTP 200, `0px` overflow, `0` console errors):** `/admin/login`, `/admin`.
- **Donor Portal Routes (`/login`, `/register`, `/portal/login`, `/portal/dashboard`):** Returned **HTTP 404** in the default standalone build because `NEXT_PUBLIC_ENABLE_DONOR_PORTAL` defaults to `"false"` in `next.config.ts` unless `ENABLE_DONOR_PORTAL=true` is set in the runtime environment. Documented as intentional feature-flag gating.
