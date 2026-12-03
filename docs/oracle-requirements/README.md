# Oracle Forms, Oracle Reports, EBS/Fusion, BI Publisher and ESS guide

> **Status: documentation only.** No Oracle Forms, Oracle Reports, Oracle E-Business Suite, Oracle Fusion
> Cloud, BI Publisher or Enterprise Scheduler (ESS) environment was available while building StaySphere.
> Nothing in this repository is a configured Oracle Forms/Reports/Fusion artifact, and the React screens
> are **not** Oracle Forms. This guide specifies exactly what to build, with the SQL, procedures and
> mappings already provided by this project.
>
> The primary application is the React SPA + Spring Boot API. Everything below is the implementation path
> for the original academic problem statement.

Prerequisites on the target Oracle environment:

- Oracle Database 19c with `database/run_all.sql` installed
- Oracle Forms 12c (or 14c) and Reports 12c (or 14c) with WebLogic
- For EBS: an application tier with a custom schema and the `APPS` synonym convention
- For Fusion: a sandbox with Integration/BI Publisher roles
- For BI Publisher: a catalog folder and a data source pointing at the StaySphere schema
- For ESS: a job definition and a schedule (Fusion)

---

## 1. Oracle Forms

### 1.1 Object groups / windows

| Form | Blocks | Base table / source | Notes |
| --- | --- | --- | --- |
| `STAYSPHERE_LOGIN.fmb` | `USERS` | `USERS`, `USER_ROLES` | Hash verification cannot run in Forms; call the Spring API or a DB function `VERIFY_PASSWORD` built on `DBMS_CRYPTO` — prefer calling the API for a single auth source |
| `BOOKING.fmb` | `BOOKINGS`, `GUESTS`, `ROOMS`, control | `BOOKINGS`, `GUESTS`, `ROOMS` | The booking form |
| `CHECKINOUT.fmb` | `CHECK_INS`, `BOOKINGS`, calendar | `CHECK_INS`, `BOOKINGS` | Calendar for arrivals/departures |
| `ROOM_BOARD.fmb` | `ROOMS` | `ROOMS` | Room List of Values |
| `HOUSEKEEPING.fmb` | `TASKS` | `HOUSEKEEPING_TASKS` | Task assignment |
| `PURCHASE.fmb` | `PO`, `PO_LINES` | `PURCHASE_ORDERS`, `PURCHASE_ORDER_LINES` | Multi-line order entry |

### 1.2 Booking form (`BOOKING.fmb`)

1. Create a form on `BOOKINGS` with items:
   `GUEST_ID`, `ROOM_ID`, `CHECK_IN_DATE`, `CHECK_OUT_DATE`, `ADULTS`, `CHILDREN`,
   `SPECIAL_REQUESTS`, `STATUS` (display), `NIGHTLY_TARIFF` (display), `TOTAL_AMOUNT` (display).
2. Make `GUEST_ID` and `ROOM_ID` non-database text items with LOVs; populate display fields with
   `POST-QUERY`/`WHEN-VALIDATE-ITEM`.
3. **Do not insert directly into `BOOKINGS`.** Use the supplied procedure so overlap protection and
   seasonal pricing cannot be bypassed:

```sql
DECLARE
    v_booking_id NUMBER;
BEGIN
    book_room(
        p_guest_id         => :BOOKING.GUEST_ID,
        p_room_id          => :BOOKING.ROOM_ID,
        p_check_in         => :BOOKING.CHECK_IN_DATE,
        p_check_out        => :BOOKING.CHECK_OUT_DATE,
        p_adults           => :BOOKING.ADULTS,
        p_children         => NVL(:BOOKING.CHILDREN, 0),
        p_special_requests => :BOOKING.SPECIAL_REQUESTS,
        p_user_id          => :GLOBAL.USER_ID,
        p_booking_id       => v_booking_id);
    :BOOKING.BOOKING_ID := v_booking_id;
    :SYSTEM.MESSAGE_LEVEL := 5;
    MESSAGE('Booking ' || v_booking_id || ' confirmed');
    COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -20001 THEN
            MESSAGE('Room is not available for the selected dates');
            RAISE FORM_TRIGGER_FAILURE;
        ELSE
            MESSAGE('Booking failed: ' || SQLERRM);
            RAISE FORM_TRIGGER_FAILURE;
        END IF;
END;
```

4. Validate dates in `WHEN-VALIDATE-ITEM`:

