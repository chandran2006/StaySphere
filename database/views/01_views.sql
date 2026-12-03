-- =====================================================================
-- StaySphere - reporting views (Oracle 19c)
-- Run after schema/ and before reports/.
-- =====================================================================

-- Booking details joined for front-desk and reporting screens.
CREATE OR REPLACE VIEW vw_booking_details AS
SELECT b.booking_id,
       b.booking_ref,
       b.status,
       b.booking_date,
       b.check_in_date,
       b.check_out_date,
       b.nights,
       b.adults,
       b.children,
       b.nightly_tariff,
       b.total_amount,
       b.season_code,
       g.guest_id,
       g.first_name || ' ' || g.last_name AS guest_name,
       g.email,
       g.phone,
       r.room_id,
       r.room_number,
       rt.type_name AS room_type,
       r.floor_number
  FROM bookings b
  JOIN guests g     ON g.guest_id = b.guest_id
  JOIN rooms r      ON r.room_id = b.room_id
  JOIN room_types rt ON rt.room_type_id = r.room_type_id;

-- Rooms that are physically sellable right now (no date filter).
CREATE OR REPLACE VIEW vw_available_rooms AS
SELECT r.room_id,
       r.room_number,
       rt.type_name AS room_type,
       r.floor_number,
       r.max_capacity,
       r.tariff
  FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 WHERE r.status = 'AVAILABLE';

-- Daily collected revenue (payments) and billed value (invoices).
CREATE OR REPLACE VIEW vw_daily_revenue AS
SELECT TRUNC(p.paid_at) AS revenue_date,
       COUNT(*)         AS payment_count,
       SUM(p.amount)    AS collected
  FROM payments p
 GROUP BY TRUNC(p.paid_at);

-- Amenities at or below their reorder level.
CREATE OR REPLACE VIEW vw_low_stock_amenities AS
SELECT a.amenity_id,
       a.amenity_name,
       a.unit,
       a.stock_quantity,
       a.reorder_level,
       a.unit_cost,
       a.stock_quantity * a.unit_cost AS stock_value,
       CASE WHEN a.stock_quantity = 0 THEN 'OUT_OF_STOCK' ELSE 'LOW' END AS stock_flag
  FROM amenities a
 WHERE a.active = 1
   AND a.stock_quantity <= a.reorder_level;

-- Housekeeping board with room readiness context.
CREATE OR REPLACE VIEW vw_housekeeping_board AS
SELECT t.task_id,
       t.status,
       t.priority,
       t.task_description,
       t.assigned_date,
       t.due_date,
       t.completion_date,
       r.room_id,
       r.room_number,
       r.status AS room_status,
       s.staff_id,
       s.staff_code,
       s.first_name || ' ' || s.last_name AS staff_name
  FROM housekeeping_tasks t
  JOIN rooms r ON r.room_id = t.room_id
  LEFT JOIN staff s ON s.staff_id = t.assigned_staff_id;

-- Guest lifetime value summary (drives the guest profile screen).
CREATE OR REPLACE VIEW vw_guest_stay_summary AS
SELECT g.guest_id,
       g.first_name || ' ' || g.last_name AS guest_name,
       g.email,
       g.phone,
       COUNT(b.booking_id)                                             AS total_bookings,
       COUNT(CASE WHEN b.status = 'CHECKED_OUT' THEN 1 END)            AS completed_stays,
       NVL(SUM(CASE WHEN b.status = 'CHECKED_OUT' THEN b.total_amount END), 0) AS stay_value
  FROM guests g
  LEFT JOIN bookings b ON b.guest_id = g.guest_id
 GROUP BY g.guest_id, g.first_name, g.last_name, g.email, g.phone;

-- SELECT * FROM vw_low_stock_amenities;
