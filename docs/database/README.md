# Database guide (Oracle Database 19c)

The schema is owned by the scripts in `database/` (`spring.jpa.hibernate.ddl-auto=none`). Scripts and JPA
entities use the same names, so the application can start against an Oracle schema created by
`run_all.sql` without Hibernate altering anything.

## 1. Install order

```
database/sequences/01_sequences.sql
database/schema/01_tables.sql
database/indexes/01_indexes.sql
database/views/01_views.sql
database/functions/01_functions.sql          -- BOOK_ROOM calls calculate_seasonal_tariff
database/procedures/00_package_errors.sql    -- pkg_staysphere exceptions + collection type
database/procedures/01_procedures.sql
database/triggers/01_triggers.sql
database/sample-data/01_sample_data.sql
database/reports/01_queries.sql              -- run interactively (bind variables)
```

`database/run_all.sql` executes steps 1–9 in that order via SQL*Plus.

Minimum privileges:

```sql
GRANT CONNECT, RESOURCE, CREATE VIEW, CREATE SEQUENCE, CREATE TRIGGER, CREATE PROCEDURE TO staysphere_user;
ALTER USER staysphere_user QUOTA UNLIMITED ON USERS;
```

## 2. Table catalogue (21 tables)

| # | Table | Purpose | Key relationships |
| --- | --- | --- | --- |
| 1 | `ROLES` | Role lookup (ADMIN, RECEPTION, HOUSEKEEPING, PURCHASE) | 1:N `USER_ROLES` |
| 2 | `USERS` | Login accounts, BCrypt hash, active flag | N:M `ROLES` via `USER_ROLES`; 1:1 `STAFF` |
| 3 | `USER_ROLES` | User↔role join | FK `USERS`, `ROLES` |
| 4 | `GUESTS` | Guest master (unique email + ID proof) | 1:N `BOOKINGS`, `BILLS` |
| 5 | `ROOM_TYPES` | Category + base tariff + capacity | 1:N `ROOMS` |
| 6 | `ROOMS` | 120 sellable rooms, status, tariff | N:1 `ROOM_TYPES`; 1:N `BOOKINGS`, `HOUSEKEEPING_TASKS`, `MAINTENANCE_REQUESTS` |
| 7 | `BOOKINGS` | Reservation, stay dates, status, tariff snapshot | FK guest, room, booked_by user; 1:1 `CHECK_INS`, `BILLS` |
| 8 | `CHECK_INS` | Actual arrival/departure, ID verification | 1:1 `BOOKINGS`; 1:N `BILLS` (nullable link) |
| 9 | `BILLS` | Invoice header, totals, payment status | 1:1 `BOOKINGS` (unique), N:1 `GUESTS`, 1:N `BILL_LINES`, `PAYMENTS` |
| 10 | `BILL_LINES` | Invoice line snapshots | N:1 `BILLS` (cascade delete) |
| 11 | `PAYMENTS` | Payment receipts (no card data) | N:1 `BILLS`, `USERS` (received_by) |
| 12 | `STAFF` | Employees, department, optional login link | N:1 `USERS`; 1:N `HOUSEKEEPING_TASKS` |
| 13 | `HOUSEKEEPING_TASKS` | Cleaning workflow | N:1 `ROOMS`, `STAFF` |
| 14 | `AMENITIES` | Supply item and stock level | 1:N `INVENTORY_TRANSACTIONS`, `PURCHASE_ORDER_LINES` |
| 15 | `INVENTORY_TRANSACTIONS` | Append-only stock ledger | N:1 `AMENITIES` |
| 16 | `VENDORS` | Suppliers with ACTIVE/INACTIVE status | 1:N `PURCHASE_ORDERS` |
| 17 | `PURCHASE_ORDERS` | Procurement header and workflow status | N:1 `VENDORS`, `USERS`; 1:N lines |
| 18 | `PURCHASE_ORDER_LINES` | Ordered / received quantities | N:1 `PURCHASE_ORDERS` (cascade), `AMENITIES` |
| 19 | `SEASONAL_TARIFFS` | Configurable season multipliers and date windows | Referenced by pricing functions/services |
| 20 | `AUDIT_LOGS` | Security and business audit trail | Logical references to users/entities |
| 21 | `MAINTENANCE_REQUESTS` | Room defects and resolution | N:1 `ROOMS`, `USERS` |

Naming convention: `snake_case` tables/columns, `pk_`, `fk_`, `uk_`, `ck_`, `ix_`, `seq_`, `vw_`, `trg_`
prefixes. Surrogate keys `NUMBER(19)`; money `NUMBER(12,2)`; quantities `NUMBER(10,2)`; timestamps
`TIMESTAMP`; `AUDIT_LOGS.details` is `CLOB`.

## 3. Integrity rules enforced in the database

