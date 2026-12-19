package com.hotel.service;

import com.hotel.entity.Room;
import com.hotel.entity.RoomType;
import com.hotel.exception.BusinessRuleException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.repository.HousekeepingTaskRepository;
import com.hotel.repository.ReservationRepository;
import com.hotel.repository.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeService roomTypeService;
    private final ReservationRepository reservationRepository;
    private final HousekeepingTaskRepository housekeepingTaskRepository;

    public RoomService(RoomRepository roomRepository,
                       RoomTypeService roomTypeService,
                       ReservationRepository reservationRepository,
                       HousekeepingTaskRepository housekeepingTaskRepository) {
        this.roomRepository = roomRepository;
        this.roomTypeService = roomTypeService;
        this.reservationRepository = reservationRepository;
        this.housekeepingTaskRepository = housekeepingTaskRepository;
    }

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Room> getAvailableRooms(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BusinessRuleException("Both 'from' and 'to' dates are required");
        }
        if (!to.isAfter(from)) {
            throw new BusinessRuleException("'to' date must be after 'from' date");
        }
        return roomRepository.findAvailableRooms(from, to);
    }

    public Room create(Room room) {
        String number = room.getRoomNumber().trim();
        if (roomRepository.findByRoomNumberIgnoreCase(number).isPresent()) {
            throw new BusinessRuleException("Room number '" + number + "' already exists", HttpStatus.CONFLICT);
        }
        RoomType roomType = resolveRoomType(room);
        room.setRoomId(null);
        room.setRoomNumber(number);
        room.setRoomType(roomType);
        return roomRepository.save(room);
    }

    public Room update(Long id, Room updated) {
        Room existing = findById(id);
        String number = updated.getRoomNumber().trim();
        if (roomRepository.existsByRoomNumberIgnoreCaseAndRoomIdNot(number, id)) {
            throw new BusinessRuleException("Room number '" + number + "' already exists", HttpStatus.CONFLICT);
        }
        RoomType roomType = resolveRoomType(updated);
        existing.setRoomNumber(number);
        existing.setFloor(updated.getFloor());
        existing.setRoomType(roomType);
        existing.setRoomStatus(updated.getRoomStatus());
        existing.setActive(updated.getActive());
        return roomRepository.save(existing);
    }

    public void delete(Long id) {
        Room existing = findById(id);
        if (reservationRepository.existsByRoomRoomId(id) || housekeepingTaskRepository.existsByRoomRoomId(id)) {
            throw new BusinessRuleException("Cannot delete Room '" + existing.getRoomNumber()
                    + "' because it has reservations or housekeeping tasks; deactivate it instead", HttpStatus.CONFLICT);
        }
        roomRepository.delete(existing);
    }

    private RoomType resolveRoomType(Room room) {
        if (room.getRoomType() == null || room.getRoomType().getRoomTypeId() == null) {
            throw new BusinessRuleException("RoomType id is required");
        }
        return roomTypeService.findById(room.getRoomType().getRoomTypeId());
    }
}
