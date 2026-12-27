# MECT Collection System — Git Integrity Report (Task 7)

**Current Branch:** `feat/mect-staff-collection-system`  
**Stage / Commit / Push / Merge Status:** None performed (local working tree preserved untouched per instructions).

---

## 1. Pre-Existing Unrelated Modifications Preserved

1. `backend/src/main/java/org/mahavirtrust/backend/service/notification/whatsapp/WhatsAppWebhookService.java` (24-line formatting/whitespace diff — untouched, must be excluded from collection commit).
2. `audit/secret_scan_report.json` (regenerated locally by `npm run scan:secrets` — exclude from feature commit).
3. Pre-existing untracked audit directories and helper scripts under `audit/` and `scripts/` (preserved).

---

## 2. Modified Tracked Files Belonging to This Feature

- `backend/src/main/java/org/mahavirtrust/backend/config/SecurityConfig.java`
- `backend/src/main/java/org/mahavirtrust/backend/dto/donation/InitiateDonationRequest.java`
- `backend/src/main/java/org/mahavirtrust/backend/entity/Donation.java`
- `backend/src/main/java/org/mahavirtrust/backend/entity/Role.java`
- `backend/src/main/java/org/mahavirtrust/backend/repository/DonationRepository.java`
- `backend/src/main/java/org/mahavirtrust/backend/service/donation/DonationLifecycleService.java`
- `src/app/admin/page.tsx`
- `src/components/donation/DonationJourney.tsx`
- `src/lib/portal-api.ts`

---

## 3. New Untracked Files Belonging to This Feature

- **Database Migrations:**
  - `backend/src/main/resources/db/migration/V23__staff_collection_and_accountability_schema.sql`
  - `backend/src/main/java/db/migration/V24__CollectionHardeningAndImmutability.java`
- **Backend Entities (10):** `BankDeposit`, `CashCollection`, `CashHandover`, `CashHandoverItem`, `CollectionProject`, `FinancialLedgerEntry`, `ProjectAssignment`, `ProjectExpense`, `StaffProfile`, `StaffQrIdentity`
- **Backend Repositories (10):** Corresponding `*Repository.java` interfaces
- **Backend Services (2):** `StaffAndProjectService.java`, `CollectionFinancialService.java`
- **Backend Controllers (3):** `PublicCollectionController.java`, `StaffCollectionController.java`, `AdminCollectionController.java`
- **Backend Tests:** `backend/src/test/java/org/mahavirtrust/backend/StaffCollectionAccountabilityTests.java`
- **Frontend:** `src/lib/collection-api.ts`, `src/app/staff/login/page.tsx`, `src/app/staff/dashboard/page.tsx`, `src/app/admin/collection/page.tsx`
- **Documentation & Audit Reports:** `docs/mect-collection/*`, `audit/mect-collection-readiness/*`

---

## 4. `git diff --check`

- **Result:** Exit code `0` (no whitespace/conflict-marker errors).
