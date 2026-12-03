-- =====================================================================
-- StaySphere - triggers (Oracle 19c)
-- Audit trail, timestamp maintenance and non-negative stock guard.
--
-- Ownership note: the Spring Boot services are the default writers of
-- inventory_transactions (see InventoryService). The optional ledger
-- trigger in 05_optional_stock_ledger.sql is therefore NOT installed by
-- default - installing it alongside the Java service would double-book
-- stock movements. See docs/database/README.md (ownership matrix).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Audit important booking changes
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_bookings_audit
AFTER INSERT OR UPDATE OF status, check_in_date, check_out_date ON bookings
FOR EACH ROW
DECLARE
    v_action   VARCHAR2(60);
    v_details  CLOB;
BEGIN
    IF INSERTING THEN
        v_action := 'BOOKING_CREATED';
        v_details := 'Booking ' || :NEW.booking_ref || ' created for room ' || :NEW.room_id
                     || ' from ' || TO_CHAR(:NEW.check_in_date, 'YYYY-MM-DD')
                     || ' to ' || TO_CHAR(:NEW.check_out_date, 'YYYY-MM-DD')
                     || ' total ' || :NEW.total_amount;
    ELSE
        v_action := 'BOOKING_STATUS_CHANGE';
        v_details := 'Booking ' || :NEW.booking_ref || ' status ' || :OLD.status || ' -> ' || :NEW.status;
    END IF;

    INSERT INTO audit_logs (audit_id, username, action, entity_type, entity_id, details, created_at)
    VALUES (seq_audit_logs.NEXTVAL, 'DB_TRIGGER', v_action, 'BOOKING', TO_CHAR(:NEW.booking_id), v_details, SYSTIMESTAMP);
END;
/

-- ---------------------------------------------------------------------
-- 2. Update booking timestamps
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_bookings_touch
BEFORE UPDATE ON bookings
FOR EACH ROW
BEGIN
    :NEW.updated_at := SYSTIMESTAMP;
END;
/

-- ---------------------------------------------------------------------
-- 3. Guard amenity stock + refresh last_updated
--    Negative stock is impossible even for ad-hoc SQL updates.
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_amenities_guard
BEFORE UPDATE OF stock_quantity ON amenities
FOR EACH ROW
BEGIN
    IF :NEW.stock_quantity < 0 THEN
        raise_application_error(-20003, 'Stock cannot become negative for amenity ' || :NEW.amenity_id);
    END IF;
    :NEW.last_updated := SYSTIMESTAMP;
END;
/

-- ---------------------------------------------------------------------
-- 4. Purchase order timestamps + audit of approvals
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_po_touch
BEFORE UPDATE ON purchase_orders
FOR EACH ROW
BEGIN
    :NEW.updated_at := SYSTIMESTAMP;
END;
/

CREATE OR REPLACE TRIGGER trg_po_audit
AFTER UPDATE OF status ON purchase_orders
FOR EACH ROW
WHEN (NEW.status <> OLD.status)
BEGIN
    INSERT INTO audit_logs (audit_id, username, action, entity_type, entity_id, details, created_at)
    VALUES (seq_audit_logs.NEXTVAL, 'DB_TRIGGER', 'PURCHASE_ORDER_' || :NEW.status,
            'PURCHASE_ORDER', TO_CHAR(:NEW.po_id),
            'Order ' || :NEW.po_number || ' status ' || :OLD.status || ' -> ' || :NEW.status,
            SYSTIMESTAMP);
END;
/

-- ---------------------------------------------------------------------
-- 5. User activation audit
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_users_audit
AFTER UPDATE OF active ON users
FOR EACH ROW
WHEN (NEW.active <> OLD.active)
BEGIN
    INSERT INTO audit_logs (audit_id, username, action, entity_type, entity_id, details, created_at)
    VALUES (seq_audit_logs.NEXTVAL, 'DB_TRIGGER', 'USER_STATUS_CHANGE',
            'USER', TO_CHAR(:NEW.user_id),
            'Account ' || :NEW.username || ' active ' || :OLD.active || ' -> ' || :NEW.active,
            SYSTIMESTAMP);
END;
/

-- Recompile/verify
-- SELECT trigger_name, status FROM user_triggers WHERE trigger_name LIKE 'TRG_%';
