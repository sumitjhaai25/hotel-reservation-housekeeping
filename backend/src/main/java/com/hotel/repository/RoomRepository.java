package com.hotel.repository;

import com.hotel.entity.Room;
import com.hotel.entity.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomNumberIgnoreCase(String roomNumber);
    boolean existsByRoomNumberIgnoreCaseAndRoomIdNot(String roomNumber, Long roomId);
    boolean existsByRoomTypeRoomTypeId(Long roomTypeId);
    List<Room> findByRoomStatus(RoomStatus roomStatus);

    @Query("""
        SELECT r FROM Room r
        WHERE r.active = true
          AND r.roomStatus <> com.hotel.entity.RoomStatus.OUT_OF_SERVICE
          AND r.roomId NOT IN (
              SELECT res.room.roomId FROM Reservation res
              WHERE res.bookingStatus IN (
                  com.hotel.entity.BookingStatus.CONFIRMED,
                  com.hotel.entity.BookingStatus.CHECKED_IN
              )
              AND res.checkInDate < :toDate
              AND res.checkOutDate > :fromDate
          )
        ORDER BY r.roomNumber ASC
        """)
    List<Room> findAvailableRooms(@Param("fromDate") LocalDate fromDate,
                                  @Param("toDate") LocalDate toDate);
}
