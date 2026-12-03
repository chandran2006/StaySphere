-- =====================================================================
-- StaySphere - Hotel Booking, Housekeeping & Purchase Management
-- database/schema/01_tables.sql
-- Oracle Database 19c
--
-- Run order: sequences -> schema -> indexes -> views -> procedures ->
--            functions -> triggers -> sample-data -> reports
--
-- The Java entities map to these exact table/column names. Hibernate runs
-- with ddl-auto=none: this script owns the schema.
-- Monetary columns are NUMBER(12,2); quantities NUMBER(10,2).
-- Booleans are NUMBER(1) with CHECK (col IN (0,1)) (Hibernate Oracle mapping).
-- =====================================================================

ALTER SESSION SET NLS_DATE_FORMAT = 'YYYY-MM-DD';

-- ---------------------------------------------------------------------
-- 1. ROLES
-- ---------------------------------------------------------------------
CREATE TABLE roles (
    role_id     NUMBER(19)      NOT NULL,
    role_name   VARCHAR2(30)    NOT NULL,
    description VARCHAR2(200),
    CONSTRAINT pk_roles PRIMARY KEY (role_id),
    CONSTRAINT uk_roles_name UNIQUE (role_name),
    CONSTRAINT ck_roles_name CHECK (role_name IN ('ADMIN', 'RECEPTION', 'HOUSEKEEPING', 'PURCHASE'))
);

COMMENT ON TABLE roles IS 'Application roles used for backend RBAC (ADMIN, RECEPTION, HOUSEKEEPING, PURCHASE).';

-- ---------------------------------------------------------------------
-- 2. USERS
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id       NUMBER(19)     NOT NULL,
    username      VARCHAR2(50)   NOT NULL,
    email         VARCHAR2(120)  NOT NULL,
    password_hash VARCHAR2(100)  NOT NULL,
    full_name     VARCHAR2(120)  NOT NULL,
    phone         VARCHAR2(20),
    active        NUMBER(1)      DEFAULT 1 NOT NULL,
    last_login_at TIMESTAMP,
    created_at    TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at    TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (user_id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_active CHECK (active IN (0, 1))
);

COMMENT ON TABLE users IS 'Login accounts. password_hash stores a BCrypt hash and is never returned by the API.';

