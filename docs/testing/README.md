# StaySphere testing report

## 1. Scope and environment

| Item | Value |
| --- | --- |
| Date of execution | 2 December 2026 |
| Build | `mvn -B test` (backend), `npm run build` (frontend) |
| Runtime | Windows 11, JDK 17.0.12, Maven 3.9, Node 22, npm 10 |
| Backend profile used for tests | `dev` (H2 in Oracle compatibility mode, `create-drop`, seeded) |
| Oracle 19c instance | **Not available** — Oracle DDL/PL/SQL execution not tested here |
| Oracle Forms/Reports/Fusion/BI Publisher/ESS | **Not available** — documentation only |

Tests are repeatable with:

```bash
cd backend && mvn -B test
cd frontend && npm run build
```

## 2. Automated backend tests — executed

`mvn -B test` result: **Tests run: 17, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**.

### 2.1 Authentication and authorization — `SecurityAndAccessIntegrationTest` (7 tests)

| # | Case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 1 | Login as admin with valid password | 200, access + refresh token, user role ADMIN, no hash | 200, tokens present, no `passwordHash` | Pass |
| 2 | Login with wrong password | 401 | 401 | Pass |
| 3 | Anonymous request to `/dashboard/admin` and `/guests` | 401 | 401 | Pass |
| 4 | Reception reads guests / blocked from users, reports, audit, room create and update | 200 / 403 | 200 / 403 | Pass |
| 5 | Housekeeping reads tasks, blocked from bills and PO approval | 200 / 403 | 200 / 403 | Pass |
| 6 | Purchase reads amenities, blocked from PO approval | 200 / 403 | 200 / 403 | Pass |
| 7 | Admin dashboard allowed for admin, forbidden for purchase | 200 / 403 | 200 / 403 | Pass |

### 2.2 Bookings — `BookingApiIntegrationTest` (3 tests)

| # | Case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 8 | Create booking for an available room | 201, status CONFIRMED, nights/total priced | 201, correct nights and total | Pass |
| 9 | Overlapping booking for same room | 409 "already booked" | 409 | Pass |
| 10 | Availability search excludes the booked room | room id absent | absent | Pass |
| 11 | Back-to-back stay (new check-in = previous checkout) | 201 (not an overlap) | 201 | Pass |
| 12 | Check-out before check-in | 400 | 400 | Pass |
| 13 | Four concurrent bookings, same room and dates | exactly one 201, three 409 | one 201, three 409 | Pass |

The concurrency case exercises the pessimistic room lock plus overlap re-check; it is the automated proof
that the frontend is not the double-booking control.

### 2.3 Front desk and billing — `FrontDeskBillingIntegrationTest` (1 end-to-end test)

| # | Step | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 14 | Book today's arrival and check in with ID verified | 201, room becomes OCCUPIED | 201 | Pass |
| 15 | Repeat check-in for the same booking | 409 | 409 | Pass |
| 16 | Generate invoice with food/additional/discount | 201, totals > 0, status PENDING | 201 | Pass |
| 17 | Generate a second invoice for the same booking | 409 | 409 | Pass |
| 18 | Invoice payload | invoice number and GSTIN present | present | Pass |
| 19 | Record a 1000 cash payment | 2xx, bill amountPaid 1000, PARTIALLY_PAID | correct | Pass |
| 20 | Check out with zero further collection | 200, check-in CHECKED_OUT, cleaning task message | correct | Pass |
| 21 | Booking status after checkout | CHECKED_OUT | CHECKED_OUT | Pass |
| 22 | Room status after checkout | CLEANING | CLEANING | Pass |
| 23 | Pending cleaning task exists for the room | task found | found | Pass |

### 2.4 Inventory and purchasing — `InventoryPurchaseIntegrationTest` (2 tests)

| # | Case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 24 | Stock-out greater than available | 400, balance unchanged | 400 | Pass |
| 25 | Stock-in 5 then stock-out 5 | balances restored, ledger row balance ≥ 0 | restored | Pass |
| 26 | Receive a PENDING_APPROVAL purchase order | 400 | 400 | Pass |
| 27 | Purchase user approves the order | 403 | 403 | Pass |
| 28 | Admin approves the order | 200, APPROVED | 200 | Pass |
| 29 | Receive all 10 units | 200, RECEIVED, stock +10 | correct | Pass |
| 30 | Receive the same order again | not 2xx, stock unchanged | refused, stock unchanged | Pass |

### 2.5 Seasonal pricing — `TariffServiceTest` (4 tests)

| # | Case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 31 | Festival season (20 Dec–5 Jan) resolves across the year end | FESTIVAL on 26 Dec and 3 Jan | FESTIVAL | Pass |
| 32 | Multipliers are configuration-driven (1.50 summer, 1.75 festival, 1.00 normal) | 1500 / 1750 / 1000 on a 1000 base | exact | Pass |
| 33 | Stay crossing normal→summer is priced per night | 3 nights total 3500, average 1166.67, dominant SUMMER | exact | Pass |
| 34 | Zero-night stay | BusinessException | thrown | Pass |

## 3. Frontend verification

| Check | Command | Result |
| --- | --- | --- |
| Production build | `npm run build` | **Pass** — 2003 modules, `dist/` produced, no errors |
| Lint | `npm run lint` (oxlint) | Run during development; remaining warnings are non-blocking style findings |
| Dev server | `npm run dev -- --host 127.0.0.1 --port 5173` | Boots in ~1.2 s, responds 200, registered as the live preview |
| API proxy | `/api` proxied to `127.0.0.1:8080` | Login and dashboards load against the running backend |

