# PAYMENT & DONATION ECOSYSTEM AUDIT (PHASE 6)

- **Implemented Channels:** Cashfree PG (`CashfreePaymentController`, `/payments/cashfree/create-order`, `/status/{orderId}`, `/webhooks/payments/cashfree`) + Manual SBI Bank Transfer / UTR claim submission (`DonationController`, `/api/donations/claim`).
- **Integrity & Concurrency Controls Observed:**
  - `CashfreePaymentController.getOrderStatus` catches `ObjectOptimisticLockingFailureException | DataIntegrityViolationException` when concurrent webhook settlement occurs and performs an authoritative persisted read (`STATUS_API_RACE_READ`).
  - `WebhookController.cashfreeWebhook` verifies `x-webhook-signature` and `x-webhook-timestamp` via `DonationLifecycleService.processCashfreeWebhook` and returns `401 Unauthorized` on `BadCredentialsException`.
  - Programme segregation (`HANUMAN_MURTI` vs general educational funds) preserved in `DonationJourney.tsx` and backend ledgers.
- **Test Verification:** Covered in the `172/172` passing Maven test suite (`MANUAL_SBI_UTR_SUBMITTED`, `MANUAL_SBI_CLAIM_VERIFIED`, `MANUAL_SBI_CLAIM_REJECTED`, Cashfree/webhook security tests). Live transactions were intentionally not executed.