```
IF :BOOKING.CHECK_OUT_DATE <= :BOOKING.CHECK_IN_DATE THEN
   MESSAGE('Check-out must be after check-in');
   RAISE FORM_TRIGGER_FAILURE;
END IF;
```

5. Display the seasonal quote live:

```sql
SELECT calculate_seasonal_tariff(:BOOKING.ROOM_ID, :BOOKING.CHECK_IN_DATE) * 
       (:BOOKING.CHECK_OUT_DATE - :BOOKING.CHECK_IN_DATE)
  INTO :BOOKING.TOTAL_AMOUNT
  FROM dual;
```

### 1.3 Calendar for check-in and check-out

Forms has no native date-range calendar; use a control block drawn as a 7×6 grid:

1. Create non-database block `CALENDAR` with 42 items `D1..D42` (display only), plus `CAL_MONTH`,
   `CAL_YEAR` and `CAL_SELECTED_DATE`.
2. On `WHEN-NEW-FORM-INSTANCE`, render the current month with `TO_CHAR(date,'DD')`; grey out days outside
   the month.
3. `WHEN-MOUSE-CLICK` on a day sets `:BOOKING.CHECK_IN_DATE`; the second click sets `CHECK_OUT_DATE` and
   rejects earlier dates.
4. Highlight days that are unavailable for the selected room:

```sql
SELECT COUNT(*)
  INTO v_conflicts
  FROM bookings
 WHERE room_id = :BOOKING.ROOM_ID
   AND status IN ('PENDING','CONFIRMED','CHECKED_IN')
   AND check_in_date  < :CAL_SELECTED_DATE + 1
   AND check_out_date > :CAL_SELECTED_DATE;
```

### 1.4 Room List of Values (LOV)

LOV `LOV_ROOMS` on `BOOKING.ROOM_ID`:

```sql
SELECT r.room_number, rt.type_name, r.floor_number, r.max_capacity, r.tariff, r.room_id
  FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 WHERE r.status NOT IN ('MAINTENANCE','OUT_OF_SERVICE')
   AND NOT EXISTS (
         SELECT 1 FROM bookings b
          WHERE b.room_id = r.room_id
            AND b.status IN ('PENDING','CONFIRMED','CHECKED_IN')
            AND b.check_in_date  < NVL(:BOOKING.CHECK_OUT_DATE, SYSDATE + 1)
            AND b.check_out_date > NVL(:BOOKING.CHECK_IN_DATE, SYSDATE))
 ORDER BY r.room_number;
```

Return item `ROOM_ID`; display `ROOM_NUMBER`. Add `LOV_GUESTS` over `GUESTS` ordered by last name.

### 1.5 Toolbar canvas and record navigation

- Create a toolbar canvas (`TOOLBAR_CANVAS`) with iconic buttons: New, Save, Query (Enter Query /
  Execute Query), Previous Record, Next Record, Delete (cancel booking), Print, Exit.
- `KEY-CREREC` → clear the booking block and default dates (`SYSDATE`, `SYSDATE + 1`).
- `KEY-NXTREC` / `KEY-PRVREC` → `NEXT_RECORD` / `PREVIOUS_RECORD`.
- `KEY-ENTQRY` / `KEY-EXEQRY` → `ENTER_QUERY` / `EXECUTE_QUERY`.
- Save button calls `book_room`/`update` logic above; never leave `COMMIT` implicit on navigation.
- Cancel booking button:

```sql
UPDATE bookings
   SET status = 'CANCELLED', cancelled_at = SYSTIMESTAMP, cancellation_reason = :reason
 WHERE booking_id = :BOOKING.BOOKING_ID AND status IN ('PENDING','CONFIRMED');
```

- Print button invokes the Reports report in section 2.1.

### 1.6 Check-in/check-out form

- `CHECK_IN` button calls `check_in_guest(:BOOKING.BOOKING_ID, :GLOBAL.USER_ID, 1, :notes, :check_in_id)`.
- `CHECK_OUT` button calls `check_out_guest(...)`; show the returned bill id, then run the invoice report
  for that bill.
- Disable both buttons unless the booking status allows the action (`CONFIRMED` / `CHECKED_IN`).

### 1.7 Forms security

- Set `Form` property `Menu Module` to a custom menu whose roles map to ADMIN/RECEPTION/HOUSEKEEPING/PURCHASE.
- Use `GET_APPLICATION_PROPERTY(USERNAME)` only for display; authorize through a database role check:

