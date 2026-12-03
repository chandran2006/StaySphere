package com.staysphere.demo;

import com.staysphere.dto.*;
import com.staysphere.enums.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Centralized in-memory demo data shared by all demo-profile services.
 * No database access. All lists are immutable snapshots built at class-load time.
 */
public final class DemoDataStore {

    private DemoDataStore() {}

    // ---------------------------------------------------------------- guests

    public static final List<GuestDtos.GuestResponse> GUESTS;

    static {
        List<GuestDtos.GuestResponse> g = new ArrayList<>();
        String[][] data = {
            {"1","Rahul","Sharma","rahul.sharma@example.com","9843012345","AADHAAR","5412-8890-1123"},
            {"2","Divya","Prakash","divya.prakash@example.com","9843112345","AADHAAR","5412-8890-1124"},
            {"3","Karthik","Raja","karthik.raja@example.com","9843212345","PASSPORT","M8890112"},
            {"4","Meena","Kumari","meena.kumari@example.com","9843312345","AADHAAR","5412-8890-1125"},
            {"5","Ashwin","Kumar","ashwin.kumar@example.com","9843412345","DRIVING_LICENSE","TN43-2019-8812"},
            {"6","Sneha","Iyer","sneha.iyer@example.com","9843512345","AADHAAR","5412-8890-1126"},
            {"7","Vikram","Nair","vikram.nair@example.com","9843612345","VOTER_ID","TN/09/012/9987"},
            {"8","Ananya","Reddy","ananya.reddy@example.com","9843712345","AADHAAR","5412-8890-1127"},
            {"9","Manoj","Pillai","manoj.pillai@example.com","9843812345","PASSPORT","M8890113"},
            {"10","Lakshmi","Venkatesh","lakshmi.venkatesh@example.com","9843912345","AADHAAR","5412-8890-1128"},
            {"11","Sanjay","Gupta","sanjay.gupta@example.com","9844012345","AADHAAR","5412-8890-1129"},
            {"12","Pooja","Mehta","pooja.mehta@example.com","9844112345","DRIVING_LICENSE","MH12-2020-4471"},
            {"13","Ravi","Chandran","ravi.chandran@example.com","9844212345","AADHAAR","5412-8890-1130"},
            {"14","Nithya","Suresh","nithya.suresh@example.com","9844312345","AADHAAR","5412-8890-1131"},
            {"15","Ganesh","Subramani","ganesh.subramani@example.com","9844412345","VOTER_ID","TN/09/012/9988"},
            {"16","Aishwarya","Raman","aishwarya.raman@example.com","9844512345","PASSPORT","M8890114"},
            {"17","Deepak","Joshi","deepak.joshi@example.com","9844612345","AADHAAR","5412-8890-1132"},
            {"18","Saranya","Mohan","saranya.mohan@example.com","9844712345","AADHAAR","5412-8890-1133"},
            {"19","Arvind","Krishnan","arvind.krishnan@example.com","9844812345","DRIVING_LICENSE","TN43-2018-1190"},
            {"20","Bhavani","Devi","bhavani.devi@example.com","9844912345","AADHAAR","5412-8890-1134"}
        };
        for (String[] row : data) {
            long id = Long.parseLong(row[0]);
            g.add(new GuestDtos.GuestResponse(id, row[1], row[2], row[1] + " " + row[2],
                    row[3], row[4], "Ooty, The Nilgiris, Tamil Nadu",
                    IdProofType.valueOf(row[5].equals("DRIVING_LICENSE") ? "DRIVING_LICENSE"
                            : row[5].equals("PASSPORT") ? "PASSPORT"
                            : row[5].equals("VOTER_ID") ? "VOTER_ID" : "AADHAAR"),
                    row[6], true, LocalDateTime.of(2024, 1, 1, 0, 0)));
        }
        GUESTS = Collections.unmodifiableList(g);
    }

    // ---------------------------------------------------------------- rooms

    public static final List<RoomDtos.RoomResponse> ROOMS;

