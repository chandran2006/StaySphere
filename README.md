# StaySphere

**Hotel Booking, Housekeeping & Purchase Management System** for a 120-room hotel in Ooty, The Nilgiris.

StaySphere replaces spreadsheets and paper registers with one platform: reservations with double-booking
protection, seasonal tariffs, check-in/check-out, GST invoices, housekeeping and maintenance, amenity stock,
vendors, purchase orders, four role dashboards, reports and an audit trail.

---

## 1. Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19, Vite, Material UI, Tailwind CSS v4, React Router, Recharts, React Hook Form + Zod, Axios, jsPDF |
| Backend | Java (source level 17, Java 21 compatible), Spring Boot 3.3, Spring Web, Spring Data JPA/Hibernate, Spring Security, JWT (jjwt), Bean Validation, Lombok, Actuator |
| Database | Oracle Database 19c (primary), Oracle SQL + PL/SQL: sequences, procedures, functions, triggers, views, indexes |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 in Oracle compatibility mode (development/test only) |
| Tooling | Maven, npm, VS Code / IntelliJ, Oracle SQL Developer, Postman |

> **Oracle is the application database.** The `dev` Spring profile uses H2 in Oracle mode purely so the
> system can be demonstrated and integration-tested on a machine without Oracle. It is documented as a
> demonstration fallback, never as a replacement. See `docs/architecture/README.md`.

---

## 2. Project structure

```
StaySphere/
├── frontend/                 React + Vite single-page application
│   ├── src/components/       common, layout, dashboard, forms, tables, charts, billing
│   ├── src/pages/            auth, admin, reception, housekeeping, purchase, bookings,
│   │                         guests, rooms, billing, staff, inventory, vendors,
│   │                         reports, profile
│   ├── src/routes/           route table and navigation config
│   ├── src/services/         one Axios module per API area
│   ├── src/context/          AuthContext (JWT session), ToastContext
│   ├── src/hooks/            useApi, useDebounce
│   ├── src/theme.js          navy / gold hotel design tokens
│   └── .env.example
├── backend/                  Spring Boot REST API
│   ├── src/main/java/com/staysphere/
│   │   ├── config/           security, CORS, data seeder, role initializer
│   │   ├── controller/       17 REST controllers
│   │   ├── dto/  mapper/     request/response records and mappers
│   │   ├── entity/           20 JPA entities
│   │   ├── enums/  exception/  repository/  security/  service/  util/
│   ├── src/main/resources/   application.properties + demo / dev / production profiles
│   ├── src/test/java/        JUnit/Mockito integration and unit tests
│   ├── .env.example
│   └── pom.xml
├── database/
│   ├── schema/               21 tables, constraints, comments
│   ├── sequences/            one sequence per surrogate key
│   ├── procedures/           package with exceptions + 9 procedures
│   ├── functions/            4 functions
│   ├── triggers/             audit, timestamps, stock guard (+ optional ledger)
│   ├── views/                6 reporting views
│   ├── indexes/              availability, reporting and ledger indexes
│   ├── sample-data/          120 rooms, 20 guests, 10 staff, 5 vendors, invoices, POs
│   ├── reports/              12 required SQL reports + double-booking audit
│   └── run_all.sql           SQL*Plus install script
├── docs/
│   ├── architecture/         system design, ownership matrix, security model
│   ├── database/             schema guide, ER diagram, integrity rules
│   ├── api/                  REST reference and OpenAPI description
│   ├── user-manual/          role-by-role operating guide
│   ├── oracle-requirements/  Oracle Forms / Reports / EBS-Fusion / BI Publisher / ESS guide
│   └── testing/              test strategy, cases, expected vs actual results
└── README.md
```

---

## 3. Quick start

### 3.1 Prerequisites

- JDK 17 or newer (built and tested with JDK 17.0.12; `pom.xml` targets 17 and compiles on 21)
- Node.js 20+ and npm
- Oracle Database 19c (XE or full) — required for the primary configuration
- Optional: Oracle SQL Developer, Postman

### 3.2 Database (Oracle, primary)

```sql
-- As SYSDBA
CREATE USER staysphere_user IDENTIFIED BY "ChooseAStrongPassword";
GRANT CONNECT, RESOURCE, CREATE VIEW, CREATE SEQUENCE, CREATE TRIGGER, CREATE PROCEDURE TO staysphere_user;
ALTER USER staysphere_user QUOTA UNLIMITED ON USERS;
```

Then, as `staysphere_user`, run the installer with SQL*Plus (or execute the files in this order):

```bash
sqlplus staysphere_user/password@localhost:1521/XEPDB1
SQL> @database/run_all.sql
```

`run_all.sql` runs: sequences → schema → indexes → views → functions → error package → procedures →
triggers → sample data. Reporting queries in `database/reports/01_queries.sql` use bind variables and are
run individually.

Verify:

```sql
SELECT COUNT(*) FROM rooms;         -- 120
SELECT status, COUNT(*) FROM rooms GROUP BY status;
SELECT COUNT(*) FROM guests;        -- 20
```

### 3.3 Backend

```bash
cd backend
cp .env.example .env          # fill in DB_URL / DB_USERNAME / DB_PASSWORD / JWT_SECRET
# export the variables in your shell, or pass them with -D / IDE run configuration
mvn spring-boot:run           # or ./mvnw spring-boot:run (Maven wrapper included)
```

Default configuration (`application.properties`) expects:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:oracle:thin:@localhost:1521/XEPDB1` | Oracle JDBC URL |
| `DB_USERNAME` | `staysphere_user` | database user |
| `DB_PASSWORD` | *(empty — must be supplied)* | database password |
| `JWT_SECRET` | development placeholder | HS384 signing key, 32+ characters |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | allowed frontend origins |
| `BOOKING_PLSQL_ENABLED` | `false` | route bookings through `BOOK_ROOM` |

API base: `http://localhost:8080/api` · health: `GET /api/health` · Actuator: `GET /actuator/health`.

#### Spring profiles

| Profile | Database | Purpose |
| --- | --- | --- |
| `demo` (**default**) | none — no DataSource, JPA or repositories | Runs with in-memory demo services. Used on Render. |
| `dev` | H2 in Oracle compatibility mode (`create-drop`) | Local demos and the integration tests. |
| `production` | Oracle Database 19c via `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` | Real deployment. |

`demo` is the default profile, so a host that does not set `SPRING_PROFILES_ACTIVE` can never try to open
an Oracle connection and crash at startup. Production must opt in explicitly.

```bash
cd backend
# no database at all (demo services, demo accounts)
mvn spring-boot:run -Dspring-boot.run.profiles=demo
# H2 demo data (120 rooms, seeded users, reset on restart)
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# Oracle Database 19c
SPRING_PROFILES_ACTIVE=production mvn spring-boot:run
```

In `demo` mode the JPA-backed services, `RoleInitializer` and `DataSeeder` are not created at all; the
`com.staysphere.demo` package provides database-free replacements that all four dashboards share.
The `dev` profile runs H2 and exists so the project can be shown and tested where Oracle is unavailable;
it is not production configuration and its data disappears on restart.

### 3.4 Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies `/api` to `http://localhost:8080`, so the default
`VITE_API_BASE_URL=/api` needs no CORS changes. Build with `npm run build`; lint with `npm run lint`.

### 3.5 Development accounts

Sample users created by `database/sample-data/01_sample_data.sql` and the dev seeder. Passwords are BCrypt
hashes — these are demo credentials only, never production accounts.

| Username | Role | Password |
| --- | --- | --- |
| `admin` | ADMIN | `StaySphere@123` |
| `reception` | RECEPTION | `StaySphere@123` |
| `housekeeping` | HOUSEKEEPING | `StaySphere@123` |
| `purchase` | PURCHASE | `StaySphere@123` |

---

## 4. Roles and access

| Capability | ADMIN | RECEPTION | HOUSEKEEPING | PURCHASE |
| --- | :-: | :-: | :-: | :-: |
| Admin dashboard, users, staff, audit, reports | ✅ | — | — | — |
| Guests, bookings, calendar, check-in/out, billing | ✅ | ✅ | — | — |
| Room board and status changes | ✅ | view | ✅ | — |
| Housekeeping tasks, maintenance | ✅ | — | ✅ | — |
| Amenities, stock, vendors, purchase orders | ✅ | — | — | ✅ |
| Approve purchase orders | ✅ | — | — | — |

Authorization is enforced by Spring Security on every API path **and** by method-level checks
(`POST /purchase-orders/{id}/approve` requires `ROLE_ADMIN`). Frontend route guards are a convenience,
never the control.

---

## 5. Core business rules

- **Exactly 120 rooms** in four types: Standard 60 (floors 1–3), Deluxe 36 (floor 4 + 16 on floor 5),
  Premium 18 (4 on floor 5 + 14 on floor 6), Suite 6 (floor 6). Room numbers `101`–`120`, `201`–`220`, …
  `601`–`620`.
- **No double booking.** A room cannot have two active bookings whose ranges overlap:
  `existing_check_in < requested_check_out AND existing_check_out > requested_in`.
  The Java path locks the room row (`SELECT … FOR UPDATE`), re-checks overlap and inserts in one
  transaction; the optional PL/SQL `BOOK_ROOM` does the same and raises `E_ROOM_NOT_AVAILABLE` (ORA-20001).
- **Seasonal tariffs** are configuration rows (`SEASONAL_TARIFFS`): Festival 1.75 (20 Dec–5 Jan),
  Winter 1.20 (15 Nov–28 Feb), Summer 1.50 (1 Apr–30 Jun), Normal 1.00. Each night of a stay is priced on
  its own date and the booking stores a nightly-tariff snapshot, so later tariff edits never change
  historical invoices.
- **Billing:** room charges + food + additional services − discount, plus 12% GST (`staysphere.tax-rate`),
  validated on the server. One invoice per booking (unique constraint).
- **Housekeeping:** check-out sets the room to `CLEANING` and queues a cleaning task. Completing the last
  open cleaning task — with no open maintenance request — is what returns a room to `AVAILABLE`.
- **Inventory:** stock can never go negative (service check, CHECK constraint, trigger). Every movement is
  an append-only ledger row. Purchase orders increase stock only when goods are received, and receiving is
  idempotent.
- **Audit:** logins, bookings, billing, inventory and approvals are written to `AUDIT_LOGS` by the service
  layer, with database triggers covering direct SQL changes.

Ownership of each operation (Java vs PL/SQL) is documented in `docs/architecture/README.md` and
`docs/database/README.md`.

---

## 6. API overview

Base path `/api`; JSON; JWT bearer authentication. All list endpoints are paginated
(`?page=&size=&sort=field,dir`) and return
`{content, page, size, totalElements, totalPages, last}`.

| Area | Endpoints |
| --- | --- |
| Auth | `POST /auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/register`, `GET /auth/me`, `PUT /auth/password` |
| Dashboards | `GET /dashboard/admin`, `/dashboard/reception`, `/dashboard/housekeeping`, `/dashboard/purchase` |
| Guests | `GET/POST /guests`, `GET/PUT/DELETE /guests/{id}`, `/guests/{id}/profile`, `/bookings`, `/bills` |
| Rooms | `GET/POST /rooms`, `GET/PUT /rooms/{id}`, `PATCH /rooms/{id}/status`, `GET /rooms/availability`, `/rooms/types`, `/rooms/summary` |
| Bookings | `GET/POST /bookings`, `GET/PUT /bookings/{id}`, `POST /bookings/{id}/cancel`, `GET /bookings/calendar`, `/bookings/quote` |
| Front desk | `POST/GET /check-ins`, `POST/GET /check-outs` |
| Billing | `GET/POST /bills`, `GET /bills/{id}`, `/bills/{id}/invoice`, `/bills/{id}/payments` |
| Housekeeping | `GET/POST /housekeeping/tasks`, `PUT /housekeeping/tasks/{id}`, `POST .../start`, `.../complete`, `GET/POST/PUT /housekeeping/maintenance` |
| Inventory | `GET/POST /amenities`, `PUT /amenities/{id}`, `GET /amenities/low-stock`, `POST /inventory/stock-in`, `/stock-out`, `GET /inventory/transactions` |
| Vendors | `GET/POST /vendors`, `GET/PUT /vendors/{id}`, `PATCH /vendors/{id}/status`, `GET /vendors/{id}/purchase-orders` |
| Purchase orders | `GET/POST /purchase-orders`, `GET /purchase-orders/{id}`, `POST .../submit`, `.../approve`, `.../order`, `.../receive`, `.../cancel` |
| Reports | `GET /reports/occupancy`, `/revenue`, `/bookings`, `/inventory`, `/housekeeping`, `/vendors` |
| Staff / users / audit | `GET/POST/PUT /staff`, `GET /users`, `PATCH /users/{id}/status`, `GET /audit-logs` |

