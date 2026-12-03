-- =====================================================================
-- StaySphere - OPTIONAL trigger: write the inventory ledger from SQL
--
-- DO NOT install this trigger when the Spring Boot application records
-- stock movements itself (default mode): InventoryService already
-- inserts INVENTORY_TRANSACTIONS rows, so enabling this would duplicate
-- every movement. Enable it only for a pure-SQL/PL/SQL deployment where
-- UPDATE_AMENITY_STOCK is not used and stock is maintained by hand:
--
--   @05_optional_stock_ledger.sql
--   ALTER TRIGGER trg_amenities_stock_ledger ENABLE;
--
-- Disable again with:
--   ALTER TRIGGER trg_amenities_stock_ledger DISABLE;
-- =====================================================================

CREATE OR REPLACE TRIGGER trg_amenities_stock_ledger
AFTER UPDATE OF stock_quantity ON amenities
FOR EACH ROW
WHEN (NEW.stock_quantity <> OLD.stock_quantity)
DECLARE
    v_type inventory_transactions.txn_type%TYPE;
    v_qty  NUMBER(10,2);
BEGIN
    IF :NEW.stock_quantity > :OLD.stock_quantity THEN
        v_type := 'STOCK_IN';
        v_qty  := :NEW.stock_quantity - :OLD.stock_quantity;
    ELSE
        v_type := 'ADJUSTMENT';
        v_qty  := :OLD.stock_quantity - :NEW.stock_quantity;
    END IF;

    INSERT INTO inventory_transactions (
        txn_id, amenity_id, txn_type, quantity, unit_cost, balance_after,
        reference_type, notes, created_by, created_at)
    VALUES (
        seq_inventory_transactions.NEXTVAL, :NEW.amenity_id, v_type, v_qty,
        :NEW.unit_cost, :NEW.stock_quantity, 'TRIGGER',
        'Recorded by trg_amenities_stock_ledger', 'DB_TRIGGER', SYSTIMESTAMP);
END;
/

ALTER TRIGGER trg_amenities_stock_ledger DISABLE;
