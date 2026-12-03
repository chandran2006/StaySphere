-- =====================================================================
-- StaySphere - required reporting queries (Oracle SQL, 19c)
-- Each query is runnable in SQL Developer / SQL*Plus.
-- Bind variables use :from_date / :to_date (DATE) and :guest_id etc.
-- The Java ReportService/WEB API returns the same shapes for the UI;
-- these statements document and prove the SQL logic.
-- =====================================================================

-- 1. Occupancy percentage by room type (aggregate functions)
SELECT rt.type_name                                                  AS room_type,
       COUNT(r.room_id)                                              AS total_rooms,
       COUNT(CASE WHEN r.status = 'OCCUPIED'  THEN 1 END)            AS occupied,
       COUNT(CASE WHEN r.status = 'AVAILABLE' THEN 1 END)            AS available,
       COUNT(CASE WHEN r.status = 'RESERVED'  THEN 1 END)            AS reserved,
       COUNT(CASE WHEN r.status = 'CLEANING'  THEN 1 END)            AS cleaning,
       COUNT(CASE WHEN r.status = 'MAINTENANCE' THEN 1 END)          AS maintenance,
       ROUND(COUNT(CASE WHEN r.status = 'OCCUPIED' THEN 1 END) * 100
             / NULLIF(COUNT(CASE WHEN r.status <> 'OUT_OF_SERVICE' THEN 1 END), 0), 1) AS occupancy_pct
  FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 GROUP BY rt.type_name
 ORDER BY rt.type_name;

-- 2. Repeat guests (subquery + HAVING)
SELECT g.guest_id,
       g.first_name || ' ' || g.last_name AS guest_name,
       g.phone,
       COUNT(b.booking_id) AS completed_stays
  FROM guests g
  JOIN bookings b ON b.guest_id = g.guest_id
 WHERE b.status = 'CHECKED_OUT'
 GROUP BY g.guest_id, g.first_name, g.last_name, g.phone
HAVING COUNT(b.booking_id) > 1
 ORDER BY completed_stays DESC, guest_name;

-- 3. Daily hotel revenue (collections, GST split)
SELECT TRUNC(p.paid_at)                                   AS revenue_date,
       COUNT(DISTINCT b.bill_id)                          AS invoices_paid,
       SUM(p.amount)                                      AS collected,
       SUM(ROUND(p.amount * 12 / 112, 2))                 AS gst_component
  FROM payments p
  JOIN bills b ON b.bill_id = p.bill_id
 WHERE p.paid_at >= TRUNC(:from_date)
   AND p.paid_at <  TRUNC(:to_date) + 1
 GROUP BY TRUNC(p.paid_at)
 ORDER BY revenue_date;

-- 4. Monthly revenue
SELECT TO_CHAR(p.paid_at, 'YYYY-MM') AS revenue_month,
       COUNT(*)                      AS payments,
       SUM(p.amount)                 AS collected
  FROM payments p
 WHERE p.paid_at >= ADD_MONTHS(TRUNC(SYSDATE, 'MM'), -11)
 GROUP BY TO_CHAR(p.paid_at, 'YYYY-MM')
 ORDER BY revenue_month;

-- 5. Revenue by room type
SELECT rt.type_name                                   AS room_type,
       COUNT(b.bill_id)                               AS invoices,
       SUM(b.grand_total)                             AS billed,
       SUM(b.amount_paid)                             AS collected,
       SUM(b.balance_due)                             AS outstanding
  FROM bills b
  JOIN bookings bk ON bk.booking_id = b.booking_id
  JOIN rooms r     ON r.room_id = bk.room_id
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 GROUP BY rt.type_name
 ORDER BY billed DESC;

-- 6. Available rooms for selected dates
--    Overlap rule: existing_check_in < requested_out
--                  AND existing_check_out > requested_in
SELECT r.room_id,
       r.room_number,
       rt.type_name   AS room_type,
       r.floor_number,
       r.max_capacity,
       r.tariff       AS base_tariff
  FROM rooms r
  JOIN room_types rt ON rt.room_type_id = r.room_type_id
 WHERE r.status NOT IN ('MAINTENANCE', 'OUT_OF_SERVICE')
   AND NOT EXISTS (
         SELECT 1
           FROM bookings b
          WHERE b.room_id = r.room_id
            AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
            AND b.check_in_date  < :to_date
            AND b.check_out_date > :from_date)
 ORDER BY r.room_number;

