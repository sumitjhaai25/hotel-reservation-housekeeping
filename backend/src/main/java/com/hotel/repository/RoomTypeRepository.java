package com.hotel.repository;

import com.hotel.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    Optional<RoomType> findByTypeNameIgnoreCase(String typeName);
    boolean existsByTypeNameIgnoreCaseAndRoomTypeIdNot(String typeName, Long roomTypeId);
}
