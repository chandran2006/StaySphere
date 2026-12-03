-- =====================================================================
-- StaySphere - sample data (Oracle 19c)
-- Realistic Ooty hotel data: 4 room types, exactly 120 rooms,
-- 20 guests, 10 staff, 12 amenities, 5 vendors, 4 seasonal rules,
-- historical/in-house/future bookings, invoices, payments,
-- housekeeping tasks, maintenance and purchase orders.
--
-- Development credentials (BCrypt hash of StaySphere@123):
--   admin / reception / housekeeping / purchase
-- These are demo accounts only - never use them in production.
-- Run after schema/, sequences/ and views/.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Roles
-- ---------------------------------------------------------------------
INSERT INTO roles (role_id, role_name, description) VALUES (seq_roles.NEXTVAL, 'ADMIN', 'Full hotel administration, approvals, users and audit');
INSERT INTO roles (role_id, role_name, description) VALUES (seq_roles.NEXTVAL, 'RECEPTION', 'Guests, reservations, check-in/out and billing');
INSERT INTO roles (role_id, role_name, description) VALUES (seq_roles.NEXTVAL, 'HOUSEKEEPING', 'Cleaning tasks, room readiness and maintenance reporting');
INSERT INTO roles (role_id, role_name, description) VALUES (seq_roles.NEXTVAL, 'PURCHASE', 'Amenities, vendors, purchase orders and receiving');

-- ---------------------------------------------------------------------
-- Users (demo only). Hash generated with BCrypt cost 10.
-- ---------------------------------------------------------------------
INSERT INTO users (user_id, username, email, password_hash, full_name, phone, active)
VALUES (seq_users.NEXTVAL, 'admin', 'admin@staysphere.local',
        '$2a$10$deWjnlnMlKrC6Q/SR8dl6ej1sWSnj8nfmWSBRMIhNDgy2zh5TIJLe',
        'Arjun Menon', '9845001001', 1);

INSERT INTO users (user_id, username, email, password_hash, full_name, phone, active)
VALUES (seq_users.NEXTVAL, 'reception', 'reception@staysphere.local',
        '$2a$10$deWjnlnMlKrC6Q/SR8dl6ej1sWSnj8nfmWSBRMIhNDgy2zh5TIJLe',
        'Divya Raghavan', '9845001002', 1);

INSERT INTO users (user_id, username, email, password_hash, full_name, phone, active)
VALUES (seq_users.NEXTVAL, 'housekeeping', 'housekeeping@staysphere.local',
        '$2a$10$deWjnlnMlKrC6Q/SR8dl6ej1sWSnj8nfmWSBRMIhNDgy2zh5TIJLe',
        'Lakshmi Devi', '9845001003', 1);

INSERT INTO users (user_id, username, email, password_hash, full_name, phone, active)
VALUES (seq_users.NEXTVAL, 'purchase', 'purchase@staysphere.local',
        '$2a$10$deWjnlnMlKrC6Q/SR8dl6ej1sWSnj8nfmWSBRMIhNDgy2zh5TIJLe',
        'Ravi Kumar', '9845001004', 1);

INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r WHERE u.username = 'admin' AND r.role_name = 'ADMIN';
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r WHERE u.username = 'reception' AND r.role_name = 'RECEPTION';
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r WHERE u.username = 'housekeeping' AND r.role_name = 'HOUSEKEEPING';
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r WHERE u.username = 'purchase' AND r.role_name = 'PURCHASE';

-- ---------------------------------------------------------------------
-- Room types (sample base tariffs in INR per night)
-- ---------------------------------------------------------------------
INSERT INTO room_types (room_type_id, type_name, description, base_tariff, max_capacity, amenities)
VALUES (seq_room_types.NEXTVAL, 'Standard', 'Comfortable garden-view room with queen bed', 3500.00, 2,
        'Wi-Fi, TV, hot water, tea/coffee kit, daily housekeeping');
INSERT INTO room_types (room_type_id, type_name, description, base_tariff, max_capacity, amenities)
VALUES (seq_room_types.NEXTVAL, 'Deluxe', 'Valley-view room with balcony and seating', 5500.00, 3,
        'Wi-Fi, TV, balcony, mini bar, room service, daily housekeeping');
INSERT INTO room_types (room_type_id, type_name, description, base_tariff, max_capacity, amenities)
VALUES (seq_room_types.NEXTVAL, 'Premium', 'Spacious family room with sitting area', 7500.00, 4,
        'Wi-Fi, smart TV, balcony, mini bar, bathtub, room service');