```sql
SELECT COUNT(*) INTO v_ok
  FROM user_roles ur JOIN roles r ON r.role_id = ur.role_id
 WHERE ur.user_id = :GLOBAL.USER_ID AND r.role_name = 'ADMIN';
```

- Do not embed database passwords in Forms; connect with a proxy user and set `CLIENT_IDENTIFIER` to the
  logged-in username so triggers and auditing can see the actor.

---

## 2. Oracle Reports

Create reports in Reports Builder with a SQL query, a group, and a repeating frame. All reports must show
the hotel header, a generation timestamp and **page numbers with a footer**.

### 2.1 Daily occupancy report (tabular)

Query (parameters `P_DATE`):

```sql
SELECT r.room_number,
       rt.type_name,
       r.floor_number,
       r.status,
       g.first_name || ' ' || g.last_name AS guest_name,
       b.booking_ref,
       b.check_out_date
  FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
  LEFT JOIN bookings b
    ON b.room_id = r.room_id
   AND b.status = 'CHECKED_IN'
  LEFT JOIN guests g ON g.guest_id = b.guest_id
 WHERE r.status <> 'OUT_OF_SERVICE'
 ORDER BY r.floor_number, r.room_number;
```

Layout: tabular, columns as above, summary line with counts by status and
`GET_ROOM_OCCUPANCY_PERCENTAGE(:P_DATE)`.

### 2.2 Revenue summary by room type

```sql
SELECT rt.type_name,
       COUNT(b.bill_id)        AS invoices,
       SUM(b.room_charges)     AS room_charges,
       SUM(b.tax_amount)       AS gst,
       SUM(b.grand_total)      AS billed,
       SUM(b.amount_paid)      AS collected,
       SUM(b.balance_due)      AS outstanding
  FROM bills b
  JOIN bookings bk ON bk.booking_id = b.booking_id
  JOIN rooms r     ON r.room_id = bk.room_id
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 WHERE b.generated_at >= TRUNC(:P_FROM) AND b.generated_at < TRUNC(:P_TO) + 1
 GROUP BY rt.type_name
 ORDER BY billed DESC;
```

Use a matrix or tabular layout with a total row. Page footer:
`Page &<PAGE> of &<TOTALPAGES>` and `Generated &<SYSDATE>`.

### 2.3 Guest invoice report (also used as the BI Publisher model, section 4)

```sql
SELECT b.bill_number, b.generated_at,
       g.first_name || ' ' || g.last_name AS guest_name,
       g.email, g.phone,
       bk.booking_ref, r.room_number, rt.type_name,
       bk.check_in_date, bk.check_out_date, bk.nights,
       b.room_charges, b.food_charges, b.additional_services,
       b.subtotal, b.tax_rate, b.tax_amount, b.discount,
       b.grand_total, b.amount_paid, b.balance_due, b.payment_status
  FROM bills b
  JOIN guests g    ON g.guest_id = b.guest_id
  JOIN bookings bk ON bk.booking_id = b.booking_id
  JOIN rooms r     ON r.room_id = bk.room_id
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 WHERE b.bill_id = :P_BILL_ID;
```

Second query (lines) grouped by `BILL_NUMBER`; third (payments). Layout as a formal invoice: hotel name,
address, GSTIN, guest block, line table, totals, payment table, footer.

### 2.4 Other reports

| Report | Query source |
| --- | --- |
| Booking history | `database/reports/01_queries.sql` #11/#2 + `vw_booking_details` |
| Housekeeping task report | `vw_housekeeping_board`, filter status/date |
| Amenity stock / low stock | `vw_low_stock_amenities`, `AMENITIES` |
| Vendor purchase report | query #10 |
| Monthly revenue | query #4 |

### 2.5 Report parameters and triggers

- Parameters: `P_FROM`, `P_TO` (DATE), `P_BILL_ID` (NUMBER), `P_DATE` (DATE), `P_ROOM_TYPE` (CHAR).
- `Before Report` trigger: validate `P_FROM <= P_TO`, default to the current month.
- `After Parameter Form` trigger: populate the room-type LOV from `ROOM_TYPES`.
- Use `SRW.MESSAGE` for validation failures, not silent empty output.

---

## 3. Oracle EBS / Fusion security mapping

### 3.1 Function security (who can open which function)

