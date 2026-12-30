package com.hotel.service;

import com.hotel.entity.*;
import com.hotel.exception.BusinessRuleException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.repository.HousekeepingTaskRepository;
import com.hotel.repository.ReservationRepository;
import com.hotel.repository.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final GuestService guestService;
    private final RoomService roomService;
    private final RoomRepository roomRepository;
    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final NotificationService notificationService;

    public ReservationService(ReservationRepository reservationRepository,
                              GuestService guestService,
                              RoomService roomService,
                              RoomRepository roomRepository,
                              HousekeepingTaskRepository housekeepingTaskRepository,
                              NotificationService notificationService) {
        this.reservationRepository = reservationRepository;
        this.guestService = guestService;
        this.roomService = roomService;
        this.roomRepository = roomRepository;
        this.housekeepingTaskRepository = housekeepingTaskRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Reservation> findAll() {
        return reservationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Reservation findById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + id));
    }

    public Reservation create(Reservation reservation) {
        String number = reservation.getReservationNumber().trim();
        if (reservationRepository.findByReservationNumberIgnoreCase(number).isPresent()) {
            throw new BusinessRuleException("Reservation number '" + number + "' already exists", HttpStatus.CONFLICT);
        }
        Guest guest = resolveGuest(reservation);
        Room room = resolveRoom(reservation);
        validateReservationRules(room, reservation, null);

        reservation.setReservationId(null);
        reservation.setReservationNumber(number);
        reservation.setGuest(guest);
        reservation.setRoom(room);
        reservation.setBookingStatus(BookingStatus.CONFIRMED);
        reservation.setTotalAmount(calculateTotalAmount(room, reservation));
        Reservation saved = reservationRepository.save(reservation);
        notificationService.notifyReservationEvent(saved, "CONFIRMED");
        notificationService.notifyReservationSms(saved, "CONFIRMED");
        return saved;
    }

    public Reservation update(Long id, Reservation updated) {
        Reservation existing = findById(id);
        if (existing.getBookingStatus() == BookingStatus.CHECKED_OUT || existing.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot modify a reservation that is already " + existing.getBookingStatus(), HttpStatus.CONFLICT);
        }
        String number = updated.getReservationNumber().trim();
        if (reservationRepository.existsByReservationNumberIgnoreCaseAndReservationIdNot(number, id)) {
            throw new BusinessRuleException("Reservation number '" + number + "' already exists", HttpStatus.CONFLICT);
        }
        Guest guest = resolveGuest(updated);
        Room room = resolveRoom(updated);
        if (existing.getBookingStatus() == BookingStatus.CHECKED_IN
                && !existing.getRoom().getRoomId().equals(room.getRoomId())) {
            throw new BusinessRuleException("Cannot change room after guest has checked in", HttpStatus.CONFLICT);
        }
        validateReservationRules(room, updated, id);

        existing.setReservationNumber(number);
        existing.setGuest(guest);
        existing.setRoom(room);
        existing.setCheckInDate(updated.getCheckInDate());
        existing.setCheckOutDate(updated.getCheckOutDate());
        existing.setGuestCount(updated.getGuestCount());
        existing.setTotalAmount(calculateTotalAmount(room, updated));
        return reservationRepository.save(existing);
    }

    public Reservation checkIn(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Only CONFIRMED reservations can be checked in", HttpStatus.CONFLICT);
        }
        Room room = reservation.getRoom();
        if (!Boolean.TRUE.equals(room.getActive()) || room.getRoomStatus() == RoomStatus.OUT_OF_SERVICE) {
            throw new BusinessRuleException("Room '" + room.getRoomNumber() + "' is not active or is out of service", HttpStatus.CONFLICT);
        }
        if (room.getRoomStatus() == RoomStatus.CLEANING || room.getRoomStatus() == RoomStatus.OCCUPIED) {
            throw new BusinessRuleException("Room '" + room.getRoomNumber() + "' is currently " + room.getRoomStatus() + " and not ready for check-in", HttpStatus.CONFLICT);
        }

        reservation.setBookingStatus(BookingStatus.CHECKED_IN);
        room.setRoomStatus(RoomStatus.OCCUPIED);
        roomRepository.save(room);
        Reservation saved = reservationRepository.save(reservation);
        notificationService.notifyReservationEvent(saved, "CHECKED_IN");
        return saved;
    }

    public Reservation checkOut(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getBookingStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessRuleException("Only CHECKED_IN reservations can be checked out", HttpStatus.CONFLICT);
        }
        Room room = reservation.getRoom();
        reservation.setBookingStatus(BookingStatus.CHECKED_OUT);
        room.setRoomStatus(RoomStatus.CLEANING);
        roomRepository.save(room);
        Reservation saved = reservationRepository.save(reservation);

        HousekeepingTask task = housekeepingTaskRepository
                .findFirstByReservationReservationIdOrderByTaskDateDesc(saved.getReservationId())
                .orElseGet(HousekeepingTask::new);
        task.setRoom(room);
        task.setReservation(saved);
        task.setTaskDate(LocalDateTime.now());
        task.setTaskType(TaskType.CHECKOUT_CLEANING);
        task.setTaskStatus(TaskStatus.PENDING);
        if (task.getRemarks() == null || task.getRemarks().isBlank()) {
            task.setRemarks("Auto-generated checkout cleaning for reservation " + saved.getReservationNumber());
        }
        HousekeepingTask savedTask = housekeepingTaskRepository.save(task);
        notificationService.notifyReservationEvent(saved, "CHECKED_OUT");
        notificationService.notifyHousekeepingSms(savedTask);

        return saved;
    }

    public Reservation cancel(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Only CONFIRMED reservations can be cancelled", HttpStatus.CONFLICT);
        }
        reservation.setBookingStatus(BookingStatus.CANCELLED);
        Reservation saved = reservationRepository.save(reservation);
        notificationService.notifyReservationEvent(saved, "CANCELLED");
        return saved;
    }

    public void delete(Long id) {
        Reservation existing = findById(id);
        if (existing.getBookingStatus() == BookingStatus.CHECKED_IN || existing.getBookingStatus() == BookingStatus.CHECKED_OUT) {
            throw new BusinessRuleException("Cannot delete a reservation that is " + existing.getBookingStatus() + "; cancel before check-in instead", HttpStatus.CONFLICT);
        }
        if (housekeepingTaskRepository.existsByReservationReservationId(id)) {
            throw new BusinessRuleException("Cannot delete reservation because housekeeping tasks reference it", HttpStatus.CONFLICT);
        }
        reservationRepository.delete(existing);
    }

    private Guest resolveGuest(Reservation reservation) {
        if (reservation.getGuest() == null || reservation.getGuest().getGuestId() == null) {
            throw new BusinessRuleException("Guest id is required");
        }
        return guestService.findById(reservation.getGuest().getGuestId());
    }

    private Room resolveRoom(Reservation reservation) {
        if (reservation.getRoom() == null || reservation.getRoom().getRoomId() == null) {
            throw new BusinessRuleException("Room id is required");
        }
        return roomService.findById(reservation.getRoom().getRoomId());
    }

    private void validateReservationRules(Room room, Reservation reservation, Long excludeReservationId) {
        if (!Boolean.TRUE.equals(room.getActive()) || room.getRoomStatus() == RoomStatus.OUT_OF_SERVICE) {
            throw new BusinessRuleException("Room '" + room.getRoomNumber() + "' is inactive or out of service", HttpStatus.CONFLICT);
        }
        if (reservation.getCheckInDate() == null || reservation.getCheckOutDate() == null) {
            throw new BusinessRuleException("Check-in and check-out dates are required");
        }
        if (!reservation.getCheckOutDate().isAfter(reservation.getCheckInDate())) {
            throw new BusinessRuleException("Check-out date must be after check-in date");
        }
        if (reservation.getGuestCount() == null || reservation.getGuestCount() < 1) {
            throw new BusinessRuleException("Guest count must be at least 1");
        }
        if (reservation.getGuestCount() > room.getRoomType().getMaxOccupancy()) {
            throw new BusinessRuleException("Guest count (" + reservation.getGuestCount()
                    + ") exceeds max occupancy (" + room.getRoomType().getMaxOccupancy() + ") for room " + room.getRoomNumber());
        }
        List<Reservation> overlapping = reservationRepository.findOverlappingActiveReservations(
                room.getRoomId(),
                reservation.getCheckInDate(),
                reservation.getCheckOutDate(),
                excludeReservationId
        );
        if (!overlapping.isEmpty()) {
            throw new BusinessRuleException("Room '" + room.getRoomNumber()
                    + "' is already reserved for the selected date range", HttpStatus.CONFLICT);
        }
    }

    private BigDecimal calculateTotalAmount(Room room, Reservation reservation) {
        long nights = ChronoUnit.DAYS.between(reservation.getCheckInDate(), reservation.getCheckOutDate());
        return room.getRoomType().getBaseRate().multiply(BigDecimal.valueOf(nights));
    }
}