INSERT INTO room_types (room_type_id, type_name, description, base_tariff, max_capacity, amenities)
VALUES (seq_room_types.NEXTVAL, 'Suite', 'Two-room suite with living area and fireplace', 11000.00, 6,
        'Wi-Fi, smart TV, living room, fireplace, bathtub, butler service');

-- ---------------------------------------------------------------------
-- Exactly 120 rooms
-- Standard 60 (floors 1-3), Deluxe 36 (floor 4 + 16 on floor 5),
-- Premium 18 (4 on floor 5 + 14 on floor 6), Suite 6 (floor 6).
-- Room numbers are floor*100 + position: 101..120, 201..220, ... 601..620.
-- ---------------------------------------------------------------------
DECLARE
    v_type_name  room_types.type_name%TYPE;
    v_type_id    room_types.room_type_id%TYPE;
    v_capacity   NUMBER;
    v_tariff     NUMBER;
BEGIN
    FOR f IN 1 .. 6 LOOP
        FOR n IN 1 .. 20 LOOP
            IF f <= 3 THEN
                v_type_name := 'Standard';
            ELSIF f = 4 THEN
                v_type_name := 'Deluxe';
            ELSIF f = 5 THEN
                v_type_name := CASE WHEN n <= 16 THEN 'Deluxe' ELSE 'Premium' END;
            ELSE
                v_type_name := CASE WHEN n <= 14 THEN 'Premium' ELSE 'Suite' END;
            END IF;

            SELECT room_type_id, max_capacity, base_tariff
              INTO v_type_id, v_capacity, v_tariff
              FROM room_types
             WHERE type_name = v_type_name;

            INSERT INTO rooms (room_id, room_number, room_type_id, floor_number, max_capacity, tariff, status, notes)
            VALUES (seq_rooms.NEXTVAL, TO_CHAR(f * 100 + n), v_type_id, f, v_capacity, v_tariff, 'AVAILABLE',
                    CASE WHEN f = 6 THEN 'Top floor - quiet zone' ELSE NULL END);
        END LOOP;
    END LOOP;
END;
/

-- ---------------------------------------------------------------------
-- 20 guests
-- ---------------------------------------------------------------------
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Aarav',    'Sharma',   'aarav.sharma@example.com',    '9845012001', '12 Fern Hill Road, Ooty',        'AADHAAR',         '4821 7712 9901');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Meera',    'Krishnan', 'meera.krishnan@example.com',  '9845012002', '4 Charring Cross, Ooty',          'PASSPORT',        'P4821991');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Rohit',    'Verma',    'rohit.verma@example.com',     '9845012003', '88 Elk Hill, Ooty',               'DRIVING_LICENSE', 'TN43 20190001234');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Ananya',   'Iyer',     'ananya.iyer@example.com',     '9845012004', '7 Rose Garden, Ooty',             'AADHAAR',         '5512 8890 4412');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Vikram',   'Nair',     'vikram.nair@example.com',     '9845012005', '22 Coonoor Road, Ooty',           'VOTER_ID',        'TN/03/2019/001234');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Priya',    'Raman',    'priya.raman@example.com',     '9845012006', '5 Botanical Garden Road, Ooty',   'AADHAAR',         '7712 3345 8890');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Karthik',  'Subramani','karthik.s@example.com',       '9845012007', '31 Lake Road, Ooty',              'DRIVING_LICENSE', 'TN43 20180005678');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Sneha',    'Pillai',   'sneha.pillai@example.com',    '9845012008', '9 Havelock Road, Ooty',           'PASSPORT',        'P7712345');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Rahul',    'Menon',    'rahul.menon@example.com',     '9845012009', '18 Club Road, Ooty',              'AADHAAR',         '9901 2234 5567');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Kavya',    'Reddy',    'kavya.reddy@example.com',     '9845012010', '45 Mysore Road, Ooty',            'VOTER_ID',        'TN/03/2020/004567');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Sanjay',   'Gupta',    'sanjay.gupta@example.com',    '9845012011', '3 Commercial Road, Ooty',         'AADHAAR',         '3345 6678 1123');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Nithya',   'Balan',    'nithya.balan@example.com',    '9845012012', '56 Fingerpost, Ooty',             'PASSPORT',        'P3399881');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Aditya',   'Kapoor',   'aditya.kapoor@example.com',   '9845012013', '11 St Marys Hill, Ooty',          'DRIVING_LICENSE', 'KA03 20170009876');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Deepa',    'Sundaram', 'deepa.sundaram@example.com',  '9845012014', '27 Wellington Road, Ooty',        'AADHAAR',         '6654 3321 7789');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Harish',   'Patel',    'harish.patel@example.com',    '9845012015', '2 Charing Cross, Ooty',           'VOTER_ID',        'TN/03/2016/008899');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Lavanya',  'Mohan',    'lavanya.mohan@example.com',   '9845012016', '64 Ooty-Coonoor Road',            'AADHAAR',         '2234 5567 8890');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Manoj',    'Thomas',   'manoj.thomas@example.com',    '9845012017', '8 Davisdale, Ooty',               'PASSPORT',        'P1122334');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Pooja',    'Bhat',     'pooja.bhat@example.com',      '9845012018', '39 Kandal Cross, Ooty',           'AADHAAR',         '8890 1234 6677');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Suresh',   'Gowda',    'suresh.gowda@example.com',    '9845012019', '15 Selbourne Road, Ooty',         'DRIVING_LICENSE', 'KA05 20150004567');
INSERT INTO guests (guest_id, first_name, last_name, email, phone, address, id_proof_type, id_proof_number) VALUES
 (seq_guests.NEXTVAL, 'Ritu',     'Agarwal',  'ritu.agarwal@example.com',    '9845012020', '77 Bombay Castle Road, Ooty',     'AADHAAR',         '5567 9901 2234');

-- ---------------------------------------------------------------------
-- Seasonal tariffs (sample business rules, configurable)
-- Festival wraps the year end, so it must sort before Winter/Normal.
-- ---------------------------------------------------------------------
INSERT INTO seasonal_tariffs (tariff_id, season_code, season_name, start_month, start_day, end_month, end_day, multiplier, description, active, display_order)
VALUES (seq_seasonal_tariffs.NEXTVAL, 'FESTIVAL', 'Holiday / Festival Season', 12, 20, 1, 5, 1.75, 'Christmas and New Year peak', 1, 10);
INSERT INTO seasonal_tariffs (tariff_id, season_code, season_name, start_month, start_day, end_month, end_day, multiplier, description, active, display_order)
VALUES (seq_seasonal_tariffs.NEXTVAL, 'WINTER', 'Winter Season', 11, 15, 2, 28, 1.20, 'Cool hill-station winter', 1, 20);
INSERT INTO seasonal_tariffs (tariff_id, season_code, season_name, start_month, start_day, end_month, end_day, multiplier, description, active, display_order)
VALUES (seq_seasonal_tariffs.NEXTVAL, 'SUMMER', 'Summer Peak Season', 4, 1, 6, 30, 1.50, 'April-June family season', 1, 30);
INSERT INTO seasonal_tariffs (tariff_id, season_code, season_name, start_month, start_day, end_month, end_day, multiplier, description, active, display_order)
VALUES (seq_seasonal_tariffs.NEXTVAL, 'NORMAL', 'Normal Season', 1, 1, 12, 31, 1.00, 'Base tariff for the rest of the year', 1, 100);

-- ---------------------------------------------------------------------
-- 10 staff members; HK-001 is linked to the housekeeping login.
-- ---------------------------------------------------------------------
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'HK-001', 'Lakshmi', 'Devi',      '9845023001', 'lakshmi.devi@staysphere.local',      'Housekeeping Supervisor', 'Housekeeping', 'Morning', DATE '2022-03-14', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'HK-002', 'Selvi',   'Murugan',   '9845023002', 'selvi.murugan@staysphere.local',     'Room Attendant',          'Housekeeping', 'Morning', DATE '2023-01-09', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'HK-003', 'Rani',    'Kannan',    '9845023003', 'rani.kannan@staysphere.local',       'Room Attendant',          'Housekeeping', 'Evening', DATE '2023-06-19', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'HK-004', 'Mala',    'Sekar',     '9845023004', 'mala.sekar@staysphere.local',        'Laundry Attendant',       'Housekeeping', 'General', DATE '2024-02-05', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'FO-001', 'Divya',   'Raghavan',  '9845023005', 'divya.raghavan@staysphere.local',    'Front Office Supervisor', 'Front Office', 'General', DATE '2021-11-22', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'FO-002', 'Naveen',  'Prasad',    '9845023006', 'naveen.prasad@staysphere.local',     'Front Desk Agent',        'Front Office', 'Night',   DATE '2024-07-01', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'MT-001', 'Balu',    'Rajan',     '9845023007', 'balu.rajan@staysphere.local',        'Maintenance Technician',  'Maintenance',  'General', DATE '2022-08-30', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'MT-002', 'Ganesh',  'Kumar',     '9845023008', 'ganesh.kumar@staysphere.local',      'Electrician',             'Maintenance',  'Morning', DATE '2023-10-10', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'PR-001', 'Ravi',    'Kumar',     '9845023009', 'ravi.kumar@staysphere.local',        'Purchase Officer',        'Purchase',     'General', DATE '2021-05-17', 1);
INSERT INTO staff (staff_id, staff_code, first_name, last_name, phone, email, designation, department, shift, joined_on, active) VALUES
 (seq_staff.NEXTVAL, 'PR-002', 'Anbu',    'Selvan',    '9845023010', 'anbu.selvan@staysphere.local',       'Store Keeper',            'Purchase',     'Morning', DATE '2024-01-15', 1);

UPDATE staff SET user_id = (SELECT user_id FROM users WHERE username = 'housekeeping') WHERE staff_code = 'HK-001';

-- ---------------------------------------------------------------------
-- 12 amenities
-- ---------------------------------------------------------------------
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Bath Soap',        'pcs',   420, 100, 18.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Shampoo',          'pcs',   260,  80, 24.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Conditioner',      'pcs',    75,  80, 26.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Bath Towel',       'pcs',   300, 120, 145.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Hand Towel',       'pcs',   180,  100, 65.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Toilet Paper',     'rolls', 540, 150, 12.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Toothbrush Kit',   'kits',   95,  100, 22.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Cleaning Liquid',  'litre',  48,   20, 190.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Bedsheet',         'pcs',   240,   80, 850.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Pillow Cover',     'pcs',   310,  100, 120.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Floor Cleaner',    'litre',   0,   15, 210.00);
INSERT INTO amenities (amenity_id, amenity_name, unit, stock_quantity, reorder_level, unit_cost) VALUES (seq_amenities.NEXTVAL, 'Room Freshener',   'pcs',    36,   40, 95.00);

-- Opening stock ledger (mirrors the stock quantities above).
INSERT INTO inventory_transactions (txn_id, amenity_id, txn_type, quantity, unit_cost, balance_after, reference_type, notes, created_by)
SELECT seq_inventory_transactions.NEXTVAL, a.amenity_id, 'STOCK_IN', a.stock_quantity, a.unit_cost,
       a.stock_quantity, 'OPENING', 'Opening stock loaded with sample data', 'SYSTEM'
  FROM amenities a
 WHERE a.stock_quantity > 0;

-- ---------------------------------------------------------------------
-- 5 vendors
-- ---------------------------------------------------------------------
INSERT INTO vendors (vendor_id, vendor_name, contact_person, phone, email, address, status) VALUES
 (seq_vendors.NEXTVAL, 'Nilgiri Hospitality Supplies', 'Prakash Rao',  '9845044001', 'sales@nilgirisupplies.example', 'Industrial Estate, Ooty', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_name, contact_person, phone, email, address, status) VALUES
 (seq_vendors.NEXTVAL, 'Blue Hills Linens',            'Sundari Devi', '9845044002', 'orders@bluehillslinens.example', 'Coonoor Road, Ooty', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_name, contact_person, phone, email, address, status) VALUES
 (seq_vendors.NEXTVAL, 'Coimbatore Cleaning Mart',     'Mohan Raj',    '9845044003', 'mohan@ccleaningmart.example', 'Gandhipuram, Coimbatore', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_name, contact_person, phone, email, address, status) VALUES
 (seq_vendors.NEXTVAL, 'Ooty Eco Amenities',           'Fathima Beevi','9845044004', 'hello@ootyecoamenities.example', 'Charing Cross, Ooty', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_name, contact_person, phone, email, address, status) VALUES
 (seq_vendors.NEXTVAL, 'Metro Guest Comforts',         'Vijay Anand',  '9845044005', 'vijay@metrocomforts.example', 'Mettupalayam Road, Coimbatore', 'INACTIVE');

COMMIT;

-- ---------------------------------------------------------------------
-- Historical stays: 18 completed reservations with check-ins, invoices
-- and payments spread across the previous five months.
-- ---------------------------------------------------------------------
DECLARE
    v_guest_id  NUMBER;
    v_room_id   NUMBER;
    v_type      room_types.type_name%TYPE;
    v_season    VARCHAR2(20);
    v_nightly   NUMBER;
    v_ci        DATE;
    v_co        DATE;
    v_nights    NUMBER;
    v_subtotal  NUMBER;
    v_tax       NUMBER;
    v_grand     NUMBER;
    v_paid      NUMBER;
    v_booking   NUMBER;
    v_bill      NUMBER;
    v_ref       VARCHAR2(20);
