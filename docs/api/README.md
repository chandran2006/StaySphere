# StaySphere REST API

- Base URL: `http://localhost:8080/api`
- Content type: `application/json`
- Authentication: `Authorization: Bearer <access token>` on every endpoint except `/auth/login`,
  `/auth/refresh` and `/health`.
- Machine-readable description: [`openapi.yaml`](openapi.yaml) (import into Postman or Swagger Editor).

## 1. Authentication

### POST /auth/login

```json
{ "username": "admin", "password": "StaySphere@123" }
```

`200 OK`

```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "refreshToken": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "id": 1,
    "username": "admin",
    "email": "admin@staysphere.local",
    "fullName": "Arjun Menon",
    "phone": "9845001001",
    "active": true,
    "roles": ["ADMIN"],
    "lastLoginAt": "2026-12-02T22:20:04",
    "createdAt": "2026-12-02T21:46:04"
  }
}
```

`401` invalid credentials. Password hashes are never present in any response.

| Method | Path | Body | Result |
| --- | --- | --- | --- |
| POST | `/auth/refresh` | `{ "refreshToken": "…" }` | new token pair |
| POST | `/auth/logout` | — | `{ "message": "Signed out" }`, audit row |
| GET | `/auth/me` | — | current `UserResponse` |
| PUT | `/auth/password` | `{ "currentPassword", "newPassword" }` | `{ "message": "Password updated" }` |
| POST | `/auth/register` | `{ username, email, password, fullName, phone?, role }` | `201` user (ADMIN only) |

## 2. Conventions

### Pagination

`?page=0&size=10&sort=checkInDate,desc` → 

```json
{ "content": [], "page": 0, "size": 10, "totalElements": 0, "totalPages": 0, "last": true }
```

### Errors

```json
{
  "timestamp": "2026-12-02T22:34:16",
  "status": 409,
  "error": "Conflict",
  "message": "Room 601 is already booked for the selected dates"
}
```

Validation failures add `fieldErrors`:

```json
{ "status": 400, "error": "Bad Request", "message": "Validation failed",
  "fieldErrors": { "guestId": "Guest is required" } }
```

| Status | Meaning in StaySphere |
| --- | --- |
| 400 | business rule violation / validation |
| 401 | missing, expired or invalid token; bad credentials |
| 403 | authenticated but role not permitted |
| 404 | unknown id |
| 409 | overlap, duplicate invoice, already checked in, invalid PO state |
| 500 | unexpected error (details logged server-side only) |

## 3. Endpoint reference

### Dashboards

`GET /dashboard/admin|reception|housekeeping|purchase` → role-specific aggregate object
(`AdminDashboard` includes room counts, revenue, trends, recent bookings, low stock and pending orders).
Access: ADMIN for `/admin`; ADMIN + matching role for the others.

### Guests (`ADMIN`, `RECEPTION`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/guests?search=&active=&page=&size=` | search name/email/phone/ID proof |
| GET | `/guests/{id}` | single guest |
| GET | `/guests/{id}/profile` | guest + `totalStays`, `activeBookings`, `totalSpending` |
| GET | `/guests/{id}/bookings`, `/guests/{id}/bills` | history |
| POST | `/guests` | `{ firstName, lastName, email, phone, address?, idProofType?, idProofNumber? }` → 201 |
| PUT | `/guests/{id}` | same body; duplicate email → 409 |
| DELETE | `/guests/{id}` | soft deactivate (`active = 0`) → `204 No Content` |

### Rooms (read: ADMIN, RECEPTION, HOUSEKEEPING; create/update: ADMIN; status: ADMIN or HOUSEKEEPING)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/rooms?status=&roomTypeId=&floor=&search=&page=&size=` | board data |
| GET | `/rooms/{id}` | details |
| POST / PUT | `/rooms`, `/rooms/{id}` | `{ roomNumber, roomTypeId, floorNumber, maxCapacity, tariff, status?, notes? }` — ADMIN only (`403` otherwise) |
| PATCH | `/rooms/{id}/status` | `{ "status": "CLEANING" }` — ADMIN or HOUSEKEEPING |
| GET | `/rooms/availability?checkIn=2026-12-10&checkOut=2026-12-12&roomTypeId=` | `{ checkIn, checkOut, totalAvailable, rooms[] }` |
| GET | `/rooms/types`, `/rooms/summary` | room type list, status counts |