| Rule | Mechanism |
| --- | --- |
| One invoice per booking | `uk_bills_booking` unique constraint |
| One check-in per booking | `uk_check_ins_booking` unique constraint |
| Unique guest email and ID proof | `uk_guests_email`, `uk_guests_id_proof` |
| Unique booking/PO/bill numbers | `uk_bookings_ref`, `uk_po_number`, `uk_bills_number` |
| Stay dates valid | `ck_bookings_dates (check_out_date > check_in_date)`, `ck_bookings_nights` |
| Enumerations valid | `ck_*_status`, `ck_*_priority`, `ck_payments_method`, `ck_inv_txn_type` |
| Non-negative money/stock | `ck_amenities_stock`, `ck_bills_totals`, `ck_po_lines_received <= quantity` |
| Received quantity bounded | `ck_po_lines_received` |
| Timestamps maintained | `trg_bookings_touch`, `trg_po_touch`, `trg_amenities_guard` |
| Booking/PO/user audit | `trg_bookings_audit`, `trg_po_audit`, `trg_users_audit` |

Double booking cannot be expressed as a simple unique constraint (ranges overlap), so it is enforced
transactionally in the service/procedure and audited by the query at the end of
`database/reports/01_queries.sql` (must always return zero rows).

## 4. Index strategy

| Index | Query it serves |
| --- | --- |
| `ix_bookings_room_dates (room_id, check_in_date, check_out_date, status)` | overlap detection (hottest path) |
| `ix_bookings_status_date`, `ix_bookings_checkout` | today's arrivals/departures, calendar |
| `ix_bills_status`, `ix_payments_bill` | revenue dashboards, invoice settlement |
| `ix_hk_tasks_status`, `ix_hk_tasks_staff` | housekeeping board, staff completion report |
| `ix_inv_txn_amenity`, `ix_inv_txn_created` | stock ledger and movement history |
| `ix_amenities_stock` | low-stock alerts (`stock_quantity <= reorder_level`) |
| `ix_po_status`, `ix_po_vendor` | procurement pipeline, vendor spend |
| `ix_audit_created`, `ix_audit_user_action` | audit search by date/user |

## 5. PL/SQL components

### Functions

| Function | Returns |
| --- | --- |
| `CALCULATE_SEASONAL_TARIFF(room_id, date)` | one-night tariff with season multiplier (CASE, wrap-aware) |
| `GET_ROOM_AVAILABILITY(check_in, check_out, room_type_id)` | `SYS_REFCURSOR` of free rooms (overlap rule) |
| `GET_ROOM_OCCUPANCY_PERCENTAGE(as_of)` | percentage of sellable rooms occupied |
| `GET_GUEST_TOTAL_SPENDING(guest_id)` | lifetime paid amount |

### Procedures

| Procedure | Behaviour |
| --- | --- |
| `BOOK_ROOM` | validates dates, locks room, overlap check, seasonal total, inserts CONFIRMED booking, returns id; raises `E_ROOM_NOT_AVAILABLE` (ORA-20001) |
| `CHECK_IN_GUEST` | CONFIRMED → CHECKED_IN, room OCCUPIED, one check-in row; raises on duplicate/early/not-ready |
| `CHECK_OUT_GUEST` | CHECKED_IN → CHECKED_OUT, room CLEANING, cleaning task, calls `GENERATE_BILL` |
| `GENERATE_BILL` | idempotent-by-constraint invoice with room/food/service/tax lines, 12% GST; raises `E_DUPLICATE_BILL` (ORA-20002) |
| `UPDATE_AMENITY_STOCK` | signed movement, negative guard, ledger row |
| `CREATE_PURCHASE_ORDER` | header + `pkg_staysphere.po_line_tab` lines, totals, DRAFT/PENDING_APPROVAL |
| `APPROVE_PURCHASE_ORDER` | PENDING_APPROVAL → APPROVED with approver and timestamp |
| `RECEIVE_PURCHASE_ORDER` | receives all pending quantities through `UPDATE_AMENITY_STOCK`, sets RECEIVED, refuses double receipt |
| `ASSIGN_HOUSEKEEPING_TASK` | creates task, marks room CLEANING when it was AVAILABLE |

Custom exceptions are declared in `pkg_staysphere`:

| Exception | Code | Meaning |
| --- | --- | --- |
| `E_ROOM_NOT_AVAILABLE` | ORA-20001 | overlapping active booking exists (mapped to HTTP 409 by `BookingPlsqlGateway`) |
| `E_DUPLICATE_BILL` | ORA-20002 | invoice already exists for the booking |
| `E_INSUFFICIENT_STOCK` | ORA-20003 | movement would make stock negative |
| `E_INVALID_PO_STATE` | ORA-20004 | action not allowed in current PO status |

