package com.hotel.repository;

import com.hotel.entity.HousekeepingTask;
import com.hotel.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {
    boolean existsByRoomRoomId(Long roomId);
    boolean existsByReservationReservationId(Long reservationId);
    Optional<HousekeepingTask> findFirstByReservationReservationIdOrderByTaskDateDesc(Long reservationId);
    List<HousekeepingTask> findByTaskStatus(TaskStatus taskStatus);
    List<HousekeepingTask> findByRoomRoomIdOrderByTaskDateDesc(Long roomId);
}
