# ShopSphere - Data Integrity Investigation Report

**Investigation date:** December 4, 2026

## 1. Product 101 - Inventory discrepancy

### December 2 database backup

| Field | Value |
|---|---:|
| Product ID | 101 |
| Total quantity | 63 |
| Available quantity | 14 |
| Reserved quantity | 3 |
| Version | 7 |

The recorded quantities do not reconcile:

63 - (14 + 3) = 46 unexplained units.

### Current database snapshot

| Field | Value |
|---|---:|
| Product ID | 101 |
| Total quantity | 63 |
| Available quantity | 27 |
| Reserved quantity | 3 |
| Version | 20 |

Current discrepancy:

63 - (27 + 3) = 33 unexplained units.

### Investigation findings

- Only three historical inventory transactions exist for Product 101.
- The transactions are ADD, REDUCE and RESTORE, each involving two units.
- No corresponding order-linked inventory audit records were found for the historical orders investigated.
- No MySQL triggers were found on the inventory table.
- No scheduled database events were returned by SHOW EVENTS.
- The former InventoryConcurrencyTest used Product ID 101 directly.
- That test increased available quantity without increasing total quantity or creating an audit transaction.
- The increase of 13 available units and version increments from 7 to 20 are strongly consistent with 13 successful executions of that old test. Historical logs are unavailable to prove the exact execution count.

### Corrective action

- A separate shopsphere_inventory_test_db was created.
- Inventory integration tests were configured to use the test profile.
- The concurrency test was changed to use temporary inventory data and clean it up.
- Inventory Service tests subsequently passed.
- Product 101 remained unchanged after the isolated test run.

### Outstanding issue

The original 46-unit discrepancy in the December 2 backup remains unexplained.

No manual stock adjustment was performed because the authoritative original quantity could not be established.

## 2. Legacy pending payments - Orders 21 and 22

| Order ID | Order status | Order payment method | Payment amount | Payment method | Payment status |
|---|---|---|---:|---|---|
| 21 | PLACED | COD | 60000.00 | UPI | PENDING |
| 22 | PLACED | COD | 60000.00 | UPI | PENDING |

Both payment records have attempt number 1 and were created on November 30, 2026.

### Investigation findings

- Payment Service creates a PENDING record before confirming the order.
- Payment becomes SUCCESS only after order confirmation succeeds.
- If order confirmation fails, the payment remains PENDING for reconciliation.
- The current payment implementation is simulated and does not process real bank transactions.
- The exact historical cause of the two confirmation failures could not be established from the available logs.

### Corrective action

- Historical orders and payment records were preserved.
- No payment was manually marked SUCCESS or FAILED.
- No records were deleted.
- Both records remain unresolved legacy payment attempts.

## 3. Recent checkout verification

The following workflows were tested on December 4, 2026:

| Test | Result |
|---|---|
| UPI checkout - Order 38 | SUCCESS |
| Simulated payment decline | No order, payment or inventory transaction created |
| COD checkout and cancellation - Order 39 | SUCCESS; inventory restored |
| CARD checkout - Order 40 | SUCCESS |
| NET_BANKING checkout - Order 41 | SUCCESS |
| Checkout idempotency replay - Order 41 | Original order returned; no duplicate payment or inventory transaction |
| Customer payment ownership | Verified |
| Admin payment listing access | Verified |
| Customer access to admin payment listing | Correctly rejected with HTTP 403 |

All payments above are simulated demonstration transactions, not real bank transfers.

## 4. Final recommendations

1. Preserve historical orders and payment records.
2. Do not manually adjust Product 101 without reliable stock evidence.
3. Keep automated integration tests isolated from development inventory data.
4. Investigate legacy pending payments only when authoritative reconciliation evidence becomes available.
5. Include these known limitations in project documentation.