# StaySphere architecture

## 1. System context

```
┌────────────────────┐      HTTPS/JSON + JWT      ┌─────────────────────────┐      JDBC       ┌────────────────────┐
│  React SPA (Vite)  │ ─────────────────────────► │  Spring Boot REST API   │ ──────────────► │  Oracle 19c        │
│  MUI + Recharts    │ ◄───────────────────────── │  services + JPA         │ ◄────────────── │  tables + PL/SQL   │
└────────────────────┘        /api/**             └─────────────────────────┘                 └────────────────────┘
        │                     Axios client                   │
        └── JWT access + refresh tokens in localStorage       └── Actuator health, audit log
```

- One deployable backend, one SPA. No server-side rendering.
- The SPA never talks to Oracle directly and never receives database credentials.
- The optional PL/SQL path is invoked from the backend (`BookingPlsqlGateway`), not from the browser.

## 2. Backend layers

| Package | Responsibility |
| --- | --- |
| `controller` | HTTP mapping, validation (`@Valid`), status codes. No business rules. |
| `service` | Transactions, business rules, authorization-sensitive checks, audit logging. |
| `repository` | Spring Data JPA repositories; a few JPQL queries for overlap, locks and dashboards. |
| `entity` | 20 JPA entities mapped to the 21 Oracle tables (`USER_ROLES` is a join table). |
| `dto` | Immutable request/response records; entities are never serialized directly. |
| `mapper` | Entity → DTO conversion (no Lombok-generated JSON leakage). |
| `security` | JWT filter/util, `CustomUserDetailsService`, `CurrentUser`, BCrypt encoder. |
| `config` | `SecurityConfig`, CORS, `RoleInitializer`, `DataSeeder` (dev profile). |
| `exception` | `GlobalExceptionHandler` maps exceptions to safe JSON errors. |

### Request flow (example: create booking)

1. `POST /api/bookings` → `JwtAuthenticationFilter` validates the bearer token and populates the
   `SecurityContext`.
2. `SecurityConfig` requires `ADMIN` or `RECEPTION` for `/api/bookings/**`.
3. `BookingController` validates the request body (`guestId`, `roomId`, dates, occupancy).
4. `BookingService.create` runs in one transaction:
   - validates dates (future, ≤ 60 nights, checkout after check-in),
   - loads the guest, rejects deactivated guests,
   - locks the room row with `findByIdForUpdate` (`SELECT … FOR UPDATE`),
   - re-runs the overlap query under the lock,
   - prices the stay with `TariffService`,
   - inserts the booking with snapshot tariff columns,
   - writes the audit row.
5. The response is a `BookingResponse` DTO; no entity or password data is exposed.

### Concurrency strategy

The lock is the concurrency control, not the frontend availability call:

```
BEGIN
  SELECT * FROM rooms WHERE room_id = :id FOR UPDATE;   -- serialises attempts per room
  SELECT COUNT(*) FROM bookings                          -- overlap check under the lock
   WHERE room_id = :id AND status IN ('PENDING','CONFIRMED','CHECKED_IN')
     AND check_in_date < :requested_out
     AND check_out_date > :requested_in;
  INSERT INTO bookings ...;                              -- only one transaction reaches here
COMMIT;
```

The integration test `BookingApiIntegrationTest` fires four simultaneous HTTP bookings for the same room
and asserts exactly one `201` and three `409`s.

## 3. Frontend architecture

```
main.jsx  →  ThemeProvider (theme.js) + CssBaseline + ToastProvider
App.jsx   →  BrowserRouter + AuthProvider
AppRoutes →  /login  |  role-prefixed protected routes  |  /profile
             └── ProtectedRoute (token + role check) → AppLayout (Sidebar + Topbar + Outlet)
```

- `services/api.js` is the single Axios instance: attaches the access token, retries once through
  `/auth/refresh` on 401, clears the session on refresh failure, and normalises error messages.
- `hooks/useApi.js` provides loading/error/data/reload for every screen; `useDebounce` drives search.
- Domain services (`bookingService`, `billingService`, …) wrap endpoints; components never call Axios
  directly.
- Tables, dialogs, filters, stat cards and charts are reused across all modules.
- The booking calendar is a custom month grid (no calendar dependency), fed by `/bookings/calendar`.
- PDFs are produced in the browser with jsPDF + autotable (`utils/pdf.js`). They are React-generated
  documents, not Oracle Reports output.

## 4. Security model

