-- =====================================================================
-- StaySphere - PL/SQL procedures (Oracle 19c)
-- Run after functions/ and procedures/00_package_errors.sql.
--
-- Business ownership
-- ------------------
-- The Spring Boot services are the default implementation for booking,
-- check-in/out, billing, inventory and purchasing (profile: Oracle).
-- These procedures are the Oracle-native alternative and can be enabled
-- with staysphere.booking.plsql-enabled=true (BOOK_ROOM) or called from
-- SQL*Plus / Oracle Forms. Never call both paths for the same action.
-- =====================================================================

-- ---------------------------------------------------------------------
-- UPDATE_AMENITY_STOCK
-- Single guarded entry point for every stock change. p_quantity is
-- signed: positive receives stock, negative issues stock.
-- Raises ORA-20003 (pkg_staysphere.e_insufficient_stock) on negative
-- balance, writes one INVENTORY_TRANSACTIONS row.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE update_amenity_stock (
    p_amenity_id     IN  NUMBER,
    p_quantity       IN  NUMBER,
    p_txn_type       IN  VARCHAR2,
    p_created_by     IN  VARCHAR2 DEFAULT 'SYSTEM',
    p_reference_type IN  VARCHAR2 DEFAULT NULL,
    p_reference_id   IN  NUMBER   DEFAULT NULL,
    p_notes          IN  VARCHAR2 DEFAULT NULL
) IS
    v_amenity amenities%ROWTYPE;
    v_balance NUMBER(10,2);
BEGIN
    IF p_quantity = 0 THEN
        raise_application_error(-20010, 'Quantity must not be zero');
    END IF;

    SELECT * INTO v_amenity FROM amenities WHERE amenity_id = p_amenity_id FOR UPDATE;
    v_balance := v_amenity.stock_quantity + p_quantity;
    IF v_balance < 0 THEN
        RAISE pkg_staysphere.e_insufficient_stock;
    END IF;

    UPDATE amenities
       SET stock_quantity = v_balance,
           last_updated   = SYSTIMESTAMP
     WHERE amenity_id = p_amenity_id;

    INSERT INTO inventory_transactions (
        txn_id, amenity_id, txn_type, quantity, unit_cost, balance_after,
        reference_type, reference_id, notes, created_by, created_at)
    VALUES (
        seq_inventory_transactions.NEXTVAL, p_amenity_id, p_txn_type, ABS(p_quantity),
        v_amenity.unit_cost, v_balance, p_reference_type, p_reference_id,
        p_notes, p_created_by, SYSTIMESTAMP);
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        raise_application_error(-20011, 'Amenity ' || p_amenity_id || ' not found');
END;
/

-- ---------------------------------------------------------------------
-- GENERATE_BILL
-- Creates one invoice per booking (unique constraint + explicit check),
-- snapshots room charges, adds tax at 12% and returns the bill id.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE generate_bill (
    p_booking_id    IN  NUMBER,
    p_generated_by  IN  NUMBER   DEFAULT NULL,
    p_food_charges  IN  NUMBER   DEFAULT 0,
    p_additional    IN  NUMBER   DEFAULT 0,
    p_discount      IN  NUMBER   DEFAULT 0,
    p_bill_id       OUT NUMBER
) IS
    v_booking   bookings%ROWTYPE;
    v_existing  PLS_INTEGER;
    v_subtotal  NUMBER(12,2);
    v_tax       NUMBER(12,2);
    v_grand     NUMBER(12,2);
    v_seq       NUMBER;
    v_number    VARCHAR2(24);
    v_room_type room_types.type_name%TYPE;
    v_room_no   rooms.room_number%TYPE;