BEGIN
    FOR i IN 1 .. 18 LOOP
        v_guest_id := i;
        v_room_id  := 1 + MOD(i * 7, 120);
        SELECT rt.type_name INTO v_type
          FROM rooms r JOIN room_types rt ON rt.room_type_id = r.room_type_id
         WHERE r.room_id = v_room_id;

        v_ci := TRUNC(SYSDATE) - (i * 9);
        v_co := v_ci + (1 + MOD(i, 4));
        v_nights := v_co - v_ci;

        -- Price every night with the configured seasonal multiplier so the
        -- seeded snapshot matches BookingService / BOOK_ROOM pricing.
        v_subtotal := 0;
        FOR d IN 0 .. v_nights - 1 LOOP
            v_subtotal := v_subtotal + calculate_seasonal_tariff(v_room_id, v_ci + d);
        END LOOP;
        v_nightly := ROUND(v_subtotal / v_nights, 2);

        SELECT season_code INTO v_season
          FROM seasonal_tariffs
         WHERE active = 1
           AND CASE
                 WHEN start_month <= end_month THEN
                   CASE WHEN TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) BETWEEN start_month * 100 + start_day
                                      AND end_month * 100 + end_day THEN 1 ELSE 0 END
                 ELSE
                   CASE WHEN TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) >= start_month * 100 + start_day
                          OR TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) <= end_month * 100 + end_day
                        THEN 1 ELSE 0 END
               END = 1
         ORDER BY display_order
         FETCH FIRST 1 ROWS ONLY;
        v_tax := ROUND(v_subtotal * 0.12, 2);
        v_grand := v_subtotal + v_tax;
        v_paid := CASE WHEN MOD(i, 4) = 0 THEN ROUND(v_grand * 0.5, 2) ELSE v_grand END;

        v_booking := seq_bookings.NEXTVAL;
        v_ref := 'SS-' || TO_CHAR(v_ci - 3, 'YYYYMMDD') || '-' || LPAD(i, 4, '0');

        INSERT INTO bookings (
            booking_id, booking_ref, guest_id, room_id, booked_by, booking_date,
            check_in_date, check_out_date, adults, children, status,
            nightly_tariff, nights, total_amount, season_code, created_at, updated_at)
        VALUES (
            v_booking, v_ref, v_guest_id, v_room_id, 2, v_ci - 3, v_ci, v_co,
            2, MOD(i, 3), 'CHECKED_OUT', v_nightly, v_nights, v_subtotal, v_season,
            SYSTIMESTAMP - (i * 9), SYSTIMESTAMP - (i * 9));

        INSERT INTO check_ins (check_in_id, booking_id, actual_check_in, actual_check_out, status, handled_by, id_verified, notes)
        VALUES (seq_check_ins.NEXTVAL, v_booking, v_ci + 14/24, v_co + 11/24, 'CHECKED_OUT', 2, 1, 'Identity verified at arrival');

        v_bill := seq_bills.NEXTVAL;
        INSERT INTO bills (
            bill_id, bill_number, booking_id, guest_id, check_in_id,
            room_charges, additional_services, food_charges, subtotal, tax_rate, tax_amount,
            discount, grand_total, amount_paid, balance_due, payment_status, generated_at, generated_by)
        VALUES (
            v_bill, 'INV' || TO_CHAR(v_co, 'YYMMDD') || LPAD(v_bill, 5, '0'), v_booking, v_guest_id,
            (SELECT check_in_id FROM check_ins WHERE booking_id = v_booking),
            v_subtotal, 0, 0, v_subtotal, 0.12, v_tax, 0, v_grand, v_paid,
            v_grand - v_paid, CASE WHEN v_paid >= v_grand THEN 'PAID' ELSE 'PARTIALLY_PAID' END,
            v_co + 11/24, 2);

        INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
        VALUES (seq_bill_lines.NEXTVAL, v_bill, 'ROOM',
                'Room ' || (SELECT room_number FROM rooms WHERE room_id = v_room_id) || ' (' || v_type || ') - ' || v_nights || ' night(s)',
                v_nights, v_nightly, v_subtotal);
        INSERT INTO bill_lines (bill_line_id, bill_id, line_type, description, quantity, unit_price, line_total)
        VALUES (seq_bill_lines.NEXTVAL, v_bill, 'TAX', 'GST @ 12%', 1, v_tax, v_tax);

        INSERT INTO payments (payment_id, bill_id, amount, method, reference_no, paid_at, received_by, notes)
        VALUES (seq_payments.NEXTVAL, v_bill, v_paid,
                CASE MOD(i, 4) WHEN 0 THEN 'UPI' WHEN 1 THEN 'CARD' WHEN 2 THEN 'CASH' ELSE 'BANK_TRANSFER' END,
                CASE WHEN MOD(i, 4) = 0 THEN 'UPI-' || TO_CHAR(v_co, 'YYMMDD') || '-' || i ELSE NULL END,
                v_co + 11/24, 2, 'Settled at departure');
    END LOOP;
END;
/

-- ---------------------------------------------------------------------
-- In-house guests, today's arrivals/departures and future reservations.
-- Tariffs are priced per night from the seasonal rules, and references use
-- the same SS-YYYYMMDD-XXXX shape the application generates.
DECLARE
    TYPE fixture_rec IS RECORD (
        guest_id         NUMBER,
        room_id          NUMBER,
        start_offset     NUMBER,
        nights           NUMBER,
        adults           NUMBER,
        children         NUMBER,
        status           VARCHAR2(20),
        special_requests VARCHAR2(200),
        booking_offset   NUMBER);
    TYPE fixture_tab IS TABLE OF fixture_rec INDEX BY PLS_INTEGER;
    f         fixture_tab;
    v_ci      DATE;
    v_co      DATE;
    v_bdate   DATE;
    v_total   NUMBER;
    v_nightly NUMBER;
    v_season  VARCHAR2(20);
BEGIN
    -- fixture_rec(guest, room, start offset, nights, adults, children, status, requests, booking offset)
    f(1)  := fixture_rec(1,  5,  -1, 3, 2, 0, 'CHECKED_IN', 'High floor requested', -2);
    f(2)  := fixture_rec(2,  25, -1, 2, 2, 1, 'CHECKED_IN', NULL, -1);
    f(3)  := fixture_rec(3,  45, 0,  3, 3, 1, 'CHECKED_IN', 'Extra bed', -1);
    f(4)  := fixture_rec(4,  6,  0,  2, 2, 0, 'CONFIRMED', 'Early arrival 9am', 0);
    f(5)  := fixture_rec(5,  26, 0,  3, 2, 0, 'CONFIRMED', NULL, 0);
    f(6)  := fixture_rec(6,  46, 0,  1, 2, 2, 'CONFIRMED', 'Cot for child', 0);
    f(7)  := fixture_rec(7,  7,  -2, 2, 2, 0, 'CHECKED_IN', NULL, -3);
    f(8)  := fixture_rec(8,  27, -2, 2, 2, 0, 'CHECKED_IN', NULL, -2);
    f(9)  := fixture_rec(9,  35, 5,  3, 2, 0, 'CONFIRMED', NULL, 0);
    f(10) := fixture_rec(10, 52, 10, 2, 2, 2, 'CONFIRMED', 'Balcony room', 0);
    f(11) := fixture_rec(11, 65, 20, 2, 4, 2, 'PENDING', 'Awaiting advance payment', 0);

    FOR i IN 1 .. f.COUNT LOOP
        v_ci    := TRUNC(SYSDATE) + f(i).start_offset;
        v_co    := v_ci + f(i).nights;
        v_bdate := TRUNC(SYSDATE) + f(i).booking_offset;
        v_total := 0;
        FOR d IN 0 .. f(i).nights - 1 LOOP
            v_total := v_total + calculate_seasonal_tariff(f(i).room_id, v_ci + d);
        END LOOP;
        v_nightly := ROUND(v_total / f(i).nights, 2);

        SELECT season_code INTO v_season
          FROM seasonal_tariffs
         WHERE active = 1
           AND CASE
                 WHEN start_month <= end_month THEN
                   CASE WHEN TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) BETWEEN start_month * 100 + start_day
                                      AND end_month * 100 + end_day THEN 1 ELSE 0 END
                 ELSE
                   CASE WHEN TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) >= start_month * 100 + start_day
                          OR TO_NUMBER(TO_CHAR(v_ci, 'MMDD')) <= end_month * 100 + end_day
                        THEN 1 ELSE 0 END
               END = 1
         ORDER BY display_order
         FETCH FIRST 1 ROWS ONLY;

        INSERT INTO bookings (
            booking_id, booking_ref, guest_id, room_id, booked_by, booking_date,
            check_in_date, check_out_date, adults, children, status,
            nightly_tariff, nights, total_amount, season_code, special_requests)
        VALUES (
            seq_bookings.NEXTVAL,
            'SS-' || TO_CHAR(v_bdate, 'YYYYMMDD') || '-' || LPAD(9000 + i, 4, '0'),
            f(i).guest_id, f(i).room_id, 2, v_bdate, v_ci, v_co,
            f(i).adults, f(i).children, f(i).status,
            v_nightly, f(i).nights, v_total, v_season, f(i).special_requests);
    END LOOP;
