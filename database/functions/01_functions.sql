-- =====================================================================
-- StaySphere - PL/SQL functions (Oracle 19c)
-- Run BEFORE procedures/ (BOOK_ROOM calls calculate_seasonal_tariff).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. CALCULATE_SEASONAL_TARIFF
-- Returns the room tariff for one night, with the active season
-- multiplier applied. Season matching uses PL/SQL CASE expressions and
-- supports ranges that wrap the year end (e.g. Dec 15 -> Feb 28).
-- Falls back to the base tariff when no season row matches.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION calculate_seasonal_tariff (
    p_room_id   IN NUMBER,
    p_stay_date IN DATE
) RETURN NUMBER IS
    v_base       rooms.tariff%TYPE;
    v_multiplier seasonal_tariffs.multiplier%TYPE;
    v_key        PLS_INTEGER := TO_NUMBER(TO_CHAR(p_stay_date, 'MMDD'));
BEGIN
    SELECT tariff INTO v_base FROM rooms WHERE room_id = p_room_id;

    SELECT multiplier
      INTO v_multiplier
      FROM seasonal_tariffs
     WHERE active = 1
       AND CASE
             WHEN start_month <= end_month THEN
               CASE WHEN v_key BETWEEN start_month * 100 + start_day
                                  AND end_month * 100 + end_day
                    THEN 1 ELSE 0 END
             ELSE
               CASE WHEN v_key >= start_month * 100 + start_day
                      OR v_key <= end_month * 100 + end_day
                    THEN 1 ELSE 0 END
           END = 1
     ORDER BY display_order
     FETCH FIRST 1 ROWS ONLY;

    RETURN ROUND(v_base * v_multiplier, 2);
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RETURN ROUND(v_base, 2);
END;
/

-- ---------------------------------------------------------------------
-- 2. GET_ROOM_AVAILABILITY
-- Cursor of rooms with no overlapping booking for the requested range.
-- Overlap rule: existing_check_in < requested_out
--               AND existing_check_out > requested_in
-- p_room_type_id may be NULL to include every type.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION get_room_availability (
    p_check_in     IN DATE,
    p_check_out    IN DATE,
    p_room_type_id IN NUMBER DEFAULT NULL
) RETURN SYS_REFCURSOR IS
    v_cursor SYS_REFCURSOR;
BEGIN
    IF p_check_in IS NULL OR p_check_out IS NULL OR p_check_out <= p_check_in THEN
        raise_application_error(-20005, 'Check-out must be after check-in');
    END IF;

    OPEN v_cursor FOR
        SELECT r.room_id,
               r.room_number,
               rt.type_name AS room_type,
               r.floor_number,
               r.max_capacity,
               r.tariff
          FROM rooms r
          JOIN room_types rt ON rt.room_type_id = r.room_type_id
         WHERE r.status NOT IN ('MAINTENANCE', 'OUT_OF_SERVICE')
           AND (p_room_type_id IS NULL OR r.room_type_id = p_room_type_id)
           AND NOT EXISTS (
                 SELECT 1
                   FROM bookings b
                  WHERE b.room_id = r.room_id
                    AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
                    AND b.check_in_date < p_check_out
                    AND b.check_out_date > p_check_in)
         ORDER BY r.room_number;
    RETURN v_cursor;
END;
/

-- ---------------------------------------------------------------------
-- 3. GET_ROOM_OCCUPANCY_PERCENTAGE
-- Occupied rooms / sellable rooms (out-of-service excluded) x 100.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION get_room_occupancy_percentage (
    p_as_of IN DATE DEFAULT SYSDATE
) RETURN NUMBER IS
    v_total    PLS_INTEGER;
    v_occupied PLS_INTEGER;
BEGIN
    SELECT COUNT(*) INTO v_total
      FROM rooms
     WHERE status <> 'OUT_OF_SERVICE';

    SELECT COUNT(*) INTO v_occupied
      FROM rooms
     WHERE status = 'OCCUPIED';

    IF v_total = 0 THEN
        RETURN 0;
    END IF;
    RETURN ROUND(v_occupied * 100 / v_total, 2);
END;
/

-- ---------------------------------------------------------------------
-- 4. GET_GUEST_TOTAL_SPENDING
-- Lifetime paid amount across non-refunded bills for one guest.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION get_guest_total_spending (
    p_guest_id IN NUMBER
) RETURN NUMBER IS
    v_total NUMBER(12,2);
BEGIN
    SELECT NVL(SUM(amount_paid), 0)
      INTO v_total
      FROM bills
     WHERE guest_id = p_guest_id
       AND payment_status <> 'REFUNDED';
    RETURN v_total;
END;
/

-- Quick verification (replace ids as needed):
-- SELECT calculate_seasonal_tariff(1, DATE '2026-05-10') FROM dual;
-- SELECT get_room_occupancy_percentage(DATE '2026-12-02') FROM dual;
-- SELECT get_guest_total_spending(1) FROM dual;
