# MECT Payer UPI Identification Report

**Date:** 2026-12-28
**Branch:** `fix/mect-staff-qr-donation-attribution` (commit `95859e5`)

## 1. Root Cause
`CashfreePaymentGatewayService.fetchAndNormalizeOrderStatus` and `DonationLifecycleService.processCashfreeWebhook` previously persisted `cf_order_id`, `payment_group`, and `bank_reference`, but did not extract or store `payment_method.upi.upi_id`, `payment_method.upi.channel`, payment method type, or `payment_time`.

## 2. Database & Backend Implementation
- **Migration (`V27__PayerUpiIdentityAndPaymentIntelligence.java`):**
  - Added nullable columns to `payments`: `payer_upi_id VARCHAR(120)`, `payment_method_type VARCHAR(60)`, `upi_channel VARCHAR(40)`, `gateway_payment_time TIMESTAMP WITH TIME ZONE`.
  - Added index `idx_payments_payer_upi_id`.
- **Entity (`Payment.java`):** Mapped `payerUpiId`, `paymentMethodType`, `upiChannel`, `gatewayPaymentTime`.
- **Extraction (`CashfreePaymentGatewayService.extractPaymentMethodDetails`):**
  - Reads `payment_method.upi.upi_id` (falling back to `payment_method.upi.payer_upi_id` only if non-blank and containing `@`), `payment_method.upi.channel`, payment method type (`UPI`, `CARD`, `NETBANKING`, `WALLET_APP`, or `payment_group`), and `payment_time`.
  - Never derives or guesses UPI IDs from donor phone numbers; never substitutes merchant/beneficiary VPA.
- **Lifecycle Persistence (`DonationLifecycleService.java`):**
  - Persists extracted details in both `verifyCashfreeOrderStatus` and `processCashfreeWebhook` (after HMAC signature verification and amount/currency checks).

## 3. Historical Data Integrity
- Read-only production inspection of `payments` showed `33` `EXPIRED` Cashfree rows, `11` `SUCCESSFUL` Cashfree rows (all with `bank_reference` and `payment_group`), and `8` `PENDING_VERIFICATION` SBI direct rows.
- No historical `payer_upi_id` values were fabricated or inferred (`0` historical mutations performed).

## 4. Verification Status
| Requirement | Status | Evidence |
|---|---|---|
| Cashfree `payment_method.upi.upi_id` & channel extraction | **PASS** | `CashfreePaymentGatewayService.extractPaymentMethodDetails` + `StaffCollectionAccountabilityTests.payerUpiCaptureAndAdminPaymentIntelligenceRbac` |
| Missing / non-UPI payment compatibility | **PASS** | Card payment test passes with `payerUpiId = null` |
| Webhook signature verification & ledger idempotency | **PASS** | Verified in `StaffCollectionAccountabilityTests` (`189/189` Maven tests pass) |
| Live Cashfree real-money UPI transaction | **BLOCKED** | Not executed as unattended real-money payment |
