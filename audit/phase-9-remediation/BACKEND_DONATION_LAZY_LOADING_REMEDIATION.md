# Backend Donation Lazy-Loading Remediation — Phase 9

**Severity:** P2  
**Status:** **FIXED & RE-TESTED LOCALLY** (Requires future backend deployment to take effect in production)

---

## 1. Root Cause Analysis

- **Observed Production Error (`mect-backend` logs):**
  `2026-12-02T07:57:04.402Z ERROR ... GlobalExceptionHandler : Unhandled exception processing request to /api/v1/admin/whatsapp/logs: Could not write JSON: Could not initialize proxy [org.mahavirtrust.backend.entity.Donation#39] - no session`
- **Execution Path:**
  `AdminWhatsAppController.getLogs()` (`GET /api/v1/admin/whatsapp/logs`) returned `List<WhatsAppMessageLog>` directly from `WhatsAppMessageLogService.getRecentLogs()` without a DTO boundary or active `@Transactional(readOnly = true)` session.
  `WhatsAppMessageLog` holds `@ManyToOne(fetch = FetchType.LAZY) private Donation donation;` and `@ManyToOne(fetch = FetchType.LAZY) private NotificationOutbox outbox;`. When Jackson serialized the entities outside the Hibernate session, accessing `Donation#39` threw `LazyInitializationException`.

---

## 2. Implemented Solution

1. Created [WhatsAppMessageLogResponse.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/dto/WhatsAppMessageLogResponse.java) (`record` containing `id`, `outboxId`, `donationId`, `wamid`, `recipientPhone`, `recipientType`, `templateName`, `eventType`, `status`, `errorCode`, `errorMessage`, `sentAt`, `deliveredAt`, `readAt`, `rawPayload`, `createdAt`, `updatedAt`).
2. Added `@JsonIgnore` on `outbox` and `donation` in `WhatsAppMessageLog.java` so raw entity serialization can never trigger lazy proxy initialization or leak donor/donation PII.
3. Added `@Transactional(readOnly = true) getRecentLogResponses()` in `WhatsAppMessageLogService.java` (and `@Transactional(readOnly = true)` on `getRecentLogs()`).
4. Updated `AdminWhatsAppController.getLogs()` to return `ResponseEntity<List<WhatsAppMessageLogResponse>>`.

---

## 3. Regression Verification

- Added [AdminWhatsAppLogsSerializationTests.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/test/java/org/mahavirtrust/backend/AdminWhatsAppLogsSerializationTests.java) (`@WithMockUser(roles = "ADMIN")`, non-transactional test calling `adminWhatsAppController.getLogs()` and serializing via Jackson `ObjectMapper`).
- Full Maven suite result: **`Tests run: 173, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`**.
