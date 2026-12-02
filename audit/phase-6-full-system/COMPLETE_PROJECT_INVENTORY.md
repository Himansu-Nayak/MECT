# COMPLETE PROJECT INVENTORY (PHASE 6)

**Repository:** `https://github.com/Himansu-Nayak/MECT.git`  
**Branch:** `feat/complete-website-redefinition-and-deduplication`  

## 1. Frontend Architecture
- **Framework:** Next.js `16.4.6` (App Router, `output: "standalone"`), React `19.3.0`, TypeScript `5.7.0`, Tailwind CSS `4.0.0`, Motion `12.4.7`, Lucide icons `1.16.0`, `@axe-core/playwright` `4.14.0`, `playwright` `1.65.0`.
- **Routes:** `49` `page.tsx` routes + `4` Next.js API routes (`/api/ai/chat`, `/api/ai/health`, `/api/contact`, `/api/donations/claim`).
- **Key Homepage Sections (`src/app/page.tsx`):** `CinematicHero`, `InstitutionalStorySection`, `EducationalInstitutionsSection`, `InterconnectedSafetyNetSection`, `AuditedImpactTelemetrySection`, `DocumentaryFieldExhibitionSection`, `DifferentiatedCampaignsSection`, `TailoredParticipationPathwaysSection`, `ClosingTrustPledgeSection`.

## 2. Backend Architecture (`backend/`)
- **Framework:** Spring Boot `4.1.1`, Java `21.0.11`, Maven (`backend/pom.xml`).
- **Controllers (`16`):** `AdminController`, `AdminDocumentController`, `AdminDonorController`, `AdminWhatsAppController`, `AuthController`, `CashfreePaymentController`, `CmsAdminController`, `DonationController`, `HealthController`, `PortalAccountController`, `PortalAuthController`, `PublicCmsController`, `PublicDocumentController`, `PublicSubmissionController`, `ScholarshipPublicController`, `WebhookController`.
- **Repositories:** `36` Spring Data JPA repositories.

## 3. Database & Migrations (`backend/src/main/resources/db/migration/`)
- **Engine:** PostgreSQL `18-alpine` (production), H2 `2.4` in-memory (Maven `test` profile).
- **Migrations:** `21` Flyway scripts (`V1__initial_schema.sql` through `V21__seed_staging_admin_and_payment_unification.sql`).

## 4. Infrastructure & AI Sidecar
- **Docker:** `compose.production.yaml`, `compose.staging.yaml`, `Dockerfile`, `backend/Dockerfile`, `docker/`.
- **AI Engine:** `mect-ai-engine/` (Python/FastAPI sidecar proxied via `/api/ai/*`).
