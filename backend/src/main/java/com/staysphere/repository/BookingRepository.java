package com.staysphere.repository;

import com.staysphere.entity.Booking;
import com.staysphere.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    Optional<Booking> findByBookingRef(String bookingRef);

    boolean existsByBookingRef(String bookingRef);

    long countByStatus(BookingStatus status);

    long countByCheckInDateAndStatus(LocalDate date, BookingStatus status);

    long countByCheckOutDateAndStatus(LocalDate date, BookingStatus status);

    List<Booking> findTop8ByOrderByCreatedAtDesc();

    List<Booking> findTop10ByStatusAndCheckInDateAfterOrderByCheckInDateAsc(BookingStatus status, LocalDate date);

    List<Booking> findByCheckInDateAndStatusOrderByBookingRef(LocalDate date, BookingStatus status);

    List<Booking> findByCheckOutDateAndStatusOrderByBookingRef(LocalDate date, BookingStatus status);

    @Query("""
            select b from Booking b
            where b.room.id = :roomId
              and b.status in (com.staysphere.enums.BookingStatus.PENDING,
                               com.staysphere.enums.BookingStatus.CONFIRMED,
                               com.staysphere.enums.BookingStatus.CHECKED_IN)
              and b.checkInDate < :checkOut
              and b.checkOutDate > :checkIn
              and (:excludeId is null or b.id <> :excludeId)
            """)
    List<Booking> findOverlapping(@Param("roomId") Long roomId,
                                  @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut,
                                  @Param("excludeId") Long excludeId);

    @Query("select b.status, count(b) from Booking b group by b.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
            select year(b.checkInDate), month(b.checkInDate), count(b)
            from Booking b
            where b.checkInDate >= :from
            group by year(b.checkInDate), month(b.checkInDate)
            """)
    List<Object[]> monthlyBookingTrend(@Param("from") LocalDate from);

    @Query("select b from Booking b where b.checkInDate between :from and :to order by b.checkInDate")
    List<Booking> findForPeriod(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select count(b) from Booking b
            where b.guest.id = :guestId
              and b.status in (com.staysphere.enums.BookingStatus.CHECKED_OUT,
                               com.staysphere.enums.BookingStatus.CHECKED_IN)
            """)
    long countCompletedStaysByGuest(@Param("guestId") Long guestId);

    @Query("""
            select b.guest.id, count(b) from Booking b
            where b.status = com.staysphere.enums.BookingStatus.CHECKED_OUT
            group by b.guest.id
            having count(b) > 1
            """)
    List<Object[]> repeatGuests();
}
