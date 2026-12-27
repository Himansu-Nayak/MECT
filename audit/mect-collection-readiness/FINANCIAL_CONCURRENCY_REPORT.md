# MECT Collection System — Financial Concurrency Report (Task 3)

**Branch:** `feat/mect-staff-collection-system`

---

## 1. Concurrency & Duplicate-Protection Matrix

| # | Scenario | Mechanism / Guard | Observed Test Evidence | Status |
|---|---|---|---|---|
| 1 | **Concurrent expense approvals against same project balance** | `CollectionProjectRepository.findByIdForUpdate` (`SELECT * FROM collection_projects WHERE id = :id FOR UPDATE`) inside `@Transactional` `approveOrRejectExpense` | Tested with 2 concurrent threads approving two INR 1,500 expenses on an INR 2,000 project (`StaffCollectionAccountabilityTests.concurrencyAndDuplicateProtection`) on both PostgreSQL 18.2 and H2: **exactly 1 succeeded, 1 failed**, `availableProjectBalance = 500.00`. | **PASS** |
| 2 | **Concurrent staff ID generation (`MECT-ST-*`)** | PostgreSQL/H2 sequence `staff_code_seq` (`SELECT NEXTVAL('staff_code_seq')`) + uniqueness loop | Tested with 4 concurrent threads (`CountDownLatch`): 4 unique `MECT-ST-*` codes generated with 0 collisions on PostgreSQL 18.2 & H2. | **PASS** |
| 3 | **Concurrent project ID generation (`MECT-PRJ-*`)** | PostgreSQL/H2 sequence `project_code_seq` (`SELECT NEXTVAL('project_code_seq')`) + uniqueness loop | Tested with 4 concurrent threads (`CountDownLatch`): 4 unique `MECT-PRJ-*` codes generated with 0 collisions on PostgreSQL 18.2 & H2. | **PASS** |
| 4 | **Simultaneous / sequential QR regeneration** | `uq_staff_qr_one_active_per_staff` (`UNIQUE (staff_id) WHERE active = TRUE`) + `qrRepository.saveAndFlush(existing)` before insert | Verified on PostgreSQL 18.2: DB rejects >1 active QR per staff; `saveAndFlush` fixes Hibernate flush ordering during regeneration. | **PASS** |
| 5 | **Duplicate cash handover submission** | `handoverItemRepository.existsByCashCollection_Id(cc.getId())` + status transition to `UNDER_VERIFICATION` | Tested in `concurrencyAndDuplicateProtection`: second `submitHandover` with same `cashCollectionId` throws `IllegalStateException` (`409 Conflict`). | **PASS** |
| 6 | **Reuse of same cash collection in multiple handovers** | `existsByCashCollection_Id` check + status guard (`RECORDED`/`SUBMITTED` only) | Covered by `concurrencyAndDuplicateProtection` and `CollectionFinancialService.submitHandover`. | **PASS** |
| 7 | **Duplicate payment webhook delivery** | `paymentEventRepository.existsByProviderEventId(providerEventId)` + `findByProviderOrderIdForUpdate` | Covered in `DonationLifecycleService.confirmSuccessfulPaymentInternal` and `CashfreePaymentGatewayIntegrationTests`. | **PASS** |
| 8 | **Duplicate refund webhook delivery** | `existsByProviderEventId(providerEventId)` + `REFUND_REF:{refundId}` marker + `recordRefundToLedger` `[ref:{safeRef}]` check | Tested in `securityRbacHardeningOverdraftHandoverCustodyAndRefundLedger`: duplicate webhook returns `IGNORED_DUPLICATE*` with no second ledger entry. | **PASS** |
| 9 | **Multiple partial refunds** | `payment.getRefundedAmount().add(refundedAmount)` + per-refund-ref `[ref:...]` ledger marker + `netOnlineDonationAmount` | Tested partial refund INR 500 on INR 2,500 -> `PARTIALLY_REFUNDED`, net `2000.00`. | **PASS** |
| 10 | **Out-of-order payment & refund events** | Guard in `processRefundEventInternal`: rejects refunds unless `payment.status` is `SUCCESSFUL` or `PARTIALLY_REFUNDED` | Enforced in [DonationLifecycleService.java](file:///c:/Users/himan/OneDrive/Desktop/MAHAVIR%20TRUST/backend/src/main/java/org/mahavirtrust/backend/service/donation/DonationLifecycleService.java#L1054-L1066). | **PASS (Code Guard)** |

---

## 2. H2 vs PostgreSQL Dialect Fix Discovered

- Using JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)` with `PostgreSQLDialect` emitted `FOR NO KEY UPDATE`, which threw `InvalidDataAccessResourceUsageException` on H2 `MODE=PostgreSQL`.
- Replaced with native `SELECT * FROM collection_projects WHERE id = :id FOR UPDATE`, which executes cleanly on **both** PostgreSQL 18.2 and H2 `MODE=PostgreSQL`.