    static {
        List<RoomDtos.RoomResponse> r = new ArrayList<>();
        // Standard 60 (floors 1-3), Deluxe 36 (floor 4 + 16 on floor 5),
        // Premium 18 (4 on floor 5 + 14 on floor 6), Suite 6 (floor 6)
        for (int floor = 1; floor <= 6; floor++) {
            for (int n = 1; n <= 20; n++) {
                long id = (floor - 1) * 20L + n;
                String roomNum = String.valueOf(floor * 100 + n);
                String type; Long typeId; BigDecimal tariff;
                if (floor <= 3) { type = "Standard"; typeId = 1L; tariff = new BigDecimal("2500.00"); }
                else if (floor == 4) { type = "Deluxe"; typeId = 2L; tariff = new BigDecimal("4200.00"); }
                else if (floor == 5 && n <= 16) { type = "Deluxe"; typeId = 2L; tariff = new BigDecimal("4200.00"); }
                else if (floor == 5) { type = "Premium"; typeId = 3L; tariff = new BigDecimal("6000.00"); }
                else if (n <= 14) { type = "Premium"; typeId = 3L; tariff = new BigDecimal("6000.00"); }
                else { type = "Suite"; typeId = 4L; tariff = new BigDecimal("9500.00"); }

                RoomStatus status = RoomStatus.AVAILABLE;
                if (id <= 5) status = RoomStatus.OCCUPIED;
                else if (id >= 21 && id <= 23) status = RoomStatus.RESERVED;
                else if (id == 61 || id == 62) status = RoomStatus.CLEANING;
                else if (id == 81) status = RoomStatus.MAINTENANCE;

                int cap = type.equals("Standard") ? 2 : type.equals("Deluxe") ? 3 : type.equals("Premium") ? 4 : 5;
                r.add(new RoomDtos.RoomResponse(id, roomNum, typeId, type, floor, cap, tariff, status, null));
            }
        }
        ROOMS = Collections.unmodifiableList(r);
    }

    public static final List<RoomDtos.RoomTypeResponse> ROOM_TYPES = List.of(
        new RoomDtos.RoomTypeResponse(1L, "Standard", "Cosy valley-view room with queen bed",
                new BigDecimal("2500.00"), 2, "Wi-Fi, LED TV, Tea/coffee kit, Daily housekeeping", 60),
        new RoomDtos.RoomTypeResponse(2L, "Deluxe", "Spacious room with balcony and garden view",
                new BigDecimal("4200.00"), 3, "Wi-Fi, LED TV, Mini bar, Balcony, Room service", 36),
        new RoomDtos.RoomTypeResponse(3L, "Premium", "Premium floor room with fireplace and valley deck",
                new BigDecimal("6000.00"), 4, "Wi-Fi, Fireplace, Valley deck, Breakfast, Mini bar", 18),
        new RoomDtos.RoomTypeResponse(4L, "Suite", "Two-room suite with living area and butler service",
                new BigDecimal("9500.00"), 5, "Wi-Fi, Living room, Fireplace, Butler service, Breakfast", 6)
    );

    // ---------------------------------------------------------------- staff

    public static final List<StaffDtos.StaffResponse> STAFF = List.of(
        new StaffDtos.StaffResponse(1L,"HK-001","Kavitha","Raman","Kavitha Raman","9845012301","kavitha.raman@staysphere.local","Housekeeping Supervisor","Housekeeping","Morning",LocalDate.of(2022,1,15),true,3L),
        new StaffDtos.StaffResponse(2L,"HK-002","Lakshmi","Narayanan","Lakshmi Narayanan","9845012302","lakshmi.narayanan@staysphere.local","Room Attendant","Housekeeping","Morning",LocalDate.of(2022,3,1),true,null),
        new StaffDtos.StaffResponse(3L,"HK-003","Selvi","Murugan","Selvi Murugan","9845012303","selvi.murugan@staysphere.local","Room Attendant","Housekeeping","Evening",LocalDate.of(2022,6,1),true,null),
        new StaffDtos.StaffResponse(4L,"FO-001","Ramesh","Kumar","Ramesh Kumar","9845012304","ramesh.kumar@staysphere.local","Front Office Manager","Front Office","General",LocalDate.of(2021,8,1),true,2L),
        new StaffDtos.StaffResponse(5L,"FO-002","Anitha","Devi","Anitha Devi","9845012305","anitha.devi@staysphere.local","Guest Relations Executive","Front Office","Morning",LocalDate.of(2022,2,1),true,null),
        new StaffDtos.StaffResponse(6L,"MT-001","Murugan","Vel","Murugan Vel","9845012306","murugan.vel@staysphere.local","Maintenance Technician","Maintenance","General",LocalDate.of(2021,5,1),true,null),
        new StaffDtos.StaffResponse(7L,"PU-001","Suresh","Babu","Suresh Babu","9845012307","suresh.babu@staysphere.local","Purchase Assistant","Purchase","Morning",LocalDate.of(2022,4,1),true,4L),
        new StaffDtos.StaffResponse(8L,"HK-004","Deepa","Krishnan","Deepa Krishnan","9845012308","deepa.krishnan@staysphere.local","Room Attendant","Housekeeping","Night",LocalDate.of(2023,1,1),true,null),
        new StaffDtos.StaffResponse(9L,"MT-002","Vijay","Anand","Vijay Anand","9845012309","vijay.anand@staysphere.local","Electrician","Maintenance","Evening",LocalDate.of(2022,9,1),true,null),
        new StaffDtos.StaffResponse(10L,"HK-005","Revathi","Sundar","Revathi Sundar","9845012310","revathi.sundar@staysphere.local","Laundry Attendant","Housekeeping","Morning",LocalDate.of(2023,3,1),true,null)
    );