| Control | Implementation |
| --- | --- |
| Password storage | BCrypt (`BCryptPasswordEncoder`, cost 10); hashes never returned |
| Session | Stateless JWT (HS384) access token + refresh token, both signed server-side |
| Token validation | `JwtAuthenticationFilter` verifies signature, expiry and token type |
| Authorization | Path rules in `SecurityConfig` + method rules (`@PreAuthorize`) for approvals |
| Role model | `ROLES`, `USER_ROLES`, `UserDetails` authorities `ROLE_ADMIN` etc. |
| Account lifecycle | `active` flag checked at login and token use; admin can deactivate, which revokes access |
| Input validation | Bean Validation on every request DTO; JPA parameters prevent SQL injection |
| CORS | Explicit origin list from `cors.allowed-origins`; credentials allowed, wildcard not used |
| Error hygiene | `server.error.include-message=never`; handler returns safe messages only |
| Audit | `AuditService` writes actor, action, entity and details; DB triggers cover direct SQL |
| Secrets | Environment variables only (`.env.example` documents names, no values committed) |

Frontend route guards (`ProtectedRoute`) improve UX; the backend independently rejects unauthorized calls.

## 5. Java vs PL/SQL ownership

Duplicate business logic is the main risk in a hybrid design. Each operation has exactly one owner for a
given deployment:

| Operation | Default owner (profile `oracle` / `dev`) | Oracle-native alternative | Notes |
| --- | --- | --- | --- |
| Create booking + overlap check | `BookingService` (Java, row lock) | `BOOK_ROOM` | Enable with `staysphere.booking.plsql-enabled=true`; never both |
| Seasonal pricing | `TariffService` | `CALCULATE_SEASONAL_TARIFF` | Same `SEASONAL_TARIFFS` configuration |
| Check-in / check-out | `CheckInOutService` | `CHECK_IN_GUEST` / `CHECK_OUT_GUEST` | Java path is used by the REST API |
| Invoice generation | `BillingService` | `GENERATE_BILL` | One bill per booking in both paths |
| Stock movements + ledger | `InventoryService` | `UPDATE_AMENITY_STOCK` | Optional trigger only for pure-SQL deployments |
| Purchase order workflow | `PurchaseOrderService` | `CREATE_/APPROVE_/RECEIVE_PURCHASE_ORDER` | Approval always requires an ADMIN |
| Housekeeping assignment | `HousekeepingService` | `ASSIGN_HOUSEKEEPING_TASK` | Room readiness rules identical |
| Audit trail | `AuditService` | triggers on bookings / POs / users | Trigger user is recorded as `DB_TRIGGER` |

The PL/SQL scripts are complete and documented but could not be executed on this machine (no Oracle
instance); see `docs/testing/README.md`.

## 6. Design decisions

| Decision | Rationale |
| --- | --- |
| Oracle remains the default profile; H2 `dev` is a demonstration fallback | Requirement: never replace Oracle. H2 lets reviewers run the app without an Oracle install. |
| Source level 17 in `pom.xml` | The build machine has JDK 17.0.12; code uses no Java-21-only syntax and compiles on 21 by changing one property. |
| Sequence-based IDs (`@SequenceGenerator`, `seq_*`) | Works identically on Oracle and H2-Oracle mode; no identity/trigger dependency. |
| Pessimistic room lock instead of optimistic retry | Deterministic rejection of the second concurrent booking, simpler error semantics (409). |
| Tariff snapshot columns on `BOOKINGS` | Historical prices must never change when seasons or base tariffs are edited. |
| Custom calendar grid | Avoids a heavy calendar dependency and matches the design; the API still returns ISO dates. |
| jsPDF for invoices/reports | No server-side report engine needed; clearly documented as browser output. |
| Soft-delete guests (`active=0`) | Billing and audit history reference guests, so hard deletion is unsafe. |
| Append-only inventory ledger and audit log | Traceability; stock balances are recomputed from the amenity row and reconciled by ledger. |

## 7. Deployment notes

- Build: `mvn -B clean package` (Spring Boot jar), `npm run build` (static `dist/`).
- Serve the SPA from any static host and the jar behind a reverse proxy at `/api`, or copy `dist/` behind
  the same origin and set `VITE_API_BASE_URL=/api`.
- Required environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`,
  `CORS_ALLOWED_ORIGINS`.
- Run `database/run_all.sql` once per environment before first start (`ddl-auto=none`).
- Health checks: `/api/health`, `/actuator/health`.
- The `dev` profile must never be enabled in production (in-memory database, seeded demo data).
