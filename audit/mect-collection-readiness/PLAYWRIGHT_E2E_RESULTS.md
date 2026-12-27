# MECT Collection System — Authenticated Playwright E2E Results

**Stack Under Test:**
- Frontend: Next.js 16.4.6 production build (`next start` on `http://localhost:3000`, `NEXT_PUBLIC_ENABLE_DONOR_PORTAL=true`, `NEXT_PUBLIC_API_BASE_URL=/api/v1`)
- Backend: Spring Boot on `http://localhost:8080/api/v1` (`PAYMENT_SANDBOX_MODE=true`, `PAYMENT_PROVIDER=CASHFREE`)
- Database: Isolated PostgreSQL 18.2 (`localhost:55432/mect_e2e`) with synthetic disposable test users (`e2e_admin`, `e2e_finance`, `e2e_content`)
- Browser: Chromium (`channel: 'chrome'` / `'msedge'`) via Playwright

---

## 1. Classification Summary

- **Passed:** `15` checks (Admin, Staff, Finance, Public QR attribution & active project selection, Security RBAC/QR rejection, Mobile `390x844` overflow checks)
- **Failed:** `0`
- **Blocked:** `1` (`C2`: Live Cashfree sandbox checkout from `/donate` UI — no live Cashfree sandbox credentials configured in isolated test env)
- **Not Tested in Browser:** Receipt PDF rendering after live sandbox payment (covered in backend `DonationPaymentReceiptWorkflowTests` / `CashfreePaymentGatewayIntegrationTests`).

| Journey | Check | Viewport | Status |
|---|---|---|---|
| **B1 (Admin)** | Login via `/admin/login` & open `/admin/collection` | 1440×900 | **PASS** |
| **B2 (Admin)** | Register staff via `/admin/collection` UI | 1440×900 | **PASS** |
| **B3 (Admin)** | Create & activate project via UI | 1440×900 | **PASS** |
| **B4 (Admin)** | Assign staff to project | 1440×900 | **PASS** |
| **A1 (Staff)** | Login via `/staff/login` & view personal dashboard | 1440×900 | **PASS** |
| **A2 (Staff)** | Download staff QR PNG (`/staff/qr/image`) | 1440×900 | **PASS** |
| **A3 (Staff)** | Record cash donation via UI & view history | 1440×900 | **PASS** |
| **A4 (Staff)** | Submit cash handover via UI | 1440×900 | **PASS** |
| **B5 (Finance)** | Receive handover & export ledger CSV | 1440×900 | **PASS** |
| **C1 (Public)** | Open `/donate?staff_qr=<token>` (attribution + active project) | 1440×900 | **PASS** |
| **C2 (Public)** | Live Cashfree sandbox checkout from `/donate` UI | 1440×900 | **BLOCKED** |
| **D1 (Security)** | Staff token calling `/admin/collection/staff` (`HTTP 403`) | API | **PASS** |
| **D2 (Security)** | Non-finance admin calling `/reports/ledger.csv` (`HTTP 403`) | API | **PASS** |
| **D3 (Security)** | Invalid QR token `/public/collection/qr/INVALID_TOKEN_XYZ` (`HTTP 404`) | API | **PASS** |
| **Mobile** | `/staff/login` layout & overflow check | 390×844 | **PASS** |
| **Mobile** | `/donate?staff_qr=<token>` layout & overflow check | 390×844 | **PASS** |