END;
/

-- Check-in rows for the five in-house bookings.
INSERT INTO check_ins (check_in_id, booking_id, actual_check_in, status, handled_by, id_verified, notes)
SELECT seq_check_ins.NEXTVAL, b.booking_id, CAST(b.check_in_date AS TIMESTAMP) + INTERVAL '14' HOUR,
       'CHECKED_IN', 2, 1, 'In-house guest'
  FROM bookings b
 WHERE b.status = 'CHECKED_IN';

-- Today's departures are already in house; keep their rooms occupied.
UPDATE rooms SET status = 'OCCUPIED' WHERE room_id IN (5, 25, 45, 7, 27);
UPDATE rooms SET status = 'RESERVED' WHERE room_id IN (6, 26, 46);
UPDATE rooms SET status = 'CLEANING' WHERE room_id IN (10, 30);
UPDATE rooms SET status = 'MAINTENANCE' WHERE room_id = 50;
UPDATE rooms SET status = 'OUT_OF_SERVICE' WHERE room_id = 55;

-- ---------------------------------------------------------------------
-- Housekeeping tasks
-- ---------------------------------------------------------------------
INSERT INTO housekeeping_tasks (task_id, room_id, assigned_staff_id, task_description, priority, status, assigned_date, due_date, created_by, notes)
SELECT seq_housekeeping_tasks.NEXTVAL, 10, s.staff_id, 'Post check-out deep cleaning', 'HIGH', 'IN_PROGRESS',
       TRUNC(SYSDATE), TRUNC(SYSDATE), 2, 'Guest departed this morning'
  FROM staff s WHERE s.staff_code = 'HK-001';
INSERT INTO housekeeping_tasks (task_id, room_id, assigned_staff_id, task_description, priority, status, assigned_date, due_date, created_by)
SELECT seq_housekeeping_tasks.NEXTVAL, 30, s.staff_id, 'Daily room cleaning and linen change', 'MEDIUM', 'PENDING',
       TRUNC(SYSDATE), TRUNC(SYSDATE), 2
  FROM staff s WHERE s.staff_code = 'HK-002';
INSERT INTO housekeeping_tasks (task_id, room_id, assigned_staff_id, task_description, priority, status, assigned_date, due_date, completion_date, created_by)
SELECT seq_housekeeping_tasks.NEXTVAL, 12, s.staff_id, 'Bathroom deep clean', 'LOW', 'COMPLETED',
       TRUNC(SYSDATE) - 1, TRUNC(SYSDATE) - 1, SYSTIMESTAMP - INTERVAL '6' HOUR, 2
  FROM staff s WHERE s.staff_code = 'HK-003';
INSERT INTO housekeeping_tasks (task_id, room_id, assigned_staff_id, task_description, priority, status, assigned_date, due_date, created_by)
VALUES (seq_housekeeping_tasks.NEXTVAL, 55, NULL, 'Carpet replacement - room blocked', 'URGENT', 'PENDING',
        TRUNC(SYSDATE), TRUNC(SYSDATE) + 3, 1);

-- ---------------------------------------------------------------------
-- Maintenance
-- ---------------------------------------------------------------------
INSERT INTO maintenance_requests (request_id, room_id, issue_description, priority, status, reported_by, reported_at)
VALUES (seq_maintenance_requests.NEXTVAL, 50, 'Air conditioner not cooling; compressor noise', 'HIGH', 'OPEN', 3, SYSTIMESTAMP - INTERVAL '1' DAY);
INSERT INTO maintenance_requests (request_id, room_id, issue_description, priority, status, reported_by, reported_at, resolved_at, resolution_notes)
VALUES (seq_maintenance_requests.NEXTVAL, 12, 'Leaking bathroom tap', 'MEDIUM', 'RESOLVED', 3, SYSTIMESTAMP - INTERVAL '3' DAY,
        SYSTIMESTAMP - INTERVAL '2' DAY, 'Washer replaced by MT-001');

COMMIT;

-- ---------------------------------------------------------------------
-- Purchase orders (one draft, one awaiting approval, one ordered)
-- ---------------------------------------------------------------------
DECLARE
    v_vendor NUMBER;
    v_po     NUMBER;
    v_amenity NUMBER;