Additional `raise_application_error` codes (-20005 … -20023) cover invalid dates, unknown records and
invalid workflow transitions; each procedure documents the message.

### Triggers

| Trigger | Purpose |
| --- | --- |
| `trg_bookings_audit` | audit booking creation and status changes |
| `trg_bookings_touch` | maintain `updated_at` |
| `trg_amenities_guard` | reject negative stock, refresh `last_updated` |
| `trg_po_touch`, `trg_po_audit` | PO timestamp and status audit |
| `trg_users_audit` | activation/deactivation audit |
| `trg_amenities_stock_ledger` (**disabled**, optional) | ledger from direct SQL updates only; must stay disabled while the Java service writes the ledger |

### Views

`vw_booking_details`, `vw_available_rooms`, `vw_daily_revenue`, `vw_low_stock_amenities`,
`vw_housekeeping_board`, `vw_guest_stay_summary`.

## 6. Transaction boundaries

| Operation | Boundary |
| --- | --- |
| Booking create/modify/cancel | one transaction; room row locked; overlap re-checked inside it |
| Check-in | one transaction: check-in row, booking status, room status |
| Check-out | one transaction: bill (or existing), payment, check-in, booking, room, cleaning task |
| Payment | one transaction; bill totals recomputed, conflict on overpayment |
| Stock movement | one transaction: amenity row locked, balance updated, ledger inserted |
| PO receive | one transaction; each line's pending quantity added to stock; status recomputed |
| PO approve | one transaction with status guard; `@PreAuthorize("hasRole('ADMIN')")` |

## 7. Sample data

`sample-data/01_sample_data.sql` creates:

- 4 roles and 4 users (BCrypt hash of `StaySphere@123`, development only)
- 4 room types and exactly 120 rooms (`Standard 60 / Deluxe 36 / Premium 18 / Suite 6`)
- 20 guests, 10 staff (`HK-001` linked to the housekeeping login), 12 amenities, 5 vendors
- 4 seasonal tariff rules
- 18 completed stays with check-ins, invoices and payments, 5 in-house guests, 3 arrivals,
  2 departures, 3 future bookings, 4 housekeeping tasks, 2 maintenance requests
- 2 purchase orders (pending approval, ordered) plus opening stock ledger rows and audit entries

Seeded booking references use the same `SS-YYYYMMDD-XXXX` shape as the running application and
`BOOK_ROOM` (for example `SS-20261130-0001`); the sample prices are computed with
`CALCULATE_SEASONAL_TARIFF`, so they respect the active seasonal multipliers.

## 8. Verification

```sql
SELECT COUNT(*) FROM rooms;                                  -- 120
SELECT rt.type_name, COUNT(*) FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 GROUP BY rt.type_name;                                      -- Standard 60, Deluxe 36, Premium 18, Suite 6
SELECT status, COUNT(*) FROM rooms GROUP BY status;
SELECT COUNT(*) FROM guests;                                 -- 20
SELECT COUNT(*) FROM staff;                                  -- 10
SELECT COUNT(*) FROM vendors;                                -- 5
SELECT COUNT(*) FROM bills WHERE booking_id IS NOT NULL;
SELECT index_name, table_name FROM user_indexes ORDER BY table_name;
SELECT object_name, object_type, status FROM user_objects
 WHERE object_type IN ('PROCEDURE','FUNCTION','TRIGGER','VIEW') ORDER BY object_type, object_name;
```

Double-booking audit (must return no rows):

```sql
SELECT a.booking_id, b.booking_id, a.room_id
  FROM bookings a JOIN bookings b
    ON b.room_id = a.room_id AND b.booking_id > a.booking_id
   AND b.status IN ('PENDING','CONFIRMED','CHECKED_IN')
 WHERE a.status IN ('PENDING','CONFIRMED','CHECKED_IN')
   AND a.check_in_date < b.check_out_date
   AND a.check_out_date > b.check_in_date;
```

## 9. Rollback / reinstall

```sql
-- Drop in dependency order (development databases only)
BEGIN
  FOR t IN (SELECT table_name FROM user_tables ORDER BY table_name) LOOP
    EXECUTE IMMEDIATE 'DROP TABLE ' || t.table_name || ' CASCADE CONSTRAINTS PURGE';
  END LOOP;
END;
/
-- Then drop views, sequences, procedures/functions/package, triggers, or drop and recreate the user.
```

Never run the drop block against a database that holds real hotel data.

## 10. Oracle availability on this machine

No Oracle instance or Docker engine was available, so the DDL and PL/SQL in this folder have **not been
executed** here. They were written to match the JPA mappings column-for-column. Run `database/run_all.sql`
on Oracle 19c and then start the backend without the `dev` profile to validate the Oracle path. The
`docs/testing/README.md` database section lists which checks remain unexecuted for that reason.