    // ---------------------------------------------------------------- vendors

    public static final List<VendorDtos.VendorResponse> VENDORS = List.of(
        new VendorDtos.VendorResponse(1L,"Nilgiri Home Supplies","Bala Krishnan","9846012301","sales@nilgirihome.in","Charing Cross, Ooty",VendorStatus.ACTIVE,LocalDateTime.of(2023,1,1,0,0)),
        new VendorDtos.VendorResponse(2L,"Ooty Fresh Laundry Services","Sundar Raj","9846012302","orders@ootylaundry.in","Commercial Road, Ooty",VendorStatus.ACTIVE,LocalDateTime.of(2023,1,1,0,0)),
        new VendorDtos.VendorResponse(3L,"Blue Mountain Traders","Fathima Begum","9846012303","blueMountain@example.com","Coonoor Road, Ooty",VendorStatus.ACTIVE,LocalDateTime.of(2023,1,1,0,0)),
        new VendorDtos.VendorResponse(4L,"Coimbatore Hospitality Mart","Prakash Rao","9846012304","supply@chmart.in","RS Puram, Coimbatore",VendorStatus.ACTIVE,LocalDateTime.of(2023,1,1,0,0)),
        new VendorDtos.VendorResponse(5L,"Green Valley Eco Products","Nandhini Devi","9846012305","hello@greenvalley.in","Kotagiri, The Nilgiris",VendorStatus.INACTIVE,LocalDateTime.of(2023,1,1,0,0))
    );

    // ---------------------------------------------------------------- amenities

    public static final List<InventoryDtos.AmenityResponse> AMENITIES;

    static {
        Object[][] data = {
            {1L,"Bath Soap","Piece",320,100,"18.00"},
            {2L,"Shampoo","Bottle",180,60,"95.00"},
            {3L,"Conditioner","Bottle",45,50,"110.00"},
            {4L,"Towels","Piece",260,150,"210.00"},
            {5L,"Toilet Paper","Roll",410,200,"12.00"},
            {6L,"Toothbrush Kit","Kit",210,120,"25.00"},
            {7L,"Cleaning Liquid","Litre",18,25,"320.00"},
            {8L,"Bedsheets","Piece",240,120,"650.00"},
            {9L,"Pillow Covers","Piece",190,100,"180.00"},
            {10L,"Room Slippers","Pair",60,80,"45.00"},
            {11L,"Tea Coffee Sachets","Box",40,50,"150.00"},
            {12L,"Hand Sanitizer","Bottle",0,40,"85.00"}
        };
        List<InventoryDtos.AmenityResponse> list = new ArrayList<>();
        for (Object[] row : data) {
            BigDecimal stock = BigDecimal.valueOf((int) row[3]);
            BigDecimal reorder = BigDecimal.valueOf((int) row[4]);
            BigDecimal cost = new BigDecimal((String) row[5]);
            list.add(new InventoryDtos.AmenityResponse(
                    (Long) row[0], (String) row[1], (String) row[2],
                    stock, reorder, cost, stock.multiply(cost),
                    stock.compareTo(reorder) <= 0,
                    stock.compareTo(BigDecimal.ZERO) == 0,
                    true, LocalDateTime.now().minusHours(2)));
        }
        AMENITIES = Collections.unmodifiableList(list);
    }

    // ---------------------------------------------------------------- bookings (shared subset)

