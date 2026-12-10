# MECT — Full Project Audit Report

**Date:** 2026-12-01
**Scope:** Entire repository at `HEAD` (branch `claude/priceless-liskov-5b5ba6`, in sync with `main`)
**Method:** Parallel read-only audits across four areas — Next.js frontend, Spring Boot backend, Python AI engine + deployment infra, and root-level hygiene (git, secrets, build config) — with independent cross-verification of high-severity findings.
**Live reference:** https://mect.org.in · VPS `200.97.161.128` (Hostinger, Docker Compose + Nginx + Cloudflare Origin certs)

---

## 1. Architecture Summary

| Layer | Tech | Location |
|---|---|---|
| Public website + portal | Next.js 16.4.6, React 19, Tailwind 4, TypeScript (strict) | `src/` (238 TS/TSX files, ~10 public routes + admin + portal) |
| REST API, auth, payments, admin | Java 21, Spring Boot 4.1.1, jjwt 0.12.6, PostgreSQL + Flyway | `backend/` (177 main files, 20 test classes) |
| RAG chat engine | FastAPI + llama-cpp + Qdrant, systemd on VPS | `mect-ai-engine/` |
| Container orchestration | Docker Compose (postgres:18-alpine, backend, frontend), Nginx, Cloudflare TLS | `compose.production.yaml`, `docker/`, root `Dockerfile` |
| 1-click deploy | `deploy_vps.ps1` / `deploy_vps.bat` (root SSH + pg_dump + compose up) | repo root |
| QA / evidence | ~180 `MECT_*.md` phase reports, Playwright/Lighthouse/axe suites, secret scanner | `reports/`, `audit/`, `scripts/` |

---

## 2. Findings (consolidated, cross-verified)

Severity scale: **Critical > High > Medium > Low > Info**

### 2.1 Backend (Spring Boot)

| Sev | Location | Issue | Fix |
|---|---|---|---|
| **Critical** | `backend/.../security/JwtTokenProvider.java:33`, `application.yml:54` | Hardcoded committed default HMAC JWT secret (`mahavir-trust-...2026`). Any deployment missing the `JWT_SECRET` env var allows forging **admin-role** and portal tokens (roles ride in the signed claims). | Remove the default; fail startup if `JWT_SECRET` absent; rotate + force re-login; consider key rotation / `jti`. |
| **High** | `backend/.../payment/CashfreePaymentGatewayService.java:343` | Webhook HMAC falls back to the **API secret key** when `CASHFREE_WEBHOOK_SECRET` is unset — credential leak ⇒ webhook forgery ⇒ fabricated `PAYMENT_SUCCESS`. | Require a dedicated webhook secret; reject otherwise (or verify via gateway server-side order lookup). |
| **High** | `CashfreePaymentController.java:38,61` + `SecurityConfig.java:81` | `/payments/cashfree/status/{orderId}` and `/verify` are **unauthenticated**: anyone can poll gateway status for any order, trigger server-side settlement, and read bank reference / receipt numbers. No ownership check on `orderId`. | Require portal auth + verify the order belongs to the caller; keep settlement internal. |
| **High** | `AdminDonorController.java:31` (class-level RBAC) | `AUDITOR`, `TRUSTEE`, `FINANCE_OFFICER` inherit read on `/admin/donors`, `/admin/donations`, `/admin/outbox` — full donor PII (email, phone, address, totals, bank refs) readable by low-privilege roles. | Move PII-heavy GETs behind `hasAnyRole('SUPER_ADMIN','FINANCE_OFFICER')` or mask fields per role. |
| **Medium** | All controllers' `getClientIp()` (e.g. `PortalAuthController.java:80`) | First `X-Forwarded-For` value trusted blindly → client-IP spoofing in audit logs, OTP rate limits, and the `RateLimitingFilter` key → trivial bypass of the 30 req/min limit. | `server.forward-headers-strategy=native` (or a fixed trusted-proxy list); stop parsing XFF manually. |
| **Medium** | `application.yml:61` + `OtpAuthService` | Committed default OTP pepper → DB leak enables offline cracking of 6-digit OTPs (bounded by 10-min expiry). | Require env-supplied pepper; fail startup on the default. |
| **Medium** | `security/RateLimitingFilter.java:25` | In-memory `ConcurrentHashMap` keyed by spoofable IP → unbounded growth (memory DoS); limit fragments across JVM replicas. | Trusted remote-addr keying; Redis (or documented per-instance semantics); eviction/size cap. |
| **Medium** | `AdminDocumentController.java:96`, `PublicCmsController.java:35` | `Content-Disposition` filename string-concatenated from stored `fileName` with `inline` → header/CRLF injection surface. | Use `ContentDisposition.attachment().filename(...).build()` (RFC 5987). |
| **Medium** | `CmsAndMediaService.java:22` | `image/svg+xml` accepted for public media and served `inline` → stored-XSS vector on the public site. | Drop SVG from allowed types or serve with `attachment` + neutral MIME. |
| **Medium** | `DonationLifecycleService.java:687,691` | Idempotency is check-then-insert (`existsByProviderEventId` → `save`); two truly concurrent first-arrivals can both pass the check. | Catch the `UNIQUE provider_event_id` duplicate-key as the already-processed path; add `SELECT … FOR UPDATE` on the payment row. |
| **Low** | `DonationLifecycleService.java:1382` (`getAdminDonationSummary`) and `:268` (export) | `donationRepository.findAll()` loads the whole ledger into memory; grows unboundedly. | Aggregate COUNT/SUM queries. |
| **Low** | `AuthService.java:47` | Per-username lockout after 5 wrong passwords + no per-IP throttle on `/auth/**` → targeted admin lockout (self-DoS). | Add per-IP throttle on login; alert on lockouts. |
| **Info** | `pom.xml` | Spring Boot 4.1.1 / Java 21 / jjwt 0.12.6 / openpdf / zxing — current. Surefire hardcodes a byte-buddy-agent path (breaks if the version is bumped). | Make the agent version property-driven. |
| **Info** | PAN / Aadhaar-last-4 capture (`InitiateDonationRequest`, `UpdatePortalProfileRequest`) | Format-validated, no admin exposure found in lists/audit logs. No retention policy defined (DPDP Act concern). | Document PAN/phone retention & deletion. |