Errors use `{timestamp, status, error, message, fieldErrors?}` with 400 validation, 401 unauthenticated,
403 forbidden, 404 missing, 409 conflict (overlap, duplicate invoice, already checked in).

Full reference: `docs/api/README.md` and `docs/api/openapi.yaml`.

---

## 7. Tests

```bash
cd backend && mvn -B test            # or ./mvnw -B test
cd frontend && npm run build && npm run lint
```

Current result on the development profile (H2 Oracle mode): **17 backend tests, 0 failures, 0 errors**.
They cover authentication, RBAC, booking creation, overlap rejection, four simultaneous booking attempts
(exactly one succeeds), seasonal pricing including a year-end wrap, check-in/check-out, invoices and
payments, duplicate-invoice prevention, negative-stock rejection, purchase approval restricted to ADMIN,
receipt idempotency and stock ledger balances. See `docs/testing/README.md` for the case-by-case matrix.

The frontend build (`vite build`) succeeds. Automated browser E2E tests are not included; the UI was
verified by build, lint and manual exercise of the running dev server.

---

## 8. Oracle Forms / Reports / EBS-Fusion / BI Publisher

The production application is React + Spring Boot. Oracle Forms and Oracle Reports artifacts are **not**
installed here because no Forms/Reports/Fusion/BI Publisher environment is available. `docs/oracle-requirements/`
contains the complete implementation guide: form layouts, LOV and calendar logic, report queries and
layouts, function/data security mapping for EBS and Fusion, a BI Publisher invoice template/data model and
an ESS scheduled job configuration. Nothing in this repository claims those products are configured.

React-generated PDFs are browser output (jsPDF); they are never labelled Oracle Reports or BI Publisher.

---

## 9. Known limitations

- Oracle 19c is not installed on this machine, so the SQL/PL/SQL scripts and Oracle JDBC path have **not
  been executed here**. The Java layer was tested against H2 in Oracle compatibility mode. DDL was written
  to match the JPA mappings exactly; validate on a real Oracle instance with `database/run_all.sql`.
- Oracle Forms / Reports / EBS / Fusion / BI Publisher / ESS environments are unavailable; documentation
  only, as described above.
- The `dev` profile is in-memory demonstration data, reset on restart, and must never be used in production.
- Email/SMS notifications, payment-gateway integration and channel-manager sync are out of scope.

---

## 10. Documentation index

| Document | Contents |
| --- | --- |
| `docs/architecture/README.md` | layers, request flow, security model, Java/PL-SQL ownership |
| `docs/database/README.md` | schema, constraints, indexes, transactions, install and rollback |
| `docs/database/er-diagram.md` | Mermaid ER diagram of all 21 tables |
| `docs/api/README.md` | endpoint reference with payloads and error codes |
| `docs/api/openapi.yaml` | machine-readable OpenAPI 3 description |
| `docs/user-manual/README.md` | role-by-role operating instructions |
| `docs/oracle-requirements/README.md` | Forms, Reports, EBS/Fusion, BI Publisher, ESS guide |
| `docs/testing/README.md` | test plan, cases, expected vs actual, how to reproduce |
"# StaySphere" 