BEGIN
    SELECT * INTO v_booking FROM bookings WHERE booking_id = p_booking_id FOR UPDATE;

    SELECT COUNT(*) INTO v_existing FROM bills WHERE booking_id = p_booking_id;
    IF v_existing > 0 THEN
        RAISE pkg_staysphere.e_duplicate_bill;
    END IF;

    SELECT r.room_number, rt.type_name
      INTO v_room_no, v_room_type
      FROM rooms r JOIN room_types rt ON rt.room_type_id = r.room_type_id
     WHERE r.room_id = v_booking.room_id;

    v_subtotal := NVL(v_booking.total_amount, 0) + NVL(p_food_charges, 0) + NVL(p_additional, 0);
    v_tax      := ROUND(v_subtotal * 0.12, 2);
    v_grand    := ROUND(v_subtotal + v_tax - NVL(p_discount, 0), 2);
    v_seq      := seq_bills.NEXTVAL;
    v_number   := 'INV' || TO_CHAR(SYSDATE, 'YYMMDD') || LPAD(v_seq, 5, '0');

    INSERT INTO bills (
        bill_id, bill_number, booking_id, guest_id, room_charges, additional_services,
        food_charges, subtotal, tax_rate, tax_amount, discount, grand_total,
        amount_paid, balance_due, payment_status, generated_at, generated_by)
    VALUES (
        v_seq, v_number, p_booking_id, v_booking.guest_id, v_booking.total_amount,
        NVL(p_additional, 0), NVL(p_food_charges, 0), v_subtotal, 0.12, v_tax,
        NVL(p_discount, 0), v_grand, 0, v_grand, 'PENDING', SYSTIMESTAMP, p_generated_by);

    INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
    VALUES (seq_bill_lines.NEXTVAL, v_seq, 'ROOM',
            'Room ' || v_room_no || ' (' || v_room_type || ') - ' || v_booking.nights || ' night(s)',
            v_booking.nights, v_booking.nightly_tariff, v_booking.total_amount);

    IF NVL(p_food_charges, 0) > 0 THEN
        INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
        VALUES (seq_bill_lines.NEXTVAL, v_seq, 'FOOD', 'Food and beverage', 1, p_food_charges, p_food_charges);
    END IF;

    IF NVL(p_additional, 0) > 0 THEN
        INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
        VALUES (seq_bill_lines.NEXTVAL, v_seq, 'SERVICE', 'Additional services', 1, p_additional, p_additional);
    END IF;

    INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
    VALUES (seq_bill_lines.NEXTVAL, v_seq, 'TAX', 'GST @ 12%', 1, v_tax, v_tax);

    p_bill_id := v_seq;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        raise_application_error(-20012, 'Booking ' || p_booking_id || ' not found');
END;
/

-- ---------------------------------------------------------------------
-- BOOK_ROOM
-- Transactional reservation with row lock and overlap detection.
-- overlap rule: existing_in < requested_out AND existing_out > requested_in
-- Raises pkg_staysphere.e_room_not_available (ORA-20001) when the room
-- cannot be sold for the range.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE book_room (
    p_guest_id       IN  NUMBER,
    p_room_id        IN  NUMBER,
    p_check_in       IN  DATE,
    p_check_out      IN  DATE,
    p_adults         IN  NUMBER DEFAULT 1,
    p_children       IN  NUMBER DEFAULT 0,
    p_special_requests IN VARCHAR2 DEFAULT NULL,
    p_user_id        IN  NUMBER DEFAULT NULL,
    p_booking_id     OUT NUMBER
) IS
    v_room      rooms%ROWTYPE;
    v_conflict  PLS_INTEGER;
    v_nights    PLS_INTEGER;
    v_total     NUMBER(12,2) := 0;
    v_nightly   NUMBER(12,2);
    v_seq       NUMBER;
    v_ref       VARCHAR2(20);
    v_season    seasonal_tariffs.season_code%TYPE;