### Bookings (`ADMIN`, `RECEPTION`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/bookings?status=&guestId=&roomId=&from=&to=&search=&page=&size=&sort=` | reservations |
| GET | `/bookings/{id}` | detail incl. `checkedIn`, `billed` |
| GET | `/bookings/calendar?from=&to=` | stays overlapping the month |
| GET | `/bookings/quote?roomId=&checkIn=&checkOut=` | season, multiplier, nightly, total |
| POST | `/bookings` | `{ guestId, roomId, checkInDate, checkOutDate, adults, children?, specialRequests? }` → 201; overlap → 409 |
| PUT | `/bookings/{id}` | `{ roomId?, checkInDate, checkOutDate, adults, children?, specialRequests? }` |
| POST | `/bookings/{id}/cancel` | `{ "reason": "Guest travel change" }` |

### Front desk (`ADMIN`, `RECEPTION`)

| Method | Path | Body |
| --- | --- | --- |
| POST | `/check-ins` | `{ "bookingId": 12, "idVerified": true, "notes": "ID checked" }` → 201 |
| GET | `/check-ins?status=&page=&size=` | arrivals log |
| POST | `/check-outs` | `{ "bookingId": 12, "method": "CASH", "amount": 1500, "discount": 0, "foodCharges": 0, "additionalServices": 0, "referenceNo": null }` → `{ checkIn, bill, payment, housekeepingTask }` |
| GET | `/check-outs` | completed departures |

### Billing (`ADMIN`, `RECEPTION`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/bills?search=&status=&page=&size=` | invoice register |
| GET | `/bills/{id}` | header + lines |
| POST | `/bills` | `{ bookingId, foodCharges?, additionalServices?, discount?, notes? }` → 201; duplicate → 409 |
| GET | `/bills/{id}/invoice` | `{ invoiceNumber, hotelName, hotelAddress, hotelGstin, bill, payments, generatedAt }` |
| GET | `/bills/{id}/payments` | payment history |
| POST | `/bills/{id}/payments` | `{ amount, method: CASH\|CARD\|UPI\|BANK_TRANSFER, referenceNo?, notes? }` |

### Housekeeping (`ADMIN`, `HOUSEKEEPING`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/housekeeping/tasks?status=&priority=&mineOnly=&page=&size=` | task board |
| GET | `/housekeeping/tasks/{id}` | detail |
| POST | `/housekeeping/tasks` | `{ roomId, staffId?, taskDescription, priority?, dueDate?, notes? }` |
| PUT | `/housekeeping/tasks/{id}` | reassign / edit / status |
| POST | `/housekeeping/tasks/{id}/start` | PENDING/ASSIGNED → IN_PROGRESS |
| POST | `/housekeeping/tasks/{id}/complete` | `{ "notes": "Cleaned" }`; returns room to AVAILABLE when no other open task/issue |
| GET | `/housekeeping/staff` | housekeeping employees for assignment |
| GET | `/housekeeping/rooms-awaiting-cleaning` | rooms not sellable yet |
| GET | `/housekeeping/maintenance?status=` | maintenance list |
| POST | `/housekeeping/maintenance` | `{ roomId, issueDescription, priority?, takeRoomOutOfService? }` |
| PUT | `/housekeeping/maintenance/{id}` | `{ status, resolutionNotes? }` |