### 2.2 Frontend (Next.js)

| Sev | Location | Issue | Fix |
|---|---|---|---|
| **High** | `src/context/AdminAuthContext.tsx`, `PortalAuthContext.tsx`, `SmartDonationCheckout.tsx:128,135` | 7-day refresh tokens stored in `localStorage` — stealable via any XSS; key shared between checkout flow and portal context. | `httpOnly` secure cookies, or at minimum `sessionStorage` + shorter rotating refresh tokens. |
| **High** | `SmartDonationCheckout.tsx:248` | `dangerouslySetInnerHTML={{ __html: initiatedPayment.qrSvg }}` renders backend-provided SVG as raw HTML → XSS amplifier when combined with #1. | Render via `<img src={qrImageUrl}>` (data URI) or DOMPurify with an SVG policy. |
| **Medium** | `src/app/api/contact/route.ts:24`, `donations/claim/route.ts:34` | Rate-limit key = first entry of client-supplied `X-Forwarded-For`/`X-Real-IP`, unvalidated → header rotation bypasses the 5/min limit; in-memory state resets on deploy and multiplies across workers. | Key by socket address unless the request provably comes from a trusted proxy CIDR; move limits to a shared store (Redis). |
| **Medium** | `contact/route.ts:206-207`, `donations/claim/route.ts:179-180` | 500 handler echoes raw `error.message` to the client (leaks backend URLs/hostnames); contrasts with `ai/chat`'s generic 503. | Generic message + correlationId to client; log details server-side only. |
| **Medium** | `ai/chat/route.ts:111` | `INTERNAL_AI_SECRET` defaults to `""` → local engine probe sent unauthenticated if the env var is missing (Python side is fail-closed, so this silently degrades to Groq instead of erroring). | Fail-closed: 503 the local attempt when the secret is empty. |
| **Medium** | `next.config.ts` headers | No `Content-Security-Policy` — no mitigation layer for the two XSS-relevant findings above. | Add a strict `default-src 'self'` CSP (report-only first). |
| **Medium** | `src/lib/api.ts:3` | Client `API_BASE_URL` falls back to `http://localhost:8080/api/v1` — a missing `NEXT_PUBLIC_API_BASE_URL` in prod silently retargets PII forms to localhost (plaintext, mixed-content trap). | Remove the hardcoded fallback; assert the env var at build time. |
| **Low** | `src/lib/ai/circuit-breaker.ts` + `ai/chat/route.ts:273-293` | Breaker trips on any non-OK local response (incl. 401 after a secret rotation), not just 5xx; per-state trip semantics are mixed and untested. | Make trip conditions explicit per state; add tests. |
| **Low** | `src/app/admin/demo/page.tsx` | `/admin/demo` ships realistic mock data (names, UTR `SBIN520261117009`) behind client-side auth only. | Feature-flag or server-gate; noindex. |
| **Low** | `src/components/ai/HImChatbot.tsx:91,124` | Full chat history persisted to `sessionStorage` — user-typed PII lands in client storage. | Cap to last N messages, redact, or drop persistence. |
| **Info** | `src/config/org.ts:132,155,159` | SBI account, UPI, PAN hardcoded in the client bundle **and** duplicated in `ai/chat` canned answers (3 copies can drift). Intentionally public, but single-source it. | Pull canned answers from `org.ts`. |
| **Info** | `.env.production.example:42` | `GROQ_API_KEY=` holds a redacted placeholder value — replace with an empty `=`. | Minor hygiene. |
| **Info** | `eslint.config.mjs` | Next vitals only; no type-aware TS rules, so `any` in `src/lib/api.ts` passes lint. | Add ts-eslint `no-explicit-any` (warn). |