BEGIN
    IF p_check_in IS NULL OR p_check_out IS NULL OR p_check_out <= p_check_in THEN
        raise_application_error(-20005, 'Check-out must be after check-in');
    END IF;
    IF p_check_in < TRUNC(SYSDATE) THEN
        raise_application_error(-20006, 'Check-in date cannot be in the past');
    END IF;

    BEGIN
        SELECT * INTO v_room FROM rooms WHERE room_id = p_room_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20007, 'Room not found');
    END;

    IF v_room.status IN ('MAINTENANCE', 'OUT_OF_SERVICE') THEN
        raise_application_error(-20008, 'Room is not sellable (' || v_room.status || ')');
    END IF;

    SELECT COUNT(*) INTO v_conflict
      FROM bookings
     WHERE room_id = p_room_id
       AND status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
       AND check_in_date < p_check_out
       AND check_out_date > p_check_in;

    IF v_conflict > 0 THEN
        RAISE pkg_staysphere.e_room_not_available;
    END IF;

    v_nights := TRUNC(p_check_out) - TRUNC(p_check_in);
    FOR i IN 0 .. v_nights - 1 LOOP
        v_total := v_total + calculate_seasonal_tariff(p_room_id, TRUNC(p_check_in) + i);
    END LOOP;
    v_nightly := ROUND(v_total / v_nights, 2);

    BEGIN
        SELECT season_code INTO v_season
          FROM seasonal_tariffs
         WHERE active = 1
           AND CASE
                 WHEN start_month <= end_month THEN
                   CASE WHEN TO_NUMBER(TO_CHAR(p_check_in, 'MMDD')) BETWEEN start_month * 100 + start_day
                            AND end_month * 100 + end_day THEN 1 ELSE 0 END
                 ELSE
                   CASE WHEN TO_NUMBER(TO_CHAR(p_check_in, 'MMDD')) >= start_month * 100 + start_day
                          OR TO_NUMBER(TO_CHAR(p_check_in, 'MMDD')) <= end_month * 100 + end_day
                        THEN 1 ELSE 0 END
               END = 1
         ORDER BY display_order
         FETCH FIRST 1 ROWS ONLY;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN v_season := 'NORMAL';
    END;

    v_seq := seq_bookings.NEXTVAL;
    v_ref := 'SS-' || TO_CHAR(SYSDATE, 'YYYYMMDD') || '-' || SUBSTR(RAWTOHEX(SYS_GUID()), 1, 4);

    INSERT INTO bookings (
        booking_id, booking_ref, guest_id, room_id, booked_by, booking_date,
        check_in_date, check_out_date, adults, children, status,
        nightly_tariff, nights, total_amount, season_code, special_requests)
    VALUES (
        v_seq, v_ref, p_guest_id, p_room_id, p_user_id, TRUNC(SYSDATE),
        TRUNC(p_check_in), TRUNC(p_check_out), NVL(p_adults, 1), NVL(p_children, 0),
        'CONFIRMED', v_nightly, v_nights, v_total, v_season, p_special_requests);

    IF TRUNC(p_check_in) <= TRUNC(SYSDATE) AND v_room.status = 'AVAILABLE' THEN
        UPDATE rooms SET status = 'RESERVED' WHERE room_id = p_room_id;
    END IF;

    p_booking_id := v_seq;
END;
/

-- ---------------------------------------------------------------------
-- CHECK_IN_GUEST
-- CONFIRMED -> CHECKED_IN, room -> OCCUPIED, one check-in per booking.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE check_in_guest (
    p_booking_id IN  NUMBER,
    p_user_id    IN  NUMBER DEFAULT NULL,
    p_id_verified IN NUMBER DEFAULT 0,
    p_notes      IN  VARCHAR2 DEFAULT NULL,
    p_check_in_id OUT NUMBER
) IS
    v_booking bookings%ROWTYPE;
    v_room    rooms%ROWTYPE;
    v_exists  PLS_INTEGER;
    v_seq     NUMBER;
BEGIN
    BEGIN
        SELECT * INTO v_booking FROM bookings WHERE booking_id = p_booking_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20012, 'Booking not found');
    END;

    IF v_booking.status <> 'CONFIRMED' THEN
        raise_application_error(-20013, 'Only confirmed bookings can be checked in');
    END IF;
    IF v_booking.check_in_date > TRUNC(SYSDATE) THEN
        raise_application_error(-20014, 'Check-in date is in the future');
    END IF;

    SELECT COUNT(*) INTO v_exists FROM check_ins WHERE booking_id = p_booking_id;
    IF v_exists > 0 THEN
        raise_application_error(-20015, 'Guest is already checked in');
    END IF;

    SELECT * INTO v_room FROM rooms WHERE room_id = v_booking.room_id FOR UPDATE;
    IF v_room.status IN ('MAINTENANCE', 'OUT_OF_SERVICE', 'CLEANING') THEN
        raise_application_error(-20016, 'Room is not ready for arrival (' || v_room.status || ')');
    END IF;

    v_seq := seq_check_ins.NEXTVAL;
    INSERT INTO check_ins (check_in_id, booking_id, actual_check_in, status, handled_by, id_verified, notes)
    VALUES (v_seq, p_booking_id, SYSTIMESTAMP, 'CHECKED_IN', p_user_id,
            CASE WHEN p_id_verified = 1 THEN 1 ELSE 0 END, p_notes);

    UPDATE bookings SET status = 'CHECKED_IN' WHERE booking_id = p_booking_id;
    UPDATE rooms SET status = 'OCCUPIED' WHERE room_id = v_booking.room_id;

    p_check_in_id := v_seq;
END;
/

-- ---------------------------------------------------------------------
-- CHECK_OUT_GUEST
-- CHECKED_IN -> CHECKED_OUT, room -> CLEANING, invoice generated and a
-- post-departure cleaning task queued. All in one transaction.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE check_out_guest (
    p_booking_id  IN  NUMBER,
    p_user_id     IN  NUMBER DEFAULT NULL,
    p_food_charges IN NUMBER DEFAULT 0,
    p_additional  IN  NUMBER DEFAULT 0,
    p_discount    IN  NUMBER DEFAULT 0,
    p_bill_id     OUT NUMBER,
    p_task_id     OUT NUMBER
) IS
    v_booking   bookings%ROWTYPE;
    v_check_in  check_ins%ROWTYPE;
    v_seq       NUMBER;
