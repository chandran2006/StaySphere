-- =====================================================================
-- StaySphere - package with shared types and user-defined exceptions
-- Oracle 19c. Run before procedures/.
-- ORA-20001 is what the Spring Boot BookingPlsqlGateway maps to 409.
-- =====================================================================

CREATE OR REPLACE PACKAGE pkg_staysphere AS
    /* Raised when a room already has an overlapping active booking. */
    e_room_not_available EXCEPTION;
    PRAGMA EXCEPTION_INIT(e_room_not_available, -20001);

    /* Invoice already exists for this booking. */
    e_duplicate_bill EXCEPTION;
    PRAGMA EXCEPTION_INIT(e_duplicate_bill, -20002);

    /* Stock movement would make the amenity balance negative. */
    e_insufficient_stock EXCEPTION;
    PRAGMA EXCEPTION_INIT(e_insufficient_stock, -20003);

    /* Purchase order is not in a state that allows the action. */
    e_invalid_po_state EXCEPTION;
    PRAGMA EXCEPTION_INIT(e_invalid_po_state, -20004);

    /* Purchase order line collection used by create_purchase_order. */
    TYPE po_line_rec IS RECORD (
        amenity_id NUMBER,
        quantity   NUMBER,
        unit_price NUMBER);

    TYPE po_line_tab IS TABLE OF po_line_rec INDEX BY PLS_INTEGER;
END pkg_staysphere;
/