BEGIN
    SELECT vendor_id INTO v_vendor FROM vendors WHERE vendor_name = 'Nilgiri Hospitality Supplies';
    v_po := seq_purchase_orders.NEXTVAL;
    INSERT INTO purchase_orders (po_id, po_number, vendor_id, order_date, expected_delivery_date, status, total_amount, created_by, notes)
    VALUES (v_po, 'PO' || TO_CHAR(SYSDATE, 'YYMM') || LPAD(v_po, 5, '0'), v_vendor, TRUNC(SYSDATE),
            TRUNC(SYSDATE) + 5, 'PENDING_APPROVAL', 0, 4, 'Monthly amenity replenishment');

    SELECT amenity_id INTO v_amenity FROM amenities WHERE amenity_name = 'Toothbrush Kit';
    INSERT INTO purchase_order_lines (po_line_id, po_id, amenity_id, quantity, unit_price, line_total)
    VALUES (seq_po_lines.NEXTVAL, v_po, v_amenity, 200, 22.00, 4400.00);

    SELECT amenity_id INTO v_amenity FROM amenities WHERE amenity_name = 'Room Freshener';
    INSERT INTO purchase_order_lines (po_line_id, po_id, amenity_id, quantity, unit_price, line_total)
    VALUES (seq_po_lines.NEXTVAL, v_po, v_amenity, 100, 95.00, 9500.00);

    UPDATE purchase_orders SET total_amount = 13900.00 WHERE po_id = v_po;

    -- Ordered order from the linen vendor
    SELECT vendor_id INTO v_vendor FROM vendors WHERE vendor_name = 'Blue Hills Linens';
    v_po := seq_purchase_orders.NEXTVAL;
    INSERT INTO purchase_orders (po_id, po_number, vendor_id, order_date, expected_delivery_date, status, total_amount, created_by, approved_by, approved_at)
    VALUES (v_po, 'PO' || TO_CHAR(SYSDATE, 'YYMM') || LPAD(v_po, 5, '0'), v_vendor, TRUNC(SYSDATE) - 2,
            TRUNC(SYSDATE) + 3, 'ORDERED', 0, 4, 1, SYSTIMESTAMP - INTERVAL '1' DAY);

    SELECT amenity_id INTO v_amenity FROM amenities WHERE amenity_name = 'Bedsheet';
    INSERT INTO purchase_order_lines (po_line_id, po_id, amenity_id, quantity, unit_price, line_total)
    VALUES (seq_po_lines.NEXTVAL, v_po, v_amenity, 40, 850.00, 34000.00);

    SELECT amenity_id INTO v_amenity FROM amenities WHERE amenity_name = 'Pillow Cover';
    INSERT INTO purchase_order_lines (po_line_id, po_id, amenity_id, quantity, unit_price, line_total)
    VALUES (seq_po_lines.NEXTVAL, v_po, v_amenity, 60, 120.00, 7200.00);

    UPDATE purchase_orders SET total_amount = 41200.00 WHERE po_id = v_po;
END;
/

COMMIT;

-- ---------------------------------------------------------------------
-- A few audit rows (the application writes the rest at runtime)
-- ---------------------------------------------------------------------
INSERT INTO audit_logs (audit_id, user_id, username, action, entity_type, entity_id, details)
VALUES (seq_audit_logs.NEXTVAL, 1, 'system', 'SAMPLE_DATA_LOADED', 'DATABASE', 'ALL', 'Demo dataset installed');
INSERT INTO audit_logs (audit_id, user_id, username, action, entity_type, entity_id, details)
VALUES (seq_audit_logs.NEXTVAL, 1, 'admin', 'LOGIN', 'USER', '1', 'Administrator signed in');

COMMIT;

-- ---------------------------------------------------------------------
-- Verification queries
-- ---------------------------------------------------------------------
-- SELECT COUNT(*) AS rooms FROM rooms;                       -- expect 120
-- SELECT rt.type_name, COUNT(*) FROM rooms r JOIN room_types rt ON rt.room_type_id = r.room_type_id GROUP BY rt.type_name; -- 60/36/18/6
-- SELECT COUNT(*) AS guests FROM guests;                     -- 20
-- SELECT COUNT(*) AS staff FROM staff;                       -- 10
-- SELECT COUNT(*) AS vendors FROM vendors;                   -- 5
-- SELECT COUNT(*) AS bookings FROM bookings;
-- SELECT status, COUNT(*) FROM rooms GROUP BY status;