BEGIN
    BEGIN
        SELECT * INTO v_booking FROM bookings WHERE booking_id = p_booking_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20012, 'Booking not found');
    END;

    IF v_booking.status <> 'CHECKED_IN' THEN
        raise_application_error(-20017, 'Booking is not in house');
    END IF;

    BEGIN
        SELECT * INTO v_check_in
          FROM check_ins
         WHERE booking_id = p_booking_id AND status = 'CHECKED_IN'
         FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20018, 'No active check-in found');
    END;

    UPDATE check_ins
       SET actual_check_out = SYSTIMESTAMP,
           status = 'CHECKED_OUT'
     WHERE check_in_id = v_check_in.check_in_id;

    UPDATE bookings SET status = 'CHECKED_OUT' WHERE booking_id = p_booking_id;
    UPDATE rooms SET status = 'CLEANING' WHERE room_id = v_booking.room_id;

    v_seq := seq_housekeeping_tasks.NEXTVAL;
    INSERT INTO housekeeping_tasks (
        task_id, room_id, assigned_staff_id, task_description, priority, status,
        assigned_date, due_date, created_by)
    VALUES (
        v_seq, v_booking.room_id, NULL, 'Post check-out cleaning', 'HIGH', 'PENDING',
        TRUNC(SYSDATE), TRUNC(SYSDATE), p_user_id);
    p_task_id := v_seq;

    generate_bill(
        p_booking_id   => p_booking_id,
        p_generated_by => p_user_id,
        p_food_charges => p_food_charges,
        p_additional   => p_additional,
        p_discount     => p_discount,
        p_bill_id      => p_bill_id);
END;
/

-- ---------------------------------------------------------------------
-- ASSIGN_HOUSEKEEPING_TASK
-- Creates a cleaning task and marks the room CLEANING.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE assign_housekeeping_task (
    p_room_id    IN  NUMBER,
    p_staff_id   IN  NUMBER DEFAULT NULL,
    p_description IN VARCHAR2 DEFAULT 'Room cleaning',
    p_priority   IN  VARCHAR2 DEFAULT 'MEDIUM',
    p_created_by IN  NUMBER DEFAULT NULL,
    p_task_id    OUT NUMBER
) IS
    v_seq     NUMBER;
    v_status  housekeeping_tasks.status%TYPE;
BEGIN
    v_seq := seq_housekeeping_tasks.NEXTVAL;
    v_status := CASE WHEN p_staff_id IS NULL THEN 'PENDING' ELSE 'ASSIGNED' END;

    INSERT INTO housekeeping_tasks (
        task_id, room_id, assigned_staff_id, task_description, priority, status,
        assigned_date, due_date, created_by)
    VALUES (
        v_seq, p_room_id, p_staff_id, p_description, p_priority, v_status,
        TRUNC(SYSDATE), TRUNC(SYSDATE), p_created_by);

    UPDATE rooms
       SET status = 'CLEANING'
     WHERE room_id = p_room_id AND status = 'AVAILABLE';

    p_task_id := v_seq;
END;
/

-- ---------------------------------------------------------------------
-- CREATE_PURCHASE_ORDER
-- Header + lines, totals computed server-side. p_submit = 1 sends it to
-- PENDING_APPROVAL; otherwise the order stays DRAFT.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE create_purchase_order (
    p_vendor_id  IN  NUMBER,
    p_expected_delivery IN DATE DEFAULT NULL,
    p_created_by IN  NUMBER DEFAULT NULL,
    p_submit     IN  NUMBER DEFAULT 0,
    p_lines      IN  pkg_staysphere.po_line_tab,
    p_po_id      OUT NUMBER
) IS
    v_vendor  vendors%ROWTYPE;
    v_seq     NUMBER;
    v_number  VARCHAR2(24);
    v_total   NUMBER(12,2) := 0;
    v_line_total NUMBER(12,2);