    public static List<BookingDtos.BookingResponse> bookings(LocalDate today) {
        return List.of(
            booking(1L,"SS-20241201-0001",1L,"Rahul Sharma","9843012345",1L,"101","Standard",today.minusDays(1),today.plusDays(2),BookingStatus.CHECKED_IN,"2500.00",3),
            booking(2L,"SS-20241201-0002",2L,"Divya Prakash","9843112345",2L,"102","Standard",today.minusDays(1),today.plusDays(2),BookingStatus.CHECKED_IN,"2500.00",3),
            booking(3L,"SS-20241201-0003",3L,"Karthik Raja","9843212345",21L,"201","Deluxe",today,today.plusDays(2),BookingStatus.CONFIRMED,"4200.00",2),
            booking(4L,"SS-20241201-0004",4L,"Meena Kumari","9843312345",22L,"202","Deluxe",today,today.plusDays(3),BookingStatus.CONFIRMED,"4200.00",3),
            booking(5L,"SS-20241201-0005",5L,"Ashwin Kumar","9843412345",41L,"401","Deluxe",today.plusDays(3),today.plusDays(5),BookingStatus.CONFIRMED,"4200.00",2),
            booking(6L,"SS-20241130-0006",6L,"Sneha Iyer","9843512345",61L,"501","Premium",today.minusDays(2),today,BookingStatus.CHECKED_OUT,"6000.00",2),
            booking(7L,"SS-20241130-0007",7L,"Vikram Nair","9843612345",62L,"502","Premium",today.minusDays(2),today,BookingStatus.CHECKED_OUT,"6000.00",2),
            booking(8L,"SS-20241201-0008",8L,"Ananya Reddy","9843712345",3L,"103","Standard",today.minusDays(1),today.plusDays(2),BookingStatus.CHECKED_IN,"2500.00",3),
            booking(9L,"SS-20241201-0009",9L,"Manoj Pillai","9843812345",23L,"203","Deluxe",today,today.plusDays(2),BookingStatus.CONFIRMED,"4200.00",2),
            booking(10L,"SS-20241130-0010",10L,"Lakshmi V","9843912345",63L,"503","Premium",today.minusDays(3),today,BookingStatus.CHECKED_IN,"6000.00",3),
            booking(11L,"SS-20241130-0011",11L,"Sanjay Gupta","9844012345",64L,"504","Premium",today.minusDays(2),today,BookingStatus.CHECKED_IN,"6000.00",2),
            booking(12L,"SS-20241201-0012",12L,"Pooja Mehta","9844112345",42L,"402","Deluxe",today.plusDays(4),today.plusDays(7),BookingStatus.CONFIRMED,"4200.00",3),
            booking(13L,"SS-20241201-0013",13L,"Ravi Chandran","9844212345",43L,"403","Deluxe",today.plusDays(5),today.plusDays(8),BookingStatus.CONFIRMED,"4200.00",3),
            booking(14L,"SS-20241201-0014",14L,"Nithya Suresh","9844312345",81L,"601","Suite",today.plusDays(6),today.plusDays(9),BookingStatus.CONFIRMED,"9500.00",3),
            booking(15L,"SS-20241201-0015",15L,"Ganesh S","9844412345",82L,"602","Suite",today.plusDays(7),today.plusDays(10),BookingStatus.CONFIRMED,"9500.00",3)
        );
    }

    public static BookingDtos.BookingResponse booking(Long id, String ref, Long guestId, String guestName,
            String phone, Long roomId, String roomNum, String roomType,
            LocalDate ci, LocalDate co, BookingStatus status, String nightly, int nights) {
        BigDecimal n = new BigDecimal(nightly);
        return new BookingDtos.BookingResponse(id, ref, guestId, guestName, phone,
                roomId, roomNum, roomType, ci.minusDays(5), ci, co,
                2, 0, status, n, nights, n.multiply(BigDecimal.valueOf(nights)), "NORMAL", null,
                status == BookingStatus.CHECKED_IN || status == BookingStatus.CHECKED_OUT,
                status == BookingStatus.CHECKED_OUT,
                ci.minusDays(5).atTime(10, 0));
    }

    // ---------------------------------------------------------------- purchase orders

    public static List<PurchaseDtos.PurchaseOrderResponse> purchaseOrders(LocalDate today) {
        return List.of(
            po(1L,"PO-SEED-0001",1L,"Nilgiri Home Supplies",today.minusDays(5),PurchaseOrderStatus.DRAFT,"3280.00"),
            po(2L,"PO-SEED-0002",2L,"Ooty Fresh Laundry Services",today.minusDays(2),PurchaseOrderStatus.PENDING_APPROVAL,"14280.00"),
            po(3L,"PO-SEED-0003",3L,"Blue Mountain Traders",today.minusDays(1),PurchaseOrderStatus.APPROVED,"16400.00"),
            po(4L,"PO-SEED-0004",4L,"Coimbatore Hospitality Mart",today.minusDays(6),PurchaseOrderStatus.RECEIVED,"9200.00")
        );
    }

