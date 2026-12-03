-- =====================================================================
-- StaySphere - sequences (Oracle 19c)
-- Each sequence matches a JPA @SequenceGenerator allocationSize = 1.
-- Run this before schema/sample data.
-- =====================================================================

CREATE SEQUENCE seq_roles               START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_users               START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_room_types          START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_rooms               START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_guests              START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_seasonal_tariffs    START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_staff               START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_bookings            START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_check_ins           START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_bills               START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_bill_lines          START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_payments            START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_housekeeping_tasks  START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_amenities           START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_inventory_transactions START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_vendors             START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_purchase_orders     START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_po_lines            START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_maintenance_requests START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_audit_logs          START WITH 1 INCREMENT BY 1 NOCACHE;

-- Verify
-- SELECT sequence_name, last_number FROM user_sequences ORDER BY sequence_name;