BEGIN
    BEGIN
        SELECT * INTO v_vendor FROM vendors WHERE vendor_id = p_vendor_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20019, 'Vendor not found');
    END;

    IF v_vendor.status <> 'ACTIVE' THEN
        raise_application_error(-20020, 'Vendor is inactive');
    END IF;
    IF p_lines.COUNT = 0 THEN
        raise_application_error(-20021, 'At least one order line is required');
    END IF;

    FOR i IN p_lines.FIRST .. p_lines.LAST LOOP
        IF p_lines(i).quantity <= 0 OR p_lines(i).unit_price < 0 THEN
            raise_application_error(-20022, 'Invalid quantity or unit price');
        END IF;
        v_total := v_total + ROUND(p_lines(i).quantity * p_lines(i).unit_price, 2);
    END LOOP;

    v_seq := seq_purchase_orders.NEXTVAL;
    v_number := 'PO' || TO_CHAR(SYSDATE, 'YYMM') || LPAD(v_seq, 5, '0');

    INSERT INTO purchase_orders (
        po_id, po_number, vendor_id, order_date, expected_delivery_date, status,
        total_amount, created_by)
    VALUES (
        v_seq, v_number, p_vendor_id, TRUNC(SYSDATE), p_expected_delivery,
        CASE WHEN p_submit = 1 THEN 'PENDING_APPROVAL' ELSE 'DRAFT' END,
        v_total, p_created_by);

    FOR i IN p_lines.FIRST .. p_lines.LAST LOOP
        v_line_total := ROUND(p_lines(i).quantity * p_lines(i).unit_price, 2);
        INSERT INTO purchase_order_lines (
            po_line_id, po_id, amenity_id, quantity, unit_price, line_total, received_quantity)
        VALUES (
            seq_po_lines.NEXTVAL, v_seq, p_lines(i).amenity_id, p_lines(i).quantity,
            p_lines(i).unit_price, v_line_total, 0);
    END LOOP;

    p_po_id := v_seq;
END;
/

-- ---------------------------------------------------------------------
-- APPROVE_PURCHASE_ORDER
-- Only PENDING_APPROVAL orders can be approved. Approval is a human
-- action performed by an ADMIN in the application.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE approve_purchase_order (
    p_po_id     IN NUMBER,
    p_user_id   IN NUMBER
) IS
    v_po purchase_orders%ROWTYPE;
BEGIN
    BEGIN
        SELECT * INTO v_po FROM purchase_orders WHERE po_id = p_po_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20023, 'Purchase order not found');
    END;

    IF v_po.status <> 'PENDING_APPROVAL' THEN
        RAISE pkg_staysphere.e_invalid_po_state;
    END IF;

    UPDATE purchase_orders
       SET status = 'APPROVED',
           approved_by = p_user_id,
           approved_at = SYSTIMESTAMP
     WHERE po_id = p_po_id;
END;
/

-- ---------------------------------------------------------------------
-- RECEIVE_PURCHASE_ORDER
-- Complete receipt: every pending line is added to stock through
-- update_amenity_stock and marked fully received. Idempotent by state:
-- an already RECEIVED order raises ORA-20004 instead of adding stock
-- twice. (Partial receipts are handled by the Java service, which
-- receives individual quantities.)
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE receive_purchase_order (
    p_po_id   IN NUMBER,
    p_user_id IN NUMBER DEFAULT NULL
) IS
    v_po purchase_orders%ROWTYPE;
BEGIN
    BEGIN
        SELECT * INTO v_po FROM purchase_orders WHERE po_id = p_po_id FOR UPDATE;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            raise_application_error(-20023, 'Purchase order not found');
    END;

    IF v_po.status NOT IN ('APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED') THEN
        RAISE pkg_staysphere.e_invalid_po_state;
    END IF;

    FOR line IN (
        SELECT l.po_line_id, l.amenity_id, l.quantity - l.received_quantity AS pending
          FROM purchase_order_lines l
         WHERE l.po_id = p_po_id
           AND l.quantity > l.received_quantity)
    LOOP
        update_amenity_stock(
            p_amenity_id     => line.amenity_id,
            p_quantity       => line.pending,
            p_txn_type       => 'PO_RECEIPT',
            p_created_by     => 'PO_' || v_po.po_number,
            p_reference_type => 'PURCHASE_ORDER',
            p_reference_id   => p_po_id,
            p_notes          => 'Received against ' || v_po.po_number);

        UPDATE purchase_order_lines
           SET received_quantity = quantity
         WHERE po_line_id = line.po_line_id;
    END LOOP;

    UPDATE purchase_orders
       SET status = 'RECEIVED',
           received_at = SYSTIMESTAMP
     WHERE po_id = p_po_id;
END;
/

-- Verify compilation
-- SELECT object_name, object_type, status FROM user_objects
--  WHERE object_type = 'PROCEDURE' ORDER BY object_name;