### 2.3 AI Engine (Python) + Deployment Infra

| Sev | Location | Issue | Fix |
|---|---|---|---|
| **High** | `compose.production.yaml` | No resource limits on any of the three containers — a Java heap leak or runaway frontend can OOM the VPS and take down the co-hosted site. | Add `mem_limit`/`cpus` per service; explicit backend `-Xmx` (a ~1–1.5 G container cap is safe). |
| **High** | `deploy_vps.ps1` / `deploy_vps.bat` | Pre-deploy `pg_dump … \|\| true` **silently swallows backup failure** and proceeds to redeploy production; no rollback/verification step; deploys unreviewed `main` as `root`. | Make the backup a hard gate; deploy pinned commits/tags; add smoke tests + `pg_restore` rollback; use a restricted non-root deploy user. |
| **Medium** | `deploy_vps.ps1`, `deploy_vps.bat` | Production VPS public IP `200.97.161.128` committed in plaintext + interactive **root password** prompt. | Move the IP to env/out-of-git; restricted deploy user with narrow sudo. |
| **Medium** | `docker/nginx/mect.org.in.conf` | TLS relies on manually-provisioned Cloudflare Origin CA certs; no renewal automation — an expired cert silently breaks the site **and** payment webhooks. | Automate renewal + expiry alerting + public TLS monitoring. |
| **Medium** | `mect-ai-engine/ingest_qdrant.py` + Qdrant config | Qdrant has no authentication (loopback-only binding is the mitigation) and the ingest script **silently falls back to a local-disk Qdrant** if the daemon is unreachable. | Loud-fail the fallback; enable Qdrant auth if ever exposed. |
| **Low** | `mect-ai-engine/app/main.py` | Unauthenticated `/v1/health` discloses RAM/load/auth state — acceptable because the engine binds 127.0.0.1:8082 and Nginx never proxies to it. | Keep loopback-only + firewalled. |
| **Low** | `mect-ai-engine/requirements.txt` | Loose ranges, no lockfile (`llama-cpp-python` old-generation, unpinned) → non-reproducible VPS deploys. | Pin a lockfile. |

### 2.4 Root-level verification (done directly, not by agents)

| Check | Result |
|---|---|
| `.env` / `.env.local` / `.env.production` tracked in git | **None** — only `.example` templates; real env files absent from the worktree. ✅ |
| `.pem` / credentials / key files tracked | **None.** ✅ |
| `deploy_vps.*` secret content | Public ed25519 key only (verified against commit 99c8b1c); passwords prompted interactively, never stored. ✅ |
| `scripts/scan_secrets.mjs` last run (`audit/secret_scan_report.json`) | 0 commit findings, 0 tracked-file findings; 2 advisory hits in git-ignored local `.env.local` (a Groq `gsk_` key — expected for local dev). ✅ |
| `next.config.ts` security headers | HSTS (preload), X-Frame-Options DENY, nosniff, Referrer-Policy, Permissions-Policy present; **no CSP** (see 2.2). ⚠️ |
| Frontend unit tests | **Zero** test files in `src/` (QA is Playwright render-verification + axe/Lighthouse in `audit/`). ⚠️ |
| Backend tests | 20 test classes (auth/OTP, webhook security, donation financial integrity, backup-restore rehearsal, WhatsApp) — meaningful coverage of the money paths. ✅ |
| Open remediation work | `AUDIT_TASKS.md`: **46 of 65 items open** (A3–A8: programmes/impact rebuild, contact/FAQ/volunteer/scholarships, forms & DPDP hardening, donate page, reports/documents). `content/todo-confirm.md` holds 10 open trustee/CA confirmation questions. ⚠️ |
| Git state | Worktree clean; `main` and `HEAD` in sync; 30+ feature/backup branches, many phase-report merge commits — history is noisy but no divergence. |