| Function / screen | Menu label | Granted roles |
| --- | --- | --- |
| `SS_ADMIN_DASHBOARD` | Hotel dashboard | Hotel Manager (ADMIN) |
| `SS_BOOKING` | Bookings | Front Desk (RECEPTION), Hotel Manager |
| `SS_CHECKINOUT` | Check-in / check-out | Front Desk, Hotel Manager |
| `SS_GUEST` | Guests | Front Desk, Hotel Manager |
| `SS_BILLING` | Billing & invoices | Front Desk, Hotel Manager |
| `SS_ROOM_BOARD` | Rooms | Front Desk (view), Housekeeping (status), Hotel Manager |
| `SS_HOUSEKEEPING` | Cleaning tasks | Housekeeping, Hotel Manager |
| `SS_MAINTENANCE` | Maintenance | Housekeeping, Hotel Manager |
| `SS_AMENITIES` | Amenities / stock | Purchase, Hotel Manager |
| `SS_VENDORS` | Vendors | Purchase, Hotel Manager |
| `SS_PURCHASE_ORDERS` | Purchase orders | Purchase, Hotel Manager |
| `SS_PO_APPROVE` | Approve purchase order | Hotel Manager only |
| `SS_REPORTS` | Reports | Hotel Manager |
| `SS_USERS` | User accounts | Hotel Manager |
| `SS_AUDIT` | Audit trail | Hotel Manager |

EBS implementation:

1. Register a custom application `StaySphere` with a basepath and a custom schema.
2. Define forms functions (`Application Object Library → Form → Functions`) pointing at the `.fmb` with
   the parameters above.
3. Define menus (`Menus`) and request groups; attach to a custom responsibility.
4. Create responsibilities: `StaySphere Hotel Manager`, `StaySphere Front Desk`,
   `StaySphere Housekeeping`, `StaySphere Purchase`, each with menu exclusions for the functions above.
5. Assign responsibilities to demo users only in a test instance.

Fusion implementation:

1. In the sandbox, create an `FND_FUNCTION`-equivalent via the Functional Setup Manager: define the
   job role and the privilege set.
2. Map each screen to a privilege (`ss.booking.manage`, `ss.po.approve`, …) and group privileges into
   job roles: `StaySphere Manager`, `StaySphere Front Desk Agent`, `StaySphere Housekeeping Attendant`,
   `StaySphere Purchase Officer`.
3. Assign roles to test users and verify that the Approve action is absent without the manager role.

### 3.2 Data security (which rows a user may see)

| Role | Data access rule |
| --- | --- |
| Front Desk | All guests/bookings for the property; own shift's cash collections |
| Housekeeping | Only rooms and tasks assigned to the staff member's `STAFF_ID` (plus unassigned tasks) |
| Purchase | All vendors, amenities and purchase orders; cannot view guest billing or payroll |
| Hotel Manager | Full property data including financials and audit |

Implementation options:

- **VPD / Row-Level Security** on `HOUSEKEEPING_TASKS`:

```sql
CREATE OR REPLACE FUNCTION hk_task_predicate(schema_name VARCHAR2, object_name VARCHAR2)
RETURN VARCHAR2 IS
    v_staff_id NUMBER;
BEGIN
    SELECT staff_id INTO v_staff_id
      FROM staff WHERE user_id = SYS_CONTEXT('STAYSPHERE_CTX','USER_ID');
    RETURN 'assigned_staff_id = ' || v_staff_id || ' OR assigned_staff_id IS NULL';
EXCEPTION
    WHEN NO_DATA_FOUND THEN RETURN '1=0';
END;
/

BEGIN
    DBMS_RLS.ADD_POLICY(
        object_schema   => USER,
        object_name     => 'HOUSEKEEPING_TASKS',
        policy_name     => 'HK_TASK_ACCESS',
        function_schema => USER,
        policy_function => 'HK_TASK_PREDICATE',
        statement_types => 'SELECT,UPDATE');
END;
/
```

  Set `SYS_CONTEXT('STAYSPHERE_CTX','USER_ID')` in the Forms `WHEN-NEW-FORM-INSTANCE` trigger.
- **EBS MOAC / Fusion data roles** for organization-level restriction when the hotel group runs multiple
  properties. Register each property as a business unit and restrict responsibilities/roles accordingly.
- **Backend parity:** the Spring API already enforces the same matrix in `SecurityConfig`; see
  `docs/architecture/README.md` §4. Any EBS/Fusion implementation must mirror it, not replace it silently.

### 3.3 EBS/Fusion setup checklist