Automated browser E2E (Playwright/Cypress) was **not** added. The UI was exercised manually against the
running API (login as each role, dashboard load, lists, dialogs). Buttons without a backend action were not
shipped; actions call the services described in `docs/api/README.md`.

### 3.1 API smoke checks (executed against the running dev backend)

All returned HTTP 200 with an admin token:

`/api/health`, `/api/auth/login`, `/api/auth/me`, `/api/dashboard/admin`, `/api/dashboard/reception`,
`/api/dashboard/housekeeping`, `/api/dashboard/purchase`, `/api/rooms`, `/api/rooms/types`,
`/api/rooms/summary`, `/api/guests`, `/api/bookings`, `/api/bookings/calendar`, `/api/bills`,
`/api/amenities`, `/api/amenities/low-stock`, `/api/inventory/transactions`, `/api/vendors`,
`/api/vendors/active`, `/api/purchase-orders`, `/api/housekeeping/tasks`, `/api/housekeeping/maintenance`,
`/api/staff`, `/api/users`, `/api/audit-logs`, `/api/reports/occupancy`, `/api/reports/revenue`,
`/api/reports/bookings`, `/api/reports/inventory`, `/api/reports/housekeeping`, `/api/reports/vendors`.

Observed dashboard figures for the seeded dataset: 120 rooms, 108 available, 5 occupied, 3 reserved,
3 cleaning, 1 maintenance, today's revenue ₹32,659.20, outstanding ₹10,080.00, low stock 5.

## 4. Database tests — not executed here

The following are specified and scripted but **could not be run** because no Oracle instance is installed
on this machine. They must be executed on Oracle 19c before claiming database-level verification.

| # | Case | How to test | Expected |
| --- | --- | --- | --- |
| D1 | Primary-key uniqueness | `INSERT INTO rooms` with an existing `room_id` | ORA-00001 |
| D2 | Foreign-key enforcement | Insert a booking with unknown `guest_id` | ORA-02291 |
| D3 | One invoice per booking | Second `INSERT INTO bills` for same `booking_id` | ORA-00001 (`uk_bills_booking`) |
| D4 | Date constraint | Booking with `check_out_date <= check_in_date` | ORA-02290 (`ck_bookings_dates`) |
| D5 | Negative stock | `UPDATE amenities SET stock_quantity = -1` | ORA-02290 / ORA-20003 from trigger |
| D6 | `BOOK_ROOM` success | Execute with a free room and valid dates | booking id returned |
| D7 | `BOOK_ROOM` overlap | Repeat overlapping range | ORA-20001 (`E_ROOM_NOT_AVAILABLE`) |
| D8 | `BOOK_ROOM` invalid dates | checkout ≤ checkin | ORA-20005 |
| D9 | `BOOK_ROOM` blocked room | room in MAINTENANCE | ORA-20008 |
| D10 | `CHECK_IN_GUEST` duplicate | call twice | ORA-20015 |
| D11 | `CHECK_OUT_GUEST` | active stay | bill id + task id returned |
| D12 | `GENERATE_BILL` duplicate | call twice | ORA-20002 |
| D13 | `UPDATE_AMENITY_STOCK` negative | issue more than balance | ORA-20003, no ledger row |
| D14 | `RECEIVE_PURCHASE_ORDER` idempotency | call twice | second ORA-20004, stock unchanged |
| D15 | `APPROVE_PURCHASE_ORDER` wrong state | approve a DRAFT | ORA-20004 |
| D16 | Booking audit trigger | insert a booking | row in `AUDIT_LOGS` with `BOOKING_CREATED` |
| D17 | PO audit trigger | approve a PO | `PURCHASE_ORDER_APPROVED` audit row |
| D18 | Timestamp trigger | update a booking | `updated_at` changes |
| D19 | All 12 report queries | Run with bind dates | rows returned, no ORA errors |
| D20 | Double-booking audit query | After `BOOK_ROOM` attempts | zero rows |

Recommended automation: Oracle SQL Developer unit tests or utPLSQL for D6–D15, and the SQL in
`database/reports/01_queries.sql` for D19–D20.

## 5. Traceability to requirements

| Requirement | Evidence |
| --- | --- |
| JWT + BCrypt + RBAC | tests 1–7; `SecurityConfig`, `AuthService` |
| No double booking | tests 8–13; `BookingService`, `BOOK_ROOM` |
| Seasonal tariffs | tests 31–34; `TariffService`, `CALCULATE_SEASONAL_TARIFF` |
| Check-in/out, billing, invoice | tests 14–23 |
| Inventory integrity | tests 24–25; service guard, CHECK, trigger |
| PO approval restricted to admin | tests 27–28; `@PreAuthorize` |
| Receipt idempotency | tests 29–30 |
| Housekeeping readiness | test 23; `HousekeepingService` completion rules |
| Reports | smoke checks; 12 SQL reports |
| Four dashboards | smoke checks for all four endpoints |
| Oracle database | scripts provided; execution pending an Oracle instance (section 4) |
| Oracle Forms/Reports/Fusion/BIP/ESS | documentation only (no product environment) |

## 6. Gaps and risks

- Oracle-specific behaviour (PL/SQL compilation, locking semantics under Oracle, `SYS_REFCURSOR`) is
  unverified here; H2 does not prove Oracle compatibility. Run section 4 on Oracle 19c.
- No browser E2E suite; UI regressions would be caught only by manual checks and build/lint.
- The `dev` profile seeds relative dates, so tests that select "the first available room" are robust to the
  calendar but assume the seeded dataset is present.
- jsPDF invoices are browser-generated; fonts and pagination should be reviewed on the target printers.