### Inventory (`ADMIN`, `PURCHASE`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/amenities?search=&lowStock=true&active=true&page=&size=&sort=` | stock list with `lowStock`, `outOfStock`, `stockValue` |
| GET | `/amenities/low-stock` | alert list |
| GET | `/amenities/{id}` | single item |
| POST | `/amenities` | `{ amenityName, unit, stockQuantity, reorderLevel, unitCost }` |
| PUT | `/amenities/{id}` | update master data (stock changes go through movements) |
| POST | `/inventory/stock-in` | `{ amenityId, quantity, unitCost?, notes? }` → 201 |
| POST | `/inventory/stock-out` | same body; insufficient stock → 400 |
| GET | `/inventory/transactions?amenityId=&page=&size=` | ledger |

### Vendors (`ADMIN`, `PURCHASE`)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/vendors?search=&page=&size=` | directory |
| GET | `/vendors/active` | for purchase order forms |
| GET | `/vendors/{id}` | detail |
| POST / PUT | `/vendors`, `/vendors/{id}` | `{ vendorName, contactPerson, phone, email?, address? }` |
| PATCH | `/vendors/{id}/status` | `{ "status": "ACTIVE" \| "INACTIVE" }` |
| GET | `/vendors/{id}/purchase-orders` | purchase history |

### Purchase orders (`ADMIN`, `PURCHASE`; approve = ADMIN)

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/purchase-orders?status=&vendorId=&search=&page=&size=` | orders with lines and pending quantities |
| GET | `/purchase-orders/{id}` | detail |
| POST | `/purchase-orders` | `{ vendorId, expectedDeliveryDate?, notes?, submit, lines:[{amenityId, quantity, unitPrice}] }` |
| POST | `/{id}/submit` | DRAFT → PENDING_APPROVAL |
| POST | `/{id}/approve` | PENDING_APPROVAL → APPROVED (ADMIN only, 403 otherwise) |
| POST | `/{id}/order` | APPROVED → ORDERED |
| POST | `/{id}/receive` | `{ lines:[{lineId, receivedQuantity}], notes? }`; increases stock once, sets PARTIALLY_RECEIVED or RECEIVED |
| POST | `/{id}/cancel` | DRAFT/PENDING_APPROVAL → CANCELLED |

### Reports (`ADMIN`)

| Path | Query | Returns |
| --- | --- | --- |
| `/reports/occupancy` | `from`, `to` | totals, percentage, per-type rows |
| `/reports/revenue` | `from`, `to` | collected/billed/tax/outstanding, daily series, by room type, by method |
| `/reports/bookings` | `from`, `to` | counts, value, booking list, status distribution |
| `/reports/inventory` | — | stock value, low/out counts, amenities, recent movements |
| `/reports/housekeeping` | `from`, `to` | tasks totals, status mix, staff completion |
| `/reports/vendors` | — | vendor-wise ordered and received value |

### Staff, users, audit (`ADMIN`)

| Method | Path | Notes |
| --- | --- | --- |
| GET/POST | `/staff`, `PUT /staff/{id}` | staff records |
| GET | `/users?search=&page=&size=` | accounts with roles, never hashes |
| PATCH | `/users/{id}/status` | `{ "active": false }` |
| GET | `/audit-logs?search=&action=&from=&to=&page=&size=` | audit trail |

## 4. cURL examples

```bash
# Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"StaySphere@123"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')

# Availability
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/rooms/availability?checkIn=2026-12-20&checkOut=2026-12-22"

# Create booking
curl -s -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"guestId":1,"roomId":1,"checkInDate":"2026-12-20","checkOutDate":"2026-12-22","adults":2,"children":0}'

# Overlapping booking -> 409
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"guestId":2,"roomId":1,"checkInDate":"2026-12-21","checkOutDate":"2026-12-23","adults":2}'

# Report
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/reports/revenue?from=2026-11-01&to=2026-12-31"
```

## 5. Security notes

- Tokens and refresh tokens are stored in `localStorage` by the SPA (`ss_token`, `ss_refresh`, `ss_user`);
  the Axios interceptor attaches the bearer token and refreshes once on 401.
- The API rejects deactivated accounts and invalid/expired tokens with JSON 401; access-denied is JSON 403.
- CORS allows only the configured origins.
- Card numbers, CVV and UPI PINs must never be sent; the API stores only method, amount and a reference.
