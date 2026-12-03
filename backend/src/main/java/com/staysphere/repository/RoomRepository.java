package com.staysphere.repository;

import com.staysphere.entity.Room;
import com.staysphere.enums.RoomStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    Optional<Room> findByRoomNumber(String roomNumber);

    boolean existsByRoomNumber(String roomNumber);

    long countByStatus(RoomStatus status);

    List<Room> findByStatusIn(List<RoomStatus> statuses);

    @Query("select count(r) from Room r where r.roomType.id = :roomTypeId")
    long countByRoomTypeId(@Param("roomTypeId") Long roomTypeId);

    /**
     * Row-level lock used to serialise concurrent bookings for the same room
     * (Oracle: SELECT ... FOR UPDATE). Prevents two transactions from both seeing
     * the room as free.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    /**
     * Rooms free for the requested range. Overlap follows
     * existing_check_in &lt; requested_check_out AND existing_check_out &gt; requested_check_in.
     * Only statuses that hold the room are considered.
     */
    @Query("""
            select r from Room r
            where r.status <> com.staysphere.enums.RoomStatus.OUT_OF_SERVICE
              and not exists (
                select b from Booking b
                where b.room = r
                  and b.status in (com.staysphere.enums.BookingStatus.PENDING,
                                   com.staysphere.enums.BookingStatus.CONFIRMED,
                                   com.staysphere.enums.BookingStatus.CHECKED_IN)
                  and b.checkInDate < :checkOut
                  and b.checkOutDate > :checkIn
              )
            order by r.roomNumber
            """)
    List<Room> findAvailable(@Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);

    @Query("""
            select r from Room r
            where r.status <> com.staysphere.enums.RoomStatus.OUT_OF_SERVICE
              and r.roomType.id = :roomTypeId
              and not exists (
                select b from Booking b
                where b.room = r
                  and b.status in (com.staysphere.enums.BookingStatus.PENDING,
                                   com.staysphere.enums.BookingStatus.CONFIRMED,
                                   com.staysphere.enums.BookingStatus.CHECKED_IN)
                  and b.checkInDate < :checkOut
                  and b.checkOutDate > :checkIn
              )
            order by r.roomNumber
            """)
    List<Room> findAvailableByType(@Param("checkIn") LocalDate checkIn,
                                   @Param("checkOut") LocalDate checkOut,
                                   @Param("roomTypeId") Long roomTypeId);

    @Query("""
            select r.roomType.typeName, count(r), sum(case when r.status = com.staysphere.enums.RoomStatus.OCCUPIED then 1 else 0 end)
            from Room r group by r.roomType.typeName order by r.roomType.typeName
            """)
    List<Object[]> occupancyByRoomType();
}
