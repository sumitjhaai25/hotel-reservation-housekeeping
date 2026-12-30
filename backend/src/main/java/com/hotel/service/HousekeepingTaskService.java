package com.hotel.service;

import com.hotel.entity.*;
import com.hotel.exception.BusinessRuleException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.repository.HousekeepingTaskRepository;
import com.hotel.repository.ReservationRepository;
import com.hotel.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class HousekeepingTaskService {

    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final RoomService roomService;
    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationService notificationService;

    public HousekeepingTaskService(HousekeepingTaskRepository housekeepingTaskRepository,
                                   RoomService roomService,
                                   RoomRepository roomRepository,
                                   ReservationRepository reservationRepository,
                                   NotificationService notificationService) {
        this.housekeepingTaskRepository = housekeepingTaskRepository;
        this.roomService = roomService;
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<HousekeepingTask> findAll() {
        return housekeepingTaskRepository.findAll();
    }

    @Transactional(readOnly = true)
    public HousekeepingTask findById(Long id) {
        return housekeepingTaskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("HousekeepingTask not found with id: " + id));
    }

    public HousekeepingTask create(HousekeepingTask task) {
        Room room = resolveRoom(task);
        Reservation reservation = resolveOptionalReservation(task);

        task.setTaskId(null);
        task.setRoom(room);
        task.setReservation(reservation);
        if (task.getTaskDate() == null) {
            task.setTaskDate(LocalDateTime.now());
        }
        HousekeepingTask saved = housekeepingTaskRepository.save(task);
        syncRoomReadiness(room, saved.getTaskStatus());
        notificationService.notifyHousekeepingSms(saved);
        return saved;
    }

    public HousekeepingTask update(Long id, HousekeepingTask updated) {
        HousekeepingTask existing = findById(id);
        Room room = resolveRoom(updated);
        Reservation reservation = resolveOptionalReservation(updated);

        existing.setRoom(room);
        existing.setReservation(reservation);
        existing.setTaskDate(updated.getTaskDate() != null ? updated.getTaskDate() : existing.getTaskDate());
        existing.setTaskType(updated.getTaskType());
        existing.setAssignedTo(updated.getAssignedTo());
        existing.setTaskStatus(updated.getTaskStatus());
        existing.setRemarks(updated.getRemarks());

        HousekeepingTask saved = housekeepingTaskRepository.save(existing);
        syncRoomReadiness(room, saved.getTaskStatus());
        return saved;
    }

    public HousekeepingTask complete(Long id) {
        HousekeepingTask existing = findById(id);
        existing.setTaskStatus(TaskStatus.COMPLETED);
        HousekeepingTask saved = housekeepingTaskRepository.save(existing);
        syncRoomReadiness(existing.getRoom(), TaskStatus.COMPLETED);
        return saved;
    }

    public void delete(Long id) {
        HousekeepingTask existing = findById(id);
        housekeepingTaskRepository.delete(existing);
    }

    private Room resolveRoom(HousekeepingTask task) {
        if (task.getRoom() == null || task.getRoom().getRoomId() == null) {
            throw new BusinessRuleException("Room id is required");
        }
        return roomService.findById(task.getRoom().getRoomId());
    }

    private Reservation resolveOptionalReservation(HousekeepingTask task) {
        if (task.getReservation() == null || task.getReservation().getReservationId() == null) {
            return null;
        }
        Long reservationId = task.getReservation().getReservationId();
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));
    }

    private void syncRoomReadiness(Room room, TaskStatus taskStatus) {
        if (room.getRoomStatus() == RoomStatus.OUT_OF_SERVICE) {
            return;
        }
        if (taskStatus == TaskStatus.COMPLETED && room.getRoomStatus() == RoomStatus.CLEANING) {
            room.setRoomStatus(RoomStatus.READY);
            roomRepository.save(room);
        } else if ((taskStatus == TaskStatus.PENDING || taskStatus == TaskStatus.IN_PROGRESS)
                && room.getRoomStatus() == RoomStatus.READY) {
            room.setRoomStatus(RoomStatus.CLEANING);
            roomRepository.save(room);
        }
    }
}
