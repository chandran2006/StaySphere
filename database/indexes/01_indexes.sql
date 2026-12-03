-- =====================================================================
-- StaySphere - indexes (Oracle 19c)
-- Primary/unique constraints already create their own indexes.
-- These support overlap detection, dashboards, ledgers and reports.
-- =====================================================================

-- Double-booking lookup: room + date range is the hottest query in the system.
CREATE INDEX ix_bookings_room_dates ON bookings (room_id, check_in_date, check_out_date, status);
CREATE INDEX ix_bookings_guest       ON bookings (guest_id, check_in_date DESC);
CREATE INDEX ix_bookings_status_date ON bookings (status, check_in_date);
CREATE INDEX ix_bookings_checkout    ON bookings (check_out_date);

-- Front desk and billing.
CREATE INDEX ix_check_ins_status     ON check_ins (status);
CREATE INDEX ix_bills_status         ON bills (payment_status, generated_at DESC);
CREATE INDEX ix_bills_guest          ON bills (guest_id);
CREATE INDEX ix_payments_bill        ON payments (bill_id, paid_at DESC);
CREATE INDEX ix_payments_paid_at     ON payments (paid_at);

-- Housekeeping.
CREATE INDEX ix_hk_tasks_status      ON housekeeping_tasks (status, priority, due_date);
CREATE INDEX ix_hk_tasks_room        ON housekeeping_tasks (room_id, status);
CREATE INDEX ix_hk_tasks_staff       ON housekeeping_tasks (assigned_staff_id, status);

-- Inventory and procurement.
CREATE INDEX ix_inv_txn_amenity      ON inventory_transactions (amenity_id, created_at DESC);
CREATE INDEX ix_inv_txn_created      ON inventory_transactions (created_at DESC);
CREATE INDEX ix_amenities_stock      ON amenities (stock_quantity, reorder_level);
CREATE INDEX ix_po_status            ON purchase_orders (status, order_date DESC);
CREATE INDEX ix_po_vendor            ON purchase_orders (vendor_id);
CREATE INDEX ix_po_lines_po          ON purchase_order_lines (po_id);
CREATE INDEX ix_po_lines_amenity     ON purchase_order_lines (amenity_id);

-- Maintenance and audit.
CREATE INDEX ix_maint_status         ON maintenance_requests (status, priority);
CREATE INDEX ix_maint_room           ON maintenance_requests (room_id);
CREATE INDEX ix_audit_created        ON audit_logs (created_at DESC);
CREATE INDEX ix_audit_user_action    ON audit_logs (username, action);
CREATE INDEX ix_audit_entity         ON audit_logs (entity_type, entity_id);

-- Guests and rooms.
CREATE INDEX ix_guests_phone         ON guests (phone);
CREATE INDEX ix_guests_name          ON guests (last_name, first_name);
CREATE INDEX ix_rooms_status         ON rooms (status, room_type_id);
CREATE INDEX ix_rooms_type_floor     ON rooms (room_type_id, floor_number);

-- Confirm the indexes were created.
-- SELECT index_name, table_name, column_name FROM user_ind_columns ORDER BY table_name, index_name;
