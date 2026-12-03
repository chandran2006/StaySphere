# StaySphere user manual

Audience: hotel staff using the React web application. Sign in at `/login` with your hotel account.
Menus and screens are role-specific.

---

## 1. Signing in and general layout

1. Open the application URL (default <http://localhost:5173>).
2. Enter username and password. The account must be active; ask an administrator if it is not.
3. After sign-in you land on the dashboard for your primary role.

Every screen shares:

- **Sidebar** – modules grouped by function; collapse on mobile via the menu button.
- **Top bar** – breadcrumb, notification bell, profile menu (My profile, Sign out).
- **Page header** – title, description and the primary action for that screen.
- **Toasts** – green success / red failure messages after every action. A failure is never shown as success.

Sessions expire after the configured token lifetime; the app refreshes automatically once. If refresh
fails you are returned to the sign-in screen.

---

## 2. Administrator

### 2.1 Dashboard

The landing page shows 120-room occupancy, today's check-ins/check-outs, today's and monthly revenue,
outstanding balances, pending housekeeping, low stock, maintenance rooms, five charts and operational
lists (recent bookings, arrivals, departures, payments, alerts, pending purchase orders). Every number is
fetched from the API.

### 2.2 Front office

- **Bookings** – filter by status, search reference/guest/room, open details, modify dates, cancel with a
  reason, check in/out. New booking searches real availability, previews the seasonal quote and lets you
  pick a specific free room.
- **Booking calendar** – month grid of all stays; click any booking for details.
- **Check-in / check-out** – arrival queue, in-house list, departures and recent check-outs.
- **Guests** – register, edit, deactivate; the profile drawer shows stays, spending, bookings and invoices.
- **Billing** – invoice register; open the printable invoice, record payments, or generate an invoice for
  an in-house guest.
- **Rooms** – grid or table, filters by status/type/floor, add/edit rooms, change status, check availability
  for dates.

### 2.3 Housekeeping

- **Cleaning tasks** – create, assign, start and complete tasks; filter by status, priority or "only my tasks".
- **Maintenance** – update or resolve issues. Resolving a repaired room queues cleaning before it is sellable.

### 2.4 Procurement

- **Amenities** – stock levels, low-stock filter, stock-in/stock-out with notes, movement ledger per item.
- **Stock ledger** – every movement, filterable by amenity.
- **Vendors** – add/edit, activate/deactivate, purchase history.
- **Purchase orders** – create with multiple lines, submit, approve, mark ordered, receive full or partial
  quantities.

### 2.5 Administration

- **Staff** – employee records and departments.
- **User accounts** – create accounts with a role, activate/deactivate. Your own account cannot deactivate itself.
- **Audit trail** – filter by action, date or free text.
- **Reports** – revenue, occupancy, bookings, housekeeping, inventory and vendor reports with CSV, PDF and
  print.

### 2.6 Purchase order approval

Only ADMIN sees the **Approve** action. Approving commits hotel funds; receiving stock is a separate step
performed when goods arrive.

---

## 3. Reception

1. **Register the guest** (Guests → Register guest) before taking a booking. Email must be unique.
2. **Create the booking** (Bookings → New booking):
   - choose the guest, dates and occupancy,
   - press **Check availability**; the server returns only rooms with no overlapping active booking,
   - optionally filter by room type, select a room, review the seasonal quote,
   - confirm. A conflict message means someone else took the room — pick another.
3. **Arrival day** – Front desk → Arrivals → **Check in**. Tick the identity-verification checkbox. The room
   becomes OCCUPIED and a check-in record is created.
4. **Departure** – Front desk → Departures or In house → **Check out**:
   - add food/additional charges and any discount,
   - record the amount collected and method (cash/card/UPI/bank transfer); reference is optional,
   - confirm. The invoice is generated, the room becomes CLEANING and a cleaning task is queued.
5. **Billing** – any time: Billing → **Invoice** to view/print/download the guest invoice; **Pay** to record
   an additional settlement (for example an advance or balance).
6. **Room board** – see live status; availability search for future dates.

Reception cannot approve purchase orders, manage users, or see the audit trail.

---

## 4. Housekeeping

1. The dashboard lists your assigned and unassigned cleaning tasks, room readiness and maintenance issues.
2. **Start** a task when you begin cleaning (IN_PROGRESS).
3. **Complete** it when the room is clean. If no other cleaning task or maintenance issue remains, the room
   returns to AVAILABLE and can be sold again.
4. **Report issue** for anything needing repair; choose priority and whether to block the room.
5. **Room status** shows the current board. Use the room dialog to move a room to CLEANING or MAINTENANCE
   when needed.

Rules:

- A room is never made available just by changing its status while a cleaning task is open.
- Maintenance keeps a room out of sale until resolved; a repaired room is cleaned before sale.

---

## 5. Purchase and inventory

1. **Amenities** – watch the low-stock filter and reorder alerts. Record daily issues with **Out** and
   deliveries from local purchases with **In**; stock cannot go negative.
2. **Stock ledger** – audit every movement with balance-after and reference.
3. **Vendors** – keep contact details current; inactive vendors cannot receive new orders.
4. **Purchase orders**:
   - New purchase order → choose vendor, expected delivery, add lines (amenity, quantity, unit price),
   - leave **Submit for approval** ticked to send it to the administrator, or save as DRAFT,
   - once APPROVED, mark it **Ordered** when sent to the vendor,
   - on delivery open **Receive** and enter the quantities actually received; stock increases only for those
     quantities. Repeating the receipt cannot add stock twice.
5. Purchase staff cannot approve orders — that is an administrator action.

---

## 6. Reports

Reports → choose a tab (Revenue, Occupancy, Bookings, Housekeeping, Inventory, Vendors), set the date range
where applicable, then export **CSV** or **PDF**, or **Print**. The PDF is produced by the browser and shows
the hotel header, generation timestamp and page numbers. It is not an Oracle Reports/BI Publisher document.

---

## 7. Profile and password

Top-right avatar → **My profile**: account details, roles, last sign-in, and a change-password form
(current password, new password, confirmation). Minimum 8 characters.

---

## 8. Common messages and what to do

| Message | Meaning | Action |
| --- | --- | --- |
| "Room 601 is already booked for the selected dates" | Overlap detected by the server | Choose another room or dates |
| "This booking is already checked in" | Duplicate check-in attempt | Open the in-house list instead |
| "Only confirmed bookings can be checked in" | Booking cancelled/checked out/pending | Review the booking status |
| "Guest identity must be verified before check-in" | Checkbox not ticked | Verify photo ID and tick it |
| "An invoice already exists for this booking" | Duplicate invoice attempt | Open the existing invoice in Billing |
| "Stock cannot become negative …" | Stock-out exceeds balance | Receive stock or reduce the quantity |
| "Purchase order is not in a state that allows this action" | Wrong workflow step | Approve/order before receiving |
| "Access denied: your role does not permit this action" | RBAC | Ask an administrator for the right role |
| "Authentication required or token expired" | Session ended | Sign in again |

---

## 9. Development demo accounts

Available only in the sample data / dev seeder, password `StaySphere@123`:
`admin`, `reception`, `housekeeping`, `purchase`. Never use these in production.