-- ---------------------------------------------------------------------
-- 3. USER_ROLES (many-to-many)
-- ---------------------------------------------------------------------
CREATE TABLE user_roles (
    user_id NUMBER(19) NOT NULL,
    role_id NUMBER(19) NOT NULL,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (role_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- 4. ROOM_TYPES
-- ---------------------------------------------------------------------
CREATE TABLE room_types (
    room_type_id NUMBER(19)     NOT NULL,
    type_name    VARCHAR2(40)   NOT NULL,
    description  VARCHAR2(300),
    base_tariff  NUMBER(12,2)   NOT NULL,
    max_capacity NUMBER(3)      NOT NULL,
    amenities    VARCHAR2(400),
    CONSTRAINT pk_room_types PRIMARY KEY (room_type_id),
    CONSTRAINT uk_room_types_name UNIQUE (type_name),
    CONSTRAINT ck_room_types_tariff CHECK (base_tariff >= 0),
    CONSTRAINT ck_room_types_capacity CHECK (max_capacity BETWEEN 1 AND 10)
);

COMMENT ON TABLE room_types IS 'Room categories: Standard, Deluxe, Premium, Suite. base_tariff is the non-season price per night.';

-- ---------------------------------------------------------------------
-- 5. ROOMS (120 initial rows)
-- ---------------------------------------------------------------------
CREATE TABLE rooms (
    room_id      NUMBER(19)   NOT NULL,
    room_number  VARCHAR2(10) NOT NULL,
    room_type_id NUMBER(19)   NOT NULL,
    floor_number NUMBER(2)    NOT NULL,
    max_capacity NUMBER(3)    NOT NULL,
    tariff       NUMBER(12,2) NOT NULL,
    status       VARCHAR2(20) DEFAULT 'AVAILABLE' NOT NULL,
    notes        VARCHAR2(300),
    created_at   TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at   TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_rooms PRIMARY KEY (room_id),
    CONSTRAINT uk_rooms_number UNIQUE (room_number),
    CONSTRAINT fk_rooms_type FOREIGN KEY (room_type_id) REFERENCES room_types (room_type_id),
    CONSTRAINT ck_rooms_status CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED', 'CLEANING', 'MAINTENANCE', 'OUT_OF_SERVICE')),
    CONSTRAINT ck_rooms_floor CHECK (floor_number BETWEEN 0 AND 20),
    CONSTRAINT ck_rooms_tariff CHECK (tariff >= 0)
);

COMMENT ON COLUMN rooms.status IS 'AVAILABLE rooms are sellable. CLEANING/MAINTENANCE rooms are never sold.';

-- ---------------------------------------------------------------------
-- 6. GUESTS
-- ---------------------------------------------------------------------
CREATE TABLE guests (
    guest_id       NUMBER(19)    NOT NULL,
    first_name     VARCHAR2(60)  NOT NULL,
    last_name      VARCHAR2(60)  NOT NULL,
    email          VARCHAR2(120) NOT NULL,
    phone          VARCHAR2(20)  NOT NULL,
    address        VARCHAR2(300),
    id_proof_type  VARCHAR2(30),
    id_proof_number VARCHAR2(40),
    active         NUMBER(1)     DEFAULT 1 NOT NULL,
    created_at     TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at     TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_guests PRIMARY KEY (guest_id),
    CONSTRAINT uk_guests_email UNIQUE (email),
    CONSTRAINT uk_guests_id_proof UNIQUE (id_proof_number),
    CONSTRAINT ck_guests_active CHECK (active IN (0, 1)),
    CONSTRAINT ck_guests_id_type CHECK (id_proof_type IS NULL OR id_proof_type IN ('AADHAAR', 'PASSPORT', 'DRIVING_LICENSE', 'VOTER_ID'))
);

COMMENT ON TABLE guests IS 'Guest master. Deactivated guests keep their booking and billing history.';

-- ---------------------------------------------------------------------
-- 7. SEASONAL_TARIFFS
-- ---------------------------------------------------------------------
CREATE TABLE seasonal_tariffs (
    tariff_id     NUMBER(19)   NOT NULL,
    season_code   VARCHAR2(30) NOT NULL,
    season_name   VARCHAR2(60) NOT NULL,
    start_month   NUMBER(2)    NOT NULL,
    start_day     NUMBER(2)    NOT NULL,
    end_month     NUMBER(2)    NOT NULL,
    end_day       NUMBER(2)    NOT NULL,
    multiplier    NUMBER(5,2)  NOT NULL,
    description   VARCHAR2(200),
    active        NUMBER(1)    DEFAULT 1 NOT NULL,
    display_order NUMBER(4)    DEFAULT 100 NOT NULL,
    CONSTRAINT pk_seasonal_tariffs PRIMARY KEY (tariff_id),
    CONSTRAINT uk_seasonal_code UNIQUE (season_code),
    CONSTRAINT ck_seasonal_multiplier CHECK (multiplier BETWEEN 0.5 AND 5),
    CONSTRAINT ck_seasonal_active CHECK (active IN (0, 1)),
    CONSTRAINT ck_seasonal_dates CHECK (
        start_month BETWEEN 1 AND 12 AND end_month BETWEEN 1 AND 12
        AND start_day BETWEEN 1 AND 31 AND end_day BETWEEN 1 AND 31)
);

COMMENT ON TABLE seasonal_tariffs IS 'Configurable season multipliers. Sample rules (not statutory): Normal 1.00, Summer 1.50, Winter 1.20, Festival 1.75. Ranges may wrap year-end.';

-- ---------------------------------------------------------------------
-- 8. STAFF
-- ---------------------------------------------------------------------
CREATE TABLE staff (
    staff_id    NUMBER(19)   NOT NULL,
    staff_code  VARCHAR2(20) NOT NULL,
    first_name  VARCHAR2(60) NOT NULL,
    last_name   VARCHAR2(60) NOT NULL,
    phone       VARCHAR2(20) NOT NULL,
    email       VARCHAR2(120),
    designation VARCHAR2(60) NOT NULL,
    department  VARCHAR2(40) NOT NULL,
    shift       VARCHAR2(30),
    joined_on   DATE         NOT NULL,
    active      NUMBER(1)    DEFAULT 1 NOT NULL,
    user_id     NUMBER(19),
    CONSTRAINT pk_staff PRIMARY KEY (staff_id),
    CONSTRAINT uk_staff_code UNIQUE (staff_code),
    CONSTRAINT uk_staff_user UNIQUE (user_id),
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_staff_active CHECK (active IN (0, 1))
);

COMMENT ON TABLE staff IS 'Operational staff records. A staff row may be linked to a login account (e.g. housekeeping).';

-- ---------------------------------------------------------------------
-- 9. BOOKINGS
-- ---------------------------------------------------------------------
CREATE TABLE bookings (
    booking_id         NUMBER(19)    NOT NULL,
    booking_ref        VARCHAR2(20)  NOT NULL,
    guest_id           NUMBER(19)    NOT NULL,
    room_id            NUMBER(19)    NOT NULL,
    booked_by          NUMBER(19),
    booking_date       DATE          DEFAULT TRUNC(SYSDATE) NOT NULL,
    check_in_date      DATE          NOT NULL,
    check_out_date     DATE          NOT NULL,
    adults             NUMBER(2)     DEFAULT 1 NOT NULL,
    children           NUMBER(2)     DEFAULT 0 NOT NULL,
    status             VARCHAR2(20)  DEFAULT 'CONFIRMED' NOT NULL,
    nightly_tariff     NUMBER(12,2)  NOT NULL,
    nights             NUMBER(3)     NOT NULL,
    total_amount       NUMBER(12,2)  NOT NULL,
    season_code        VARCHAR2(30),
    special_requests   VARCHAR2(500),
    cancelled_at       TIMESTAMP,
    cancellation_reason VARCHAR2(300),
    created_at         TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at         TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_bookings PRIMARY KEY (booking_id),
    CONSTRAINT uk_bookings_ref UNIQUE (booking_ref),
    CONSTRAINT fk_bookings_guest FOREIGN KEY (guest_id) REFERENCES guests (guest_id),
    CONSTRAINT fk_bookings_room FOREIGN KEY (room_id) REFERENCES rooms (room_id),
    CONSTRAINT fk_bookings_user FOREIGN KEY (booked_by) REFERENCES users (user_id),
    CONSTRAINT ck_bookings_status CHECK (status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED', 'NO_SHOW')),
    CONSTRAINT ck_bookings_dates CHECK (check_out_date > check_in_date),
    CONSTRAINT ck_bookings_nights CHECK (nights > 0),
    CONSTRAINT ck_bookings_occupancy CHECK (adults >= 1 AND children >= 0),
    CONSTRAINT ck_bookings_amounts CHECK (nightly_tariff >= 0 AND total_amount >= 0)
);

COMMENT ON COLUMN bookings.nightly_tariff IS 'Tariff snapshot (season multiplier applied at booking time). Later tariff changes never alter history.';
COMMENT ON COLUMN bookings.total_amount IS 'nights * nightly_tariff snapshot, before tax.';

-- ---------------------------------------------------------------------
-- 10. CHECK_INS
-- ---------------------------------------------------------------------
CREATE TABLE check_ins (
    check_in_id     NUMBER(19) NOT NULL,
    booking_id      NUMBER(19) NOT NULL,
    actual_check_in TIMESTAMP  DEFAULT SYSTIMESTAMP NOT NULL,
    actual_check_out TIMESTAMP,
    status          VARCHAR2(20) DEFAULT 'CHECKED_IN' NOT NULL,
    handled_by      NUMBER(19),
    id_verified     NUMBER(1)  DEFAULT 0 NOT NULL,
    notes           VARCHAR2(300),
    CONSTRAINT pk_check_ins PRIMARY KEY (check_in_id),
    CONSTRAINT uk_check_ins_booking UNIQUE (booking_id),
    CONSTRAINT fk_check_ins_booking FOREIGN KEY (booking_id) REFERENCES bookings (booking_id),
    CONSTRAINT fk_check_ins_user FOREIGN KEY (handled_by) REFERENCES users (user_id),
    CONSTRAINT ck_check_ins_status CHECK (status IN ('CHECKED_IN', 'CHECKED_OUT', 'CANCELLED')),
    CONSTRAINT ck_check_ins_verified CHECK (id_verified IN (0, 1))
);

COMMENT ON TABLE check_ins IS 'One arrival record per booking; the unique constraint prevents duplicate check-in.';

-- ---------------------------------------------------------------------
-- 11. BILLS
-- ---------------------------------------------------------------------
CREATE TABLE bills (
    bill_id            NUMBER(19)   NOT NULL,
    bill_number        VARCHAR2(24) NOT NULL,
    booking_id         NUMBER(19)   NOT NULL,
    guest_id           NUMBER(19)   NOT NULL,
    check_in_id        NUMBER(19),
    room_charges       NUMBER(12,2) DEFAULT 0 NOT NULL,
    additional_services NUMBER(12,2) DEFAULT 0 NOT NULL,
    food_charges       NUMBER(12,2) DEFAULT 0 NOT NULL,
    subtotal           NUMBER(12,2) DEFAULT 0 NOT NULL,
    tax_rate           NUMBER(5,4)  DEFAULT 0 NOT NULL,
    tax_amount         NUMBER(12,2) DEFAULT 0 NOT NULL,
    discount           NUMBER(12,2) DEFAULT 0 NOT NULL,
    grand_total        NUMBER(12,2) DEFAULT 0 NOT NULL,
    amount_paid        NUMBER(12,2) DEFAULT 0 NOT NULL,
    balance_due        NUMBER(12,2) DEFAULT 0 NOT NULL,
    payment_status     VARCHAR2(20) DEFAULT 'PENDING' NOT NULL,
    generated_at       TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    generated_by       NUMBER(19),
    notes              VARCHAR2(300),
    CONSTRAINT pk_bills PRIMARY KEY (bill_id),
    CONSTRAINT uk_bills_number UNIQUE (bill_number),
    CONSTRAINT uk_bills_booking UNIQUE (booking_id),
    CONSTRAINT fk_bills_booking FOREIGN KEY (booking_id) REFERENCES bookings (booking_id),
    CONSTRAINT fk_bills_guest FOREIGN KEY (guest_id) REFERENCES guests (guest_id),
    CONSTRAINT fk_bills_check_in FOREIGN KEY (check_in_id) REFERENCES check_ins (check_in_id),
    CONSTRAINT fk_bills_user FOREIGN KEY (generated_by) REFERENCES users (user_id),
    CONSTRAINT ck_bills_status CHECK (payment_status IN ('PENDING', 'PARTIALLY_PAID', 'PAID', 'REFUNDED')),
    CONSTRAINT ck_bills_totals CHECK (
        room_charges >= 0 AND additional_services >= 0 AND food_charges >= 0
        AND discount >= 0 AND tax_amount >= 0 AND grand_total >= 0
        AND amount_paid >= 0 AND balance_due >= 0),
    CONSTRAINT ck_bills_tax_rate CHECK (tax_rate BETWEEN 0 AND 1)
);

COMMENT ON COLUMN bills.balance_due IS 'grand_total - amount_paid. Recomputed by the service on every payment.';

-- ---------------------------------------------------------------------
-- 12. BILL_LINES
-- ---------------------------------------------------------------------
CREATE TABLE bill_lines (
    bill_line_id NUMBER(19)    NOT NULL,
    bill_id      NUMBER(19)    NOT NULL,
    line_type    VARCHAR2(20)  NOT NULL,
    description  VARCHAR2(200) NOT NULL,
    quantity     NUMBER(10,2)  NOT NULL,
    unit_price   NUMBER(12,2)  NOT NULL,
    line_total   NUMBER(12,2)  NOT NULL,
    CONSTRAINT pk_bill_lines PRIMARY KEY (bill_line_id),
    CONSTRAINT fk_bill_lines_bill FOREIGN KEY (bill_id) REFERENCES bills (bill_id) ON DELETE CASCADE,
    CONSTRAINT ck_bill_lines_type CHECK (line_type IN ('ROOM', 'FOOD', 'SERVICE', 'TAX', 'DISCOUNT')),
    CONSTRAINT ck_bill_lines_amounts CHECK (quantity > 0 AND unit_price >= 0 AND line_total >= 0)
);

-- ---------------------------------------------------------------------
-- 13. PAYMENTS
-- ---------------------------------------------------------------------
CREATE TABLE payments (
    payment_id  NUMBER(19)   NOT NULL,
    bill_id     NUMBER(19)   NOT NULL,
    amount      NUMBER(12,2) NOT NULL,
    method      VARCHAR2(20) NOT NULL,
    reference_no VARCHAR2(60),
    paid_at     TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    received_by NUMBER(19),
    notes       VARCHAR2(300),
    CONSTRAINT pk_payments PRIMARY KEY (payment_id),
    CONSTRAINT fk_payments_bill FOREIGN KEY (bill_id) REFERENCES bills (bill_id),
    CONSTRAINT fk_payments_user FOREIGN KEY (received_by) REFERENCES users (user_id),
    CONSTRAINT ck_payments_method CHECK (method IN ('CASH', 'CARD', 'UPI', 'BANK_TRANSFER')),
    CONSTRAINT ck_payments_amount CHECK (amount > 0)
);

COMMENT ON TABLE payments IS 'Payment receipts only. Card numbers, CVV and UPI PINs are never stored.';

-- ---------------------------------------------------------------------
-- 14. HOUSEKEEPING_TASKS
-- ---------------------------------------------------------------------
CREATE TABLE housekeeping_tasks (
    task_id           NUMBER(19)    NOT NULL,
    room_id           NUMBER(19)    NOT NULL,
    assigned_staff_id NUMBER(19),
    task_description  VARCHAR2(400) NOT NULL,
    priority          VARCHAR2(10)  DEFAULT 'MEDIUM' NOT NULL,
    status            VARCHAR2(20)  DEFAULT 'PENDING' NOT NULL,
    assigned_date     DATE          DEFAULT TRUNC(SYSDATE) NOT NULL,
    due_date          DATE,
    completion_date   TIMESTAMP,
    created_by        NUMBER(19),
    notes             VARCHAR2(300),
    created_at        TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at        TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_housekeeping_tasks PRIMARY KEY (task_id),
    CONSTRAINT fk_hk_tasks_room FOREIGN KEY (room_id) REFERENCES rooms (room_id),
    CONSTRAINT fk_hk_tasks_staff FOREIGN KEY (assigned_staff_id) REFERENCES staff (staff_id),
    CONSTRAINT fk_hk_tasks_user FOREIGN KEY (created_by) REFERENCES users (user_id),
    CONSTRAINT ck_hk_tasks_status CHECK (status IN ('PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_hk_tasks_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT ck_hk_tasks_completion CHECK (
        (status = 'COMPLETED' AND completion_date IS NOT NULL)
        OR status <> 'COMPLETED')
);

COMMENT ON TABLE housekeeping_tasks IS 'Cleaning workflow. Completing the last open task is what returns a room to AVAILABLE.';

-- ---------------------------------------------------------------------
-- 15. AMENITIES
-- ---------------------------------------------------------------------
CREATE TABLE amenities (
    amenity_id     NUMBER(19)   NOT NULL,
    amenity_name   VARCHAR2(80) NOT NULL,
    unit           VARCHAR2(20) NOT NULL,
    stock_quantity NUMBER(10,2) DEFAULT 0 NOT NULL,
    reorder_level  NUMBER(10,2) DEFAULT 0 NOT NULL,
    unit_cost      NUMBER(12,2) DEFAULT 0 NOT NULL,
    last_updated   TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    active         NUMBER(1)    DEFAULT 1 NOT NULL,
    created_at     TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_amenities PRIMARY KEY (amenity_id),
    CONSTRAINT uk_amenities_name UNIQUE (amenity_name),
    CONSTRAINT ck_amenities_stock CHECK (stock_quantity >= 0),
    CONSTRAINT ck_amenities_reorder CHECK (reorder_level >= 0),
    CONSTRAINT ck_amenities_cost CHECK (unit_cost >= 0),
    CONSTRAINT ck_amenities_active CHECK (active IN (0, 1))
);

COMMENT ON COLUMN amenities.stock_quantity IS 'Never negative: guarded by a CHECK constraint, the service and a trigger.';

-- ---------------------------------------------------------------------
-- 16. INVENTORY_TRANSACTIONS
-- ---------------------------------------------------------------------
CREATE TABLE inventory_transactions (
    txn_id         NUMBER(19)   NOT NULL,
    amenity_id     NUMBER(19)   NOT NULL,
    txn_type       VARCHAR2(20) NOT NULL,
    quantity       NUMBER(10,2) NOT NULL,
    unit_cost      NUMBER(12,2),
    balance_after  NUMBER(10,2) NOT NULL,
    reference_type VARCHAR2(30),
    reference_id   NUMBER(19),
    notes          VARCHAR2(300),
    created_by     VARCHAR2(50),
    created_at     TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_inventory_transactions PRIMARY KEY (txn_id),
    CONSTRAINT fk_inv_txn_amenity FOREIGN KEY (amenity_id) REFERENCES amenities (amenity_id),
    CONSTRAINT ck_inv_txn_type CHECK (txn_type IN ('STOCK_IN', 'STOCK_OUT', 'PO_RECEIPT', 'ISSUE_TO_ROOM', 'ADJUSTMENT')),
    CONSTRAINT ck_inv_txn_qty CHECK (quantity > 0),
    CONSTRAINT ck_inv_txn_balance CHECK (balance_after >= 0)
);

COMMENT ON TABLE inventory_transactions IS 'Append-only stock ledger. Rows are never updated or deleted.';

-- ---------------------------------------------------------------------
-- 17. VENDORS
-- ---------------------------------------------------------------------
CREATE TABLE vendors (
    vendor_id      NUMBER(19)    NOT NULL,
    vendor_name    VARCHAR2(120) NOT NULL,
    contact_person VARCHAR2(100) NOT NULL,
    phone          VARCHAR2(20)  NOT NULL,
    email          VARCHAR2(120),
    address        VARCHAR2(300),
    status         VARCHAR2(20)  DEFAULT 'ACTIVE' NOT NULL,
    created_at     TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at     TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_vendors PRIMARY KEY (vendor_id),
    CONSTRAINT uk_vendors_name UNIQUE (vendor_name),
    CONSTRAINT ck_vendors_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- ---------------------------------------------------------------------
-- 18. PURCHASE_ORDERS
-- ---------------------------------------------------------------------
CREATE TABLE purchase_orders (
    po_id                  NUMBER(19)   NOT NULL,
    po_number              VARCHAR2(24) NOT NULL,
    vendor_id              NUMBER(19)   NOT NULL,
    order_date             DATE         DEFAULT TRUNC(SYSDATE) NOT NULL,
    expected_delivery_date DATE,
    status                 VARCHAR2(24) DEFAULT 'DRAFT' NOT NULL,
    total_amount           NUMBER(12,2) DEFAULT 0 NOT NULL,
    created_by             NUMBER(19),
    approved_by            NUMBER(19),
    approved_at            TIMESTAMP,
    received_at            TIMESTAMP,
    notes                  VARCHAR2(400),
    created_at             TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at             TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_purchase_orders PRIMARY KEY (po_id),
    CONSTRAINT uk_po_number UNIQUE (po_number),
    CONSTRAINT fk_po_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (vendor_id),
    CONSTRAINT fk_po_created_by FOREIGN KEY (created_by) REFERENCES users (user_id),
    CONSTRAINT fk_po_approved_by FOREIGN KEY (approved_by) REFERENCES users (user_id),
    CONSTRAINT ck_po_status CHECK (status IN ('DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT ck_po_total CHECK (total_amount >= 0)
);

COMMENT ON COLUMN purchase_orders.status IS 'Only APPROVED/ORDERED orders can be received; approval is restricted to ADMIN.';

-- ---------------------------------------------------------------------
-- 19. PURCHASE_ORDER_LINES
-- ---------------------------------------------------------------------
CREATE TABLE purchase_order_lines (
    po_line_id        NUMBER(19)   NOT NULL,
    po_id             NUMBER(19)   NOT NULL,
    amenity_id        NUMBER(19)   NOT NULL,
    quantity          NUMBER(10,2) NOT NULL,
    unit_price        NUMBER(12,2) NOT NULL,
    line_total        NUMBER(12,2) NOT NULL,
    received_quantity NUMBER(10,2) DEFAULT 0 NOT NULL,
    CONSTRAINT pk_purchase_order_lines PRIMARY KEY (po_line_id),
    CONSTRAINT fk_po_lines_po FOREIGN KEY (po_id) REFERENCES purchase_orders (po_id) ON DELETE CASCADE,
    CONSTRAINT fk_po_lines_amenity FOREIGN KEY (amenity_id) REFERENCES amenities (amenity_id),
    CONSTRAINT ck_po_lines_qty CHECK (quantity > 0),
    CONSTRAINT ck_po_lines_received CHECK (received_quantity >= 0 AND received_quantity <= quantity),
    CONSTRAINT ck_po_lines_amounts CHECK (unit_price >= 0 AND line_total >= 0)
);

-- ---------------------------------------------------------------------
-- 20. MAINTENANCE_REQUESTS
-- ---------------------------------------------------------------------
CREATE TABLE maintenance_requests (
    request_id        NUMBER(19)    NOT NULL,
    room_id           NUMBER(19)    NOT NULL,
    issue_description VARCHAR2(500) NOT NULL,
    priority          VARCHAR2(10)  DEFAULT 'MEDIUM' NOT NULL,
    status            VARCHAR2(20)  DEFAULT 'OPEN' NOT NULL,
    reported_by       NUMBER(19),
    reported_at       TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    resolved_at       TIMESTAMP,
    resolution_notes  VARCHAR2(400),
    CONSTRAINT pk_maintenance_requests PRIMARY KEY (request_id),
    CONSTRAINT fk_maint_room FOREIGN KEY (room_id) REFERENCES rooms (room_id),
    CONSTRAINT fk_maint_user FOREIGN KEY (reported_by) REFERENCES users (user_id),
    CONSTRAINT ck_maint_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CANCELLED')),
    CONSTRAINT ck_maint_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT'))
);

-- ---------------------------------------------------------------------
-- 21. AUDIT_LOGS
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    audit_id    NUMBER(19)   NOT NULL,
    user_id     NUMBER(19),
    username    VARCHAR2(50) NOT NULL,
    action      VARCHAR2(60) NOT NULL,
    entity_type VARCHAR2(40),
    entity_id   VARCHAR2(40),
    details     CLOB,
    ip_address  VARCHAR2(45),
    created_at  TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_audit_logs PRIMARY KEY (audit_id)
);

COMMENT ON TABLE audit_logs IS 'Append-only security and business audit trail. No update or delete statements are provided.';