1. Custom schema + synonyms for `STAYSPHERE_USER` objects.
2. Concurrent programs (reports) registered with parameters `P_FROM`, `P_TO`.
3. Request groups and menus defined; responsibilities created.
4. Function security tested per role: book, check-in, approve PO, view audit.
5. Data security tested: housekeeping user sees only assigned rooms/tasks.
6. Audit of approvals enabled (EBS `FND_LOG`/`FND_AUDIT` or Fusion business events).

---

## 4. BI Publisher – guest invoice template

### 4.1 Data model

Create a data model `StaySphere_Invoice` with:

- Parameter `P_BILL_ID` (Number, required).
- Dataset `INVOICE` using the query in section 2.3.
- Dataset `LINES`:

```sql
SELECT line_type, description, quantity, unit_price, line_total
  FROM bill_lines
 WHERE bill_id = :P_BILL_ID
 ORDER BY bill_line_id;
```

- Dataset `PAYMENTS`:

```sql
SELECT paid_at, method, reference_no, amount
  FROM payments
 WHERE bill_id = :P_BILL_ID
 ORDER BY paid_at;
```

- Trigger `Before Data` (optional): default `P_BILL_ID` from a URL parameter for ESS use.

### 4.2 RTF template outline

1. Header: hotel name, address, GSTIN (`StaySphere Residency, Ooty`, `33STAYS1234F1Z5`).
2. Invoice identity: `BILL_NUMBER`, `GENERATED_AT`, `PAYMENT_STATUS`.
3. Guest block: name, email, phone; booking ref, room, stay dates.
4. Line table: `<?for-each:LINES?>` with description, qty, unit price, line total.
5. Totals: room charges, food, additional services, subtotal, GST (`TAX_RATE`, `TAX_AMOUNT`), discount,
   grand total, paid, balance.
6. Payments table: `<?for-each:PAYMENTS?>`.
7. Footer: `Page <?xdoxslt:get_variable($_XDOCTX,'page')?> of <?xdoxslt:get_variable($_XDOCTX,'lastpage')?>`
   or the standard page-number fields, plus generation timestamp.

Register the template as `StaySphere_Invoice.rtf`, set output formats PDF/HTML, and test with
`P_BILL_ID` = an invoice id from `BILLS`.

### 4.3 Bursting (optional)

Use a bursting definition over `BILL_NUMBER` to deliver each guest their own invoice by email after
check-out.

---

## 5. ESS – scheduled guest invoice job

**Fusion:** Navigator → Scheduled Processes → Schedule New Process:

1. Process: the BI Publisher report `StaySphere_Invoice` (or the custom ESS job that calls it).
2. Parameters: `P_BILL_ID` from the invoice table, or a date range parameter if you extend the data model
   to burst all invoices generated yesterday.
3. Schedule: daily at 02:00 Asia/Kolkata; notify the front-office manager on failure.
4. Output: PDF to the content server / email distribution list.

**EBS:** define a concurrent program of type `BI Publisher` with the same template and a PL/SQL wrapper
that selects the bill ids, then schedule it with `Submit Request` → recurrence.

**Database-side alternative** (already available in this repository): create a `DBMS_SCHEDULER` job that
calls `GENERATE_BILL` for checked-out bookings lacking an invoice and writes an audit row; deliver the
report through BI Publisher/ESS afterwards.

### 5.1 ESS verification checklist

1. Run once manually with a known `P_BILL_ID`; confirm the PDF matches the React invoice data.
2. Schedule daily; confirm the next run time and the output location.
3. Confirm failure notification reaches the administrator.
4. Confirm the job cannot be run by non-manager roles (function security).

---

## 6. What is implemented vs documented

| Item | State |
| --- | --- |
| Database procedures/functions/triggers used by Forms | **Implemented** in `database/` (not executed on Oracle here) |
| React application screens | **Implemented and buildable** |
| Oracle Forms `.fmb` files | **Not implemented** — no Forms environment; this guide specifies them |
| Oracle Reports `.rdf` files | **Not implemented** — this guide specifies queries, layout and parameters |
| EBS/Fusion responsibilities, functions, data roles | **Documented only** — configuration steps and security matrix above |
| BI Publisher data model + RTF template | **Documented only** — full SQL and template outline above |
| ESS scheduled job | **Documented only** — configuration steps above |
| React/PDF invoices | **Implemented** as browser output, explicitly not Oracle Reports/BI Publisher |
