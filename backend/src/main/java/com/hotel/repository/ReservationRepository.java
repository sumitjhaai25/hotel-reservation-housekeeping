package com.hotel.repository;

import com.hotel.entity.BookingStatus;
import com.hotel.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Optional<Reservation> findByReservationNumberIgnoreCase(String reservationNumber);
    boolean existsByReservationNumberIgnoreCaseAndReservationIdNot(String reservationNumber, Long reservationId);
    boolean existsByRoomRoomId(Long roomId);
    boolean existsByGuestGuestId(Long guestId);
    List<Reservation> findByBookingStatus(BookingStatus bookingStatus);

    @Query("""
        SELECT res FROM Reservation res
        WHERE res.room.roomId = :roomId
          AND res.bookingStatus IN (
              com.hotel.entity.BookingStatus.CONFIRMED,
              com.hotel.entity.BookingStatus.CHECKED_IN
          )
          AND res.checkInDate < :checkOutDate
          AND res.checkOutDate > :checkInDate
          AND (:excludeReservationId IS NULL OR res.reservationId <> :excludeReservationId)
        """)
    List<Reservation> findOverlappingActiveReservations(
            @Param("roomId") Long roomId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate,
            @Param("excludeReservationId") Long excludeReservationId
    );
}