-- 7. Pending housekeeping tasks
SELECT t.task_id,
       r.room_number,
       t.task_description,
       t.priority,
       t.status,
       t.assigned_date,
       t.due_date,
       s.first_name || ' ' || s.last_name AS assigned_to
  FROM housekeeping_tasks t
  JOIN rooms r ON r.room_id = t.room_id
  LEFT JOIN staff s ON s.staff_id = t.assigned_staff_id
 WHERE t.status IN ('PENDING', 'ASSIGNED', 'IN_PROGRESS')
 ORDER BY CASE t.priority WHEN 'URGENT' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'MEDIUM' THEN 3 ELSE 4 END,
          t.due_date;

-- 8. Staff task completion statistics
SELECT s.staff_id,
       s.staff_code,
       s.first_name || ' ' || s.last_name AS staff_name,
       COUNT(t.task_id)                                             AS total_tasks,
       COUNT(CASE WHEN t.status = 'COMPLETED' THEN 1 END)           AS completed_tasks,
       ROUND(COUNT(CASE WHEN t.status = 'COMPLETED' THEN 1 END) * 100
             / NULLIF(COUNT(t.task_id), 0), 1)                      AS completion_pct
  FROM staff s
  LEFT JOIN housekeeping_tasks t ON t.assigned_staff_id = s.staff_id
 WHERE s.department = 'Housekeeping'
 GROUP BY s.staff_id, s.staff_code, s.first_name, s.last_name
 ORDER BY completion_pct DESC NULLS LAST;

-- 9. Amenities below reorder level
SELECT a.amenity_id,
       a.amenity_name,
       a.unit,
       a.stock_quantity,
       a.reorder_level,
       a.reorder_level - a.stock_quantity AS shortfall,
       a.stock_quantity * a.unit_cost     AS stock_value,
       CASE WHEN a.stock_quantity = 0 THEN 'OUT_OF_STOCK' ELSE 'LOW' END AS alert
  FROM amenities a
 WHERE a.active = 1
   AND a.stock_quantity <= a.reorder_level
 ORDER BY shortfall DESC;

-- 10. Vendor-wise purchase totals
SELECT v.vendor_name,
       COUNT(po.po_id)                                                  AS orders,
       SUM(po.total_amount)                                             AS ordered_value,
       SUM(CASE WHEN po.status = 'RECEIVED' THEN po.total_amount END)   AS received_value,
       COUNT(CASE WHEN po.status IN ('DRAFT', 'PENDING_APPROVAL') THEN 1 END) AS open_orders
  FROM vendors v
  LEFT JOIN purchase_orders po ON po.vendor_id = v.vendor_id
 GROUP BY v.vendor_name
 ORDER BY ordered_value DESC NULLS LAST;

-- 11. Booking trends by month (created vs completed vs cancelled)
SELECT TO_CHAR(booking_date, 'YYYY-MM')                               AS booking_month,
       COUNT(*)                                                       AS bookings,
       COUNT(CASE WHEN status = 'CHECKED_OUT' THEN 1 END)             AS completed,
       COUNT(CASE WHEN status = 'CANCELLED'   THEN 1 END)             AS cancelled,
       SUM(total_amount)                                              AS booking_value
  FROM bookings
 WHERE booking_date >= ADD_MONTHS(TRUNC(SYSDATE, 'MM'), -11)
 GROUP BY TO_CHAR(booking_date, 'YYYY-MM')
 ORDER BY booking_month;

-- 12. Check-ins and check-outs for a selected date
SELECT 'CHECK_IN' AS movement,
       b.booking_ref,
       g.first_name || ' ' || g.last_name AS guest_name,
       r.room_number,
       c.actual_check_in AS moved_at
  FROM check_ins c
  JOIN bookings b ON b.booking_id = c.booking_id
  JOIN guests g   ON g.guest_id = b.guest_id
  JOIN rooms r    ON r.room_id = b.room_id
 WHERE TRUNC(c.actual_check_in) = TRUNC(:from_date)
UNION ALL
SELECT 'CHECK_OUT',
       b.booking_ref,
       g.first_name || ' ' || g.last_name,
       r.room_number,
       c.actual_check_out
  FROM check_ins c
  JOIN bookings b ON b.booking_id = c.booking_id
  JOIN guests g   ON g.guest_id = b.guest_id
  JOIN rooms r    ON r.room_id = b.room_id
 WHERE TRUNC(c.actual_check_out) = TRUNC(:from_date)
 ORDER BY moved_at;

-- ---------------------------------------------------------------------
-- Extra: double-booking audit (must always return zero rows)
-- ---------------------------------------------------------------------
SELECT a.booking_id AS booking_a,
       b.booking_id AS booking_b,
       a.room_id,
       a.check_in_date,
       a.check_out_date
  FROM bookings a
  JOIN bookings b
    ON b.room_id = a.room_id
   AND b.booking_id > a.booking_id
   AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
 WHERE a.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
   AND a.check_in_date  < b.check_out_date
   AND a.check_out_date > b.check_in_date;