    private static PurchaseDtos.PurchaseOrderResponse po(Long id, String num, Long vendorId,
            String vendorName, LocalDate orderDate, PurchaseOrderStatus status, String total) {
        return new PurchaseDtos.PurchaseOrderResponse(id, num, vendorId, vendorName,
                orderDate, orderDate.plusDays(5), status, new BigDecimal(total),
                "purchase", null, null, null, "Seasonal stock replenishment",
                List.of(), orderDate.atTime(9, 0));
    }

    // ---------------------------------------------------------------- housekeeping tasks

    public static List<HousekeepingDtos.TaskResponse> tasks(LocalDate today) {
        return List.of(
            task(1L,61L,"501","Premium",2L,"Lakshmi Narayanan","Checkout cleaning",Priority.HIGH,TaskStatus.ASSIGNED,today,today,null),
            task(2L,62L,"502","Premium",null,null,"Checkout cleaning",Priority.HIGH,TaskStatus.PENDING,today,today,null),
            task(3L,76L,"516","Premium",3L,"Selvi Murugan","Bathroom deep clean",Priority.HIGH,TaskStatus.IN_PROGRESS,today,today,null),
            task(4L,71L,"511","Premium",2L,"Lakshmi Narayanan","Deep cleaning",Priority.MEDIUM,TaskStatus.COMPLETED,today.minusDays(1),today.minusDays(1),today.minusDays(1).atTime(16,0)),
            task(5L,72L,"512","Premium",3L,"Selvi Murugan","Deep cleaning",Priority.LOW,TaskStatus.COMPLETED,today.minusDays(2),today.minusDays(2),today.minusDays(2).atTime(15,30)),
            task(6L,1L,"101","Standard",2L,"Lakshmi Narayanan","Linen change and tidy",Priority.LOW,TaskStatus.PENDING,today,today,null),
            task(7L,2L,"102","Standard",null,null,"Linen change and tidy",Priority.LOW,TaskStatus.PENDING,today,today,null)
        );
    }

    public static HousekeepingDtos.TaskResponse task(Long id, Long roomId, String roomNum, String roomType,
            Long staffId, String staffName, String desc, Priority priority, TaskStatus status,
            LocalDate assigned, LocalDate due, LocalDateTime completed) {
        return new HousekeepingDtos.TaskResponse(id, roomId, roomNum, roomType,
                staffId, staffName, desc, priority, status, assigned, due, completed,
                null, assigned.atTime(8, 0));
    }

    public static List<HousekeepingDtos.MaintenanceResponse> maintenanceRequests() {
        return List.of(new HousekeepingDtos.MaintenanceResponse(
                1L, 81L, "601", "Geyser not heating; bathroom tap leaking",
                Priority.HIGH, MaintenanceStatus.OPEN, "housekeeping",
                LocalDateTime.now().minusHours(4), null, null));
    }

    // ---------------------------------------------------------------- inventory transactions

    public static List<InventoryDtos.InventoryTxnResponse> recentTransactions() {
        LocalDate today = LocalDate.now();
        return List.of(
            txn(1L,1L,"Bath Soap",InventoryTxnType.STOCK_OUT,"10","18.00","310",today.atTime(8,0)),
            txn(2L,4L,"Towels",InventoryTxnType.STOCK_OUT,"8","210.00","252",today.atTime(8,5)),
            txn(3L,8L,"Bedsheets",InventoryTxnType.STOCK_OUT,"6","650.00","234",today.atTime(8,10)),
            txn(4L,5L,"Toilet Paper",InventoryTxnType.STOCK_OUT,"20","12.00","390",today.atTime(8,15)),
            txn(5L,2L,"Shampoo",InventoryTxnType.STOCK_OUT,"5","95.00","175",today.atTime(8,20)),
            txn(6L,4L,"Towels",InventoryTxnType.PO_RECEIPT,"50","210.00","302",today.minusDays(2).atTime(11,0)),
            txn(7L,5L,"Toilet Paper",InventoryTxnType.PO_RECEIPT,"100","12.00","490",today.minusDays(2).atTime(11,5))
        );
    }

    private static InventoryDtos.InventoryTxnResponse txn(Long id, Long amenityId, String amenityName,
            InventoryTxnType type, String qty, String cost, String balance, LocalDateTime at) {
        return new InventoryDtos.InventoryTxnResponse(id, amenityId, amenityName, type,
                new BigDecimal(qty), new BigDecimal(cost), new BigDecimal(balance),
                "HOUSEKEEPING", null, "Daily room service", "housekeeping", at);
    }
}