---

## 3. Top 10 Risks (ranked across the whole project)

1. **Committed default JWT secret** (backend) — full admin impersonation if `JWT_SECRET` is unset in any environment.
2. **Unauthenticated Cashfree status/verify endpoints** — anyone can probe order IDs, settle payments server-side, and read bank reference data.
3. **Cashfree webhook HMAC fallback to the API key** — credential leak ⇒ fabricated payment success events.
4. **Silent `pg_dump || true` in the 1-click deploy** — a production redeploy can proceed with **no valid backup** and no rollback gate.
5. **localStorage 7-day refresh tokens + raw-SVG injection point** (frontend) — a plausible XSS → session-takeover chain for donors/admins; no CSP layer behind it.
6. **Unbounded Docker containers on a shared VPS** — one leak OOMs the co-hosted site.
7. **Admin RBAC over-permission on donor PII** — low-privilege roles can read emails, phones, bank references.
8. **Blind X-Forwarded-For trust (both tiers)** — audit-IP forgery and rate-limit bypass on the backend filter and the two PII-intake routes.
9. **Root-password SSH deploys targeting a committed public IP**, with manually managed TLS (no renewal/alerting).
10. **No CSP + missing frontend unit tests + 46 open audit-remediation items** — quality/verification gap layered on top of the above.

## 4. Strengths (do not regress)

- **Fail-closed payment pipeline**: SHA-256 payload check, amount/currency match, non-downgrade status invariant, reconciliation log on every transition, unique `provider_event_id` (the one race is 2.1 Medium).
- **Solid token hygiene on the backend**: refresh tokens stored hashed (SHA-256) and rotated on use; BCrypt(12); OTPs HMAC+peppered, one-time, per-target attempt caps + resend cooldowns.
- **AI engine is genuinely protected**: constant-time internal-token auth that fails closed below 16 chars, CORS locked to internal origins, engine bound to loopback, well-capped systemd unit (MemoryMax 3.8 G, CPUQuota, NoNewPrivileges).
- **Clean secret hygiene**: two-phase scanner (history + worktree), `.gitignore` covering env/pem/credential-CSV patterns, and a verified public-key-only deploy commit.
- **Strong evidence culture**: 20 backend test classes including backup-restore rehearsal and financial-integrity regression; rendered Playwright/axe/Lighthouse suites with multi-run medians (perf 92–100, axe serious+ = 0, 0 broken links/anchors).
- **Frontend input hygiene on `/api/ai/chat`**: role allowlist, message caps, client-abort propagation, canned statutorily-safe answers; contact/claim routes fail closed (never mint a reference when the backend is down).

## 5. Suggested remediation order

**Week 1 (money & access):** JWT default-secret removal + rotation (1), authenticate & ownership-check Cashfree endpoints (2), webhook-secret requirement (3), hard-gate the deploy backup + add rollback (4).
**Week 2 (session & abuse surface):** httpOnly-cookie or sessionStorage refresh tokens + SVG-safe rendering + CSP report-only (5), Docker resource limits (6), admin PII role split (7), `forward-headers-strategy=native` + shared rate-limit store (8).
**Week 3 (ops):** restricted non-root deploy user, TLS automation + expiry alerts (9), Qdrant loud-fail, Python lockfile.
**Continuous:** close the 46 open `AUDIT_TASKS.md` items (content/compliance track) and the 10 `content/todo-confirm.md` trustee/CA questions; add frontend unit tests for the API routes; adopt ts-eslint type-aware rules.

---

*Report compiled from four parallel read-only audits (frontend, Spring Boot backend, AI engine + infra, root hygiene) plus direct verification of secret/git state, deploy scripts, compose file, and test coverage. No files were modified during the audit.*
