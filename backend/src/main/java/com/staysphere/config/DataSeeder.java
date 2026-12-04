package com.staysphere.config;

import com.staysphere.entity.*;
import com.staysphere.enums.*;
import com.staysphere.repository.*;
import com.staysphere.service.TariffService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Development-only demo data (profile "dev").
 *
 * <p>The production seed is database/sample-data/*.sql for Oracle. This runner exists so
 * the application can be demonstrated and integration-tested without Oracle and is only
 * active when staysphere.seed-enabled=true.</p>
 */
@Component
@Order(2)
@Profile("!demo")
@ConditionalOnProperty(name = "staysphere.seed-enabled", havingValue = "true")
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final BigDecimal TAX = new BigDecimal("0.12");
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    /** Mirrors BookingService's SS-YYYYMMDD-XXXX allocation for deterministic seed data. */
    private int bookingRefSequence = 0;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final GuestRepository guestRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final StaffRepository staffRepository;
    private final AmenityRepository amenityRepository;
    private final VendorRepository vendorRepository;
    private final SeasonalTariffRepository seasonalTariffRepository;
    private final BookingRepository bookingRepository;
    private final CheckInRepository checkInRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final HousekeepingTaskRepository taskRepository;
    private final MaintenanceRequestRepository maintenanceRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final TariffService tariffService;
    private final PasswordEncoder passwordEncoder;

    @Value("${staysphere.demo-password:StaySphere@123}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (guestRepository.count() > 0) {
            log.info("Demo data already present - skipping seeding");
            return;
        }
        log.info("Seeding StaySphere demo data (development profile)");

        List<User> users = seedUsers();
        List<RoomType> types = seedRoomTypes();
        List<Room> rooms = seedRooms(types);
        List<Guest> guests = seedGuests();
        List<Staff> staff = seedStaff(users);
        List<Amenity> amenities = seedAmenities();
        List<Vendor> vendors = seedVendors();
        seedSeasons();

        LocalDate today = LocalDate.now();
        seedHistoricalStays(guests, rooms, today);
        seedCurrentOperations(guests, rooms, staff, today);
        seedProcurement(vendors, amenities, users, today);

        log.info("Seeding complete: {} rooms, {} guests, {} staff, {} amenities",
                rooms.size(), guests.size(), staff.size(), amenities.size());
    }

    // ------------------------------------------------------------------ users

    private List<User> seedUsers() {
        List<User> users = new ArrayList<>();
        users.add(createUser("admin", "admin@staysphere.local", "Arjun Menon",
                "9845001001", Role.ADMIN));
        users.add(createUser("reception", "reception@staysphere.local", "Priya Sundaram",
                "9845001002", Role.RECEPTION));
        users.add(createUser("housekeeping", "housekeeping@staysphere.local", "Kavitha Raman",
                "9845001003", Role.HOUSEKEEPING));
        users.add(createUser("purchase", "purchase@staysphere.local", "Suresh Babu",
                "9845001004", Role.PURCHASE));
        return users;
    }

    private User createUser(String username, String email, String fullName, String phone, Role role) {
        RoleEntity roleEntity = roleRepository.findByRoleName(role).orElseThrow();
        User user = User.builder()
                .username(username)
                .email(email)
                .fullName(fullName)
                .phone(phone)
                .passwordHash(passwordEncoder.encode(demoPassword))
                .active(true)
                .build();
        user.getRoles().add(roleEntity);
        return userRepository.save(user);
    }

    // ------------------------------------------------------------------ rooms

    private List<RoomType> seedRoomTypes() {
        return List.of(
                roomTypeRepository.save(RoomType.builder()
                        .typeName("Standard")
                        .description("Cosy valley-view room with queen bed")
                        .baseTariff(new BigDecimal("2500.00"))
                        .maxCapacity(2)
                        .amenities("Wi-Fi, LED TV, Tea/coffee kit, Daily housekeeping")
                        .build()),
                roomTypeRepository.save(RoomType.builder()
                        .typeName("Deluxe")
                        .description("Spacious room with balcony and garden view")
                        .baseTariff(new BigDecimal("4200.00"))
                        .maxCapacity(3)
                        .amenities("Wi-Fi, LED TV, Mini bar, Balcony, Room service")
                        .build()),
                roomTypeRepository.save(RoomType.builder()
                        .typeName("Premium")
                        .description("Premium floor room with fireplace and valley deck")
                        .baseTariff(new BigDecimal("6000.00"))
                        .maxCapacity(4)
                        .amenities("Wi-Fi, Fireplace, Valley deck, Breakfast, Mini bar")
                        .build()),
                roomTypeRepository.save(RoomType.builder()
                        .typeName("Suite")
                        .description("Two-room suite with living area and butler service")
                        .baseTariff(new BigDecimal("9500.00"))
                        .maxCapacity(5)
                        .amenities("Wi-Fi, Living room, Fireplace, Butler service, Breakfast")
                        .build()));
    }

    /**
     * 120 rooms on six floors, 20 rooms per floor.
     * Distribution: Standard 60 (floors 1-3), Deluxe 36 (floor 4 + 16 on floor 5),
     * Premium 18 (4 on floor 5 + 14 on floor 6), Suite 6 (floor 6).
     */
    private List<Room> seedRooms(List<RoomType> types) {
        RoomType standard = types.get(0);
        RoomType deluxe = types.get(1);
        RoomType premium = types.get(2);
        RoomType suite = types.get(3);

        List<Room> rooms = new ArrayList<>();
        for (int floor = 1; floor <= 6; floor++) {
            for (int index = 1; index <= 20; index++) {
                RoomType type;
                if (floor <= 3) {
                    type = standard;
                } else if (floor == 4) {
                    type = deluxe;
                } else if (floor == 5) {
                    type = index <= 16 ? deluxe : premium;
                } else {
                    type = index <= 14 ? premium : suite;
                }
                rooms.add(roomRepository.save(Room.builder()
                        .roomNumber(String.valueOf(floor * 100 + index))
                        .roomType(type)
                        .floorNumber(floor)
                        .maxCapacity(type.getMaxCapacity())
                        .tariff(type.getBaseTariff())
                        .status(RoomStatus.AVAILABLE)
                        .build()));
            }
        }
        return rooms;
    }

    // ----------------------------------------------------------------- guests

    private List<Guest> seedGuests() {
        String[][] data = {
                {"Rahul", "Sharma", "rahul.sharma@example.com", "9843012345", "AADHAAR", "5412-8890-1123"},
                {"Divya", "Prakash", "divya.prakash@example.com", "9843112345", "AADHAAR", "5412-8890-1124"},
                {"Karthik", "Raja", "karthik.raja@example.com", "9843212345", "PASSPORT", "M8890112"},
                {"Meena", "Kumari", "meena.kumari@example.com", "9843312345", "AADHAAR", "5412-8890-1125"},
                {"Ashwin", "Kumar", "ashwin.kumar@example.com", "9843412345", "DRIVING_LICENSE", "TN43-2019-8812"},
                {"Sneha", "Iyer", "sneha.iyer@example.com", "9843512345", "AADHAAR", "5412-8890-1126"},
                {"Vikram", "Nair", "vikram.nair@example.com", "9843612345", "VOTER_ID", "TN/09/012/9987"},
                {"Ananya", "Reddy", "ananya.reddy@example.com", "9843712345", "AADHAAR", "5412-8890-1127"},
                {"Manoj", "Pillai", "manoj.pillai@example.com", "9843812345", "PASSPORT", "M8890113"},
                {"Lakshmi", "Venkatesh", "lakshmi.venkatesh@example.com", "9843912345", "AADHAAR", "5412-8890-1128"},
                {"Sanjay", "Gupta", "sanjay.gupta@example.com", "9844012345", "AADHAAR", "5412-8890-1129"},
                {"Pooja", "Mehta", "pooja.mehta@example.com", "9844112345", "DRIVING_LICENSE", "MH12-2020-4471"},
                {"Ravi", "Chandran", "ravi.chandran@example.com", "9844212345", "AADHAAR", "5412-8890-1130"},
                {"Nithya", "Suresh", "nithya.suresh@example.com", "9844312345", "AADHAAR", "5412-8890-1131"},
                {"Ganesh", "Subramani", "ganesh.subramani@example.com", "9844412345", "VOTER_ID", "TN/09/012/9988"},
                {"Aishwarya", "Raman", "aishwarya.raman@example.com", "9844512345", "PASSPORT", "M8890114"},
                {"Deepak", "Joshi", "deepak.joshi@example.com", "9844612345", "AADHAAR", "5412-8890-1132"},
                {"Saranya", "Mohan", "saranya.mohan@example.com", "9844712345", "AADHAAR", "5412-8890-1133"},
                {"Arvind", "Krishnan", "arvind.krishnan@example.com", "9844812345", "DRIVING_LICENSE", "TN43-2018-1190"},
                {"Bhavani", "Devi", "bhavani.devi@example.com", "9844912345", "AADHAAR", "5412-8890-1134"}
        };
        List<Guest> guests = new ArrayList<>();
        for (String[] g : data) {
            guests.add(guestRepository.save(Guest.builder()
                    .firstName(g[0])
                    .lastName(g[1])
                    .email(g[2])
                    .phone(g[3])
                    .address("Ooty, The Nilgiris, Tamil Nadu")
                    .idProofType(IdProofType.valueOf(g[4]))
                    .idProofNumber(g[5])
                    .active(true)
                    .build()));
        }
        return guests;
    }

    // ----------------------------------------------------------------- staff

    private List<Staff> seedStaff(List<User> users) {
        User hkUser = users.get(2);
        User receptionUser = users.get(1);
        User purchaseUser = users.get(3);

        List<Staff> staff = new ArrayList<>();
        staff.add(staffRepository.save(staff(users.get(0), "HK-001", "Kavitha", "Raman",
                "Housekeeping Supervisor", "Housekeeping", "Morning", "9845012301", hkUser)));
        staff.add(staffRepository.save(staff(null, "HK-002", "Lakshmi", "Narayanan",
                "Room Attendant", "Housekeeping", "Morning", "9845012302", null)));
        staff.add(staffRepository.save(staff(null, "HK-003", "Selvi", "Murugan",
                "Room Attendant", "Housekeeping", "Evening", "9845012303", null)));
        staff.add(staffRepository.save(staff(users.get(0), "FO-001", "Ramesh", "Kumar",
                "Front Office Manager", "Front Office", "General", "9845012304", receptionUser)));
        staff.add(staffRepository.save(staff(null, "FO-002", "Anitha", "Devi",
                "Guest Relations Executive", "Front Office", "Morning", "9845012305", null)));
        staff.add(staffRepository.save(staff(null, "MT-001", "Murugan", "Vel",
                "Maintenance Technician", "Maintenance", "General", "9845012306", null)));
        staff.add(staffRepository.save(staff(purchaseUser, "PU-001", "Suresh", "Babu",
                "Purchase Assistant", "Purchase", "Morning", "9845012307", null)));
        staff.add(staffRepository.save(staff(null, "HK-004", "Deepa", "Krishnan",
                "Room Attendant", "Housekeeping", "Night", "9845012308", null)));
        staff.add(staffRepository.save(staff(null, "MT-002", "Vijay", "Anand",
                "Electrician", "Maintenance", "Evening", "9845012309", null)));
        staff.add(staffRepository.save(staff(null, "HK-005", "Revathi", "Sundar",
                "Laundry Attendant", "Housekeeping", "Morning", "9845012310", null)));
        return staff;
    }

    private Staff staff(User user, String code, String first, String last, String designation,
                        String department, String shift, String phone, User linkedUser) {
        return Staff.builder()
                .staffCode(code)
                .firstName(first)
                .lastName(last)
                .phone(phone)
                .email(first.toLowerCase() + "." + last.toLowerCase() + "@staysphere.local")
                .designation(designation)
                .department(department)
                .shift(shift)
                .joinedOn(LocalDate.now().minusYears(2))
                .active(true)
                .user(linkedUser)
                .build();
    }

    // ------------------------------------------------------------- inventory

    private List<Amenity> seedAmenities() {
        return List.of(
                amenity("Bath Soap", "Piece", 320, 100, "18.00"),
                amenity("Shampoo", "Bottle", 180, 60, "95.00"),
                amenity("Conditioner", "Bottle", 45, 50, "110.00"),
                amenity("Towels", "Piece", 260, 150, "210.00"),
                amenity("Toilet Paper", "Roll", 410, 200, "12.00"),
                amenity("Toothbrush Kit", "Kit", 210, 120, "25.00"),
                amenity("Cleaning Liquid", "Litre", 18, 25, "320.00"),
                amenity("Bedsheets", "Piece", 240, 120, "650.00"),
                amenity("Pillow Covers", "Piece", 190, 100, "180.00"),
                amenity("Room Slippers", "Pair", 60, 80, "45.00"),
                amenity("Tea Coffee Sachets", "Box", 40, 50, "150.00"),
                amenity("Hand Sanitizer", "Bottle", 0, 40, "85.00"));
    }

    private Amenity amenity(String name, String unit, int stock, int reorder, String cost) {
        return amenityRepository.save(Amenity.builder()
                .amenityName(name)
                .unit(unit)
                .stockQuantity(BigDecimal.valueOf(stock))
                .reorderLevel(BigDecimal.valueOf(reorder))
                .unitCost(new BigDecimal(cost))
                .active(true)
                .lastUpdated(LocalDateTime.now())
                .build());
    }

    private List<Vendor> seedVendors() {
        return List.of(
                vendor("Nilgiri Home Supplies", "Bala Krishnan", "9846012301", "sales@nilgirihome.in",
                        "Charing Cross, Ooty"),
                vendor("Ooty Fresh Laundry Services", "Sundar Raj", "9846012302", "orders@ootylaundry.in",
                        "Commercial Road, Ooty"),
                vendor("Blue Mountain Traders", "Fathima Begum", "9846012303", "blueMountain@example.com",
                        "Coonoor Road, Ooty"),
                vendor("Coimbatore Hospitality Mart", "Prakash Rao", "9846012304", "supply@chmart.in",
                        "RS Puram, Coimbatore"),
                vendor("Green Valley Eco Products", "Nandhini Devi", "9846012305", "hello@greenvalley.in",
                        "Kotagiri, The Nilgiris"));
    }

    private Vendor vendor(String name, String contact, String phone, String email, String address) {
        return vendorRepository.save(Vendor.builder()
                .vendorName(name)
                .contactPerson(contact)
                .phone(phone)
                .email(email)
                .address(address)
                .status(VendorStatus.ACTIVE)
                .build());
    }

    /** Initial sample business rules - configurable, not statutory rates. */
    private void seedSeasons() {
        seasonalTariffRepository.save(season("HOLIDAY", "Holiday & Festival Season",
                12, 20, 1, 2, "1.75", 1, "Christmas, New Year and Pongal peak"));
        seasonalTariffRepository.save(season("SUMMER_PEAK", "Summer Peak Season",
                4, 1, 6, 15, "1.50", 2, "April to mid-June hill-station peak"));
        seasonalTariffRepository.save(season("WINTER", "Winter Season",
                10, 1, 3, 31, "1.20", 3, "October to March cool season"));
        seasonalTariffRepository.save(season("NORMAL", "Normal Season",
                1, 1, 12, 31, "1.00", 9, "Fallback rate for the rest of the year"));
    }

    private SeasonalTariff season(String code, String name, int sm, int sd, int em, int ed,
                                  String multiplier, int order, String description) {
        return SeasonalTariff.builder()
                .seasonCode(code)
                .seasonName(name)
                .startMonth(sm).startDay(sd)
                .endMonth(em).endDay(ed)
                .multiplier(new BigDecimal(multiplier))
                .displayOrder(order)
                .description(description)
                .active(true)
                .build();
    }

    // -------------------------------------------------------------- stays

    private void seedHistoricalStays(List<Guest> guests, List<Room> rooms, LocalDate today) {
        for (int monthOffset = 5; monthOffset >= 1; monthOffset--) {
            YearMonth month = YearMonth.from(today).minusMonths(monthOffset);
            for (int i = 0; i < 6; i++) {
                Guest guest = guests.get((monthOffset * 5 + i) % guests.size());
                Room room = rooms.get((monthOffset * 11 + i * 7) % rooms.size());
                LocalDate checkIn = month.atDay(Math.min(2 + i * 4, month.lengthOfMonth() - 3));
                LocalDate checkOut = checkIn.plusDays(2);
                Booking booking = saveBooking(guest, room, checkIn, checkOut, 2, 0,
                        BookingStatus.CHECKED_OUT);
                saveCheckIn(booking, checkIn.atTime(14, 0), checkOut.atTime(11, 0), CheckInStatus.CHECKED_OUT);
                Bill bill = saveBill(booking, checkOut.atTime(11, 30));
                BigDecimal amount = bill.getGrandTotal();
                savePayment(bill, amount, PaymentMethod.values()[i % PaymentMethod.values().length],
                        checkOut.atTime(11, 45), "SEED-PAY-" + monthOffset + "-" + i);
            }
        }
    }

    private void seedCurrentOperations(List<Guest> guests, List<Room> rooms, List<Staff> staff, LocalDate today) {
        // 1. Five in-house guests.
        for (int i = 0; i < 5; i++) {
            Room room = rooms.get(i);
            Booking booking = saveBooking(guests.get(i), room,
                    today.minusDays(1), today.plusDays(2), 2, i % 2,
                    BookingStatus.CHECKED_IN);
            saveCheckIn(booking, today.minusDays(1).atTime(13, 15), null, CheckInStatus.CHECKED_IN);
            room.setStatus(RoomStatus.OCCUPIED);
            roomRepository.save(room);

            if (i < 2) {
                // Two open folios so the billing module has live invoices to collect.
                Bill bill = saveBill(booking, today.atTime(9, 0));
                savePayment(bill, bill.getGrandTotal().multiply(new BigDecimal("0.5")),
                        PaymentMethod.CARD, today.atTime(9, 15), "INHOUSE-PAY-" + i);
            }
        }

        // 2. Three arrivals expected today.
        for (int i = 0; i < 3; i++) {
            Room room = rooms.get(20 + i);
            saveBooking(guests.get(5 + i), room, today, today.plusDays(2), 2, 0,
                    BookingStatus.CONFIRMED);
            room.setStatus(RoomStatus.RESERVED);
            roomRepository.save(room);
        }

        // 3. Four future reservations.
        for (int i = 0; i < 4; i++) {
            saveBooking(guests.get(9 + i), rooms.get(40 + i),
                    today.plusDays(3 + i * 2), today.plusDays(5 + i * 2), 2, 1,
                    BookingStatus.CONFIRMED);
        }

        // 4. Two stays that departed this morning: settled bills + cleaning tasks.
        for (int i = 0; i < 2; i++) {
            Room room = rooms.get(60 + i);
            Booking booking = saveBooking(guests.get(14 + i), room,
                    today.minusDays(2), today, 2, 0, BookingStatus.CHECKED_OUT);
            saveCheckIn(booking, today.minusDays(2).atTime(14, 0), today.atTime(9, 30),
                    CheckInStatus.CHECKED_OUT);
            Bill bill = saveBill(booking, today.atTime(9, 35));
            savePayment(bill, bill.getGrandTotal(), PaymentMethod.UPI, today.atTime(9, 40),
                    "DEPT-PAY-" + i);
            room.setStatus(RoomStatus.CLEANING);
            roomRepository.save(room);
            HousekeepingTask task = taskRepository.save(HousekeepingTask.builder()
                    .room(room)
                    .assignedStaff(i == 0 ? staff.get(1) : null)
                    .taskDescription("Checkout cleaning for room " + room.getRoomNumber())
                    .priority(Priority.HIGH)
                    .status(i == 0 ? TaskStatus.ASSIGNED : TaskStatus.PENDING)
                    .assignedDate(today)
                    .dueDate(today)
                    .notes("Generated automatically at guest check-out")
                    .build());
            taskRepository.save(task);
        }

        // 5. Completed tasks for the last three days.
        for (int i = 0; i < 3; i++) {
            Room room = rooms.get(70 + i);
            taskRepository.save(HousekeepingTask.builder()
                    .room(room)
                    .assignedStaff(staff.get(1 + (i % 3)))
                    .taskDescription("Deep cleaning of room " + room.getRoomNumber())
                    .priority(i == 0 ? Priority.MEDIUM : Priority.LOW)
                    .status(TaskStatus.COMPLETED)
                    .assignedDate(today.minusDays(3 - i))
                    .completionDate(today.minusDays(3 - i).atTime(16, 0))
                    .notes("Completed and inspected")
                    .build());
        }

        // 6. An in-progress task and a maintenance issue.
        HousekeepingTask inProgress = taskRepository.save(HousekeepingTask.builder()
                .room(rooms.get(75))
                .assignedStaff(staff.get(2))
                .taskDescription("Bathroom deep clean and linen change")
                .priority(Priority.HIGH)
                .status(TaskStatus.IN_PROGRESS)
                .assignedDate(today)
                .dueDate(today)
                .build());
        inProgress.getRoom().setStatus(RoomStatus.CLEANING);
        roomRepository.save(inProgress.getRoom());

        Room maintenanceRoom = rooms.get(80);
        maintenanceRoom.setStatus(RoomStatus.MAINTENANCE);
        roomRepository.save(maintenanceRoom);
        maintenanceRepository.save(MaintenanceRequest.builder()
                .room(maintenanceRoom)
                .issueDescription("Geyser not heating; bathroom tap leaking")
                .priority(Priority.HIGH)
                .status(MaintenanceStatus.OPEN)
                .reportedAt(LocalDateTime.now().minusHours(4))
                .build());
    }

    // ---------------------------------------------------------- procurement

    private void seedProcurement(List<Vendor> vendors, List<Amenity> amenities, List<User> users, LocalDate today) {
        User purchaseUser = users.get(3);
        User admin = users.get(0);

        purchaseOrderRepository.save(purchaseOrder("PO-SEED-0001", vendors.get(0), PurchaseOrderStatus.DRAFT,
                amenities, purchaseUser, null, today, List.of(
                        new Object[]{0, 100, "18.00"},
                        new Object[]{5, 60, "25.00"})));

        purchaseOrderRepository.save(purchaseOrder("PO-SEED-0002", vendors.get(1), PurchaseOrderStatus.PENDING_APPROVAL,
                amenities, purchaseUser, null, today, List.of(
                        new Object[]{3, 120, "210.00"},
                        new Object[]{7, 40, "650.00"})));

        PurchaseOrder approved = purchaseOrder("PO-SEED-0003", vendors.get(2), PurchaseOrderStatus.APPROVED,
                amenities, purchaseUser, admin, today, List.of(
                        new Object[]{6, 40, "320.00"},
                        new Object[]{9, 80, "45.00"}));
        purchaseOrderRepository.save(approved);

        PurchaseOrder received = purchaseOrder("PO-SEED-0004", vendors.get(3), PurchaseOrderStatus.RECEIVED,
                amenities, purchaseUser, admin, today.minusDays(6), List.of(
                        new Object[]{1, 80, "95.00"},
                        new Object[]{4, 200, "12.00"}));
        received.getLines().forEach(l -> l.setReceivedQuantity(l.getQuantity()));
        received.setReceivedAt(today.minusDays(2).atTime(11, 0));
        purchaseOrderRepository.save(received);
    }

    private PurchaseOrder purchaseOrder(String number, Vendor vendor, PurchaseOrderStatus status,
                                        List<Amenity> amenities, User createdBy, User approvedBy,
                                        LocalDate orderDate, List<Object[]> lines) {
        PurchaseOrder po = PurchaseOrder.builder()
                .poNumber(number)
                .vendor(vendor)
                .orderDate(orderDate)
                .expectedDeliveryDate(orderDate.plusDays(5))
                .status(status)
                .createdBy(createdBy)
                .approvedBy(approvedBy)
                .approvedAt(approvedBy == null ? null : orderDate.atTime(10, 0))
                .notes("Seasonal stock replenishment")
                .build();
        BigDecimal total = BigDecimal.ZERO;
        for (Object[] line : lines) {
            Amenity amenity = amenities.get((Integer) line[0]);
            BigDecimal qty = BigDecimal.valueOf((Integer) line[1]);
            BigDecimal price = new BigDecimal((String) line[2]);
            BigDecimal lineTotal = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
            total = total.add(lineTotal);
            po.addLine(PurchaseOrderLine.builder()
                    .amenityId(amenity.getId())
                    .amenityName(amenity.getAmenityName())
                    .unit(amenity.getUnit())
                    .quantity(qty)
                    .unitPrice(price)
                    .lineTotal(lineTotal)
                    .receivedQuantity(BigDecimal.ZERO)
                    .build());
        }
        po.setTotalAmount(total);
        return po;
    }

    // ---------------------------------------------------------- booking helpers

    private Booking saveBooking(Guest guest, Room room, LocalDate checkIn, LocalDate checkOut,
                                int adults, int children, BookingStatus status) {
        long nights = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal nightly = tariffService.nightlyRate(room.getTariff(), checkIn);
        BigDecimal total = nightly.multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);
        String season = tariffService.resolveSeason(checkIn)
                .map(SeasonalTariff::getSeasonCode).orElse("NORMAL");
        LocalDate bookingDate = checkIn.minusDays(5);
        return bookingRepository.save(Booking.builder()
                .bookingRef("SS-" + bookingDate.format(REF_DATE) + "-"
                        + String.format("%04d", ++bookingRefSequence))
                .guest(guest)
                .room(room)
                .bookingDate(bookingDate)
                .checkInDate(checkIn)
                .checkOutDate(checkOut)
                .adults(adults)
                .children(children)
                .status(status)
                .nightlyTariff(nightly)
                .nights((int) nights)
                .totalAmount(total)
                .seasonCode(season)
                .createdAt(bookingDate.atTime(10, 0))
                .build());
    }

    private void saveCheckIn(Booking booking, LocalDateTime in, LocalDateTime out, CheckInStatus status) {
        checkInRepository.save(CheckIn.builder()
                .booking(booking)
                .actualCheckIn(in)
                .actualCheckOut(out)
                .status(status)
                .idVerified(true)
                .build());
    }

    private Bill saveBill(Booking booking, LocalDateTime generatedAt) {
        BigDecimal roomCharges = booking.getNightlyTariff()
                .multiply(BigDecimal.valueOf(booking.getNights()));
        BigDecimal tax = roomCharges.multiply(TAX).setScale(2, RoundingMode.HALF_UP);
        BigDecimal grand = roomCharges.add(tax).setScale(2, RoundingMode.HALF_UP);

        Bill bill = Bill.builder()
                .billNumber("INV-" + booking.getBookingRef().replace("SS-", ""))
                .booking(booking)
                .guest(booking.getGuest())
                .checkIn(checkInRepository.findByBookingId(booking.getId()).orElse(null))
                .roomCharges(roomCharges)
                .foodCharges(BigDecimal.ZERO)
                .additionalServices(BigDecimal.ZERO)
                .subtotal(roomCharges)
                .taxRate(TAX)
                .taxAmount(tax)
                .discount(BigDecimal.ZERO)
                .grandTotal(grand)
                .amountPaid(BigDecimal.ZERO)
                .balanceDue(grand)
                .paymentStatus(PaymentStatus.PENDING)
                .generatedAt(generatedAt)
                .build();
        bill.addLine(BillLine.builder()
                .lineType("ROOM")
                .description("Room " + booking.getRoom().getRoomNumber() + " ("
                        + booking.getRoom().getRoomType().getTypeName() + ") - "
                        + booking.getNights() + " night(s)")
                .quantity(BigDecimal.valueOf(booking.getNights()))
                .unitPrice(booking.getNightlyTariff())
                .lineTotal(roomCharges)
                .build());
        return billRepository.save(bill);
    }

    private void savePayment(Bill bill, BigDecimal amount, PaymentMethod method,
                             LocalDateTime paidAt, String reference) {
        BigDecimal paid = amount.setScale(2, RoundingMode.HALF_UP);
        paymentRepository.save(Payment.builder()
                .bill(bill)
                .amount(paid)
                .method(method)
                .referenceNo(reference)
                .paidAt(paidAt)
                .notes("Demo seeded payment")
                .build());
        bill.setAmountPaid(paid);
        bill.setBalanceDue(bill.getGrandTotal().subtract(paid).max(BigDecimal.ZERO));
        bill.setPaymentStatus(bill.getBalanceDue().compareTo(BigDecimal.ZERO) == 0
                ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID);
        billRepository.save(bill);
    }
}
