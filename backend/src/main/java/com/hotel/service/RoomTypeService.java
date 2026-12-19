package com.hotel.service;

import com.hotel.entity.RoomType;
import com.hotel.exception.BusinessRuleException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.RoomTypeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class RoomTypeService {

    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;

    public RoomTypeService(RoomTypeRepository roomTypeRepository, RoomRepository roomRepository) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomType> findAll() {
        return roomTypeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public RoomType findById(Long id) {
        return roomTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType not found with id: " + id));
    }

    public RoomType create(RoomType roomType) {
        if (roomTypeRepository.findByTypeNameIgnoreCase(roomType.getTypeName().trim()).isPresent()) {
            throw new BusinessRuleException("RoomType with name '" + roomType.getTypeName() + "' already exists", HttpStatus.CONFLICT);
        }
        roomType.setRoomTypeId(null);
        roomType.setTypeName(roomType.getTypeName().trim());
        return roomTypeRepository.save(roomType);
    }

    public RoomType update(Long id, RoomType updated) {
        RoomType existing = findById(id);
        if (roomTypeRepository.existsByTypeNameIgnoreCaseAndRoomTypeIdNot(updated.getTypeName().trim(), id)) {
            throw new BusinessRuleException("RoomType with name '" + updated.getTypeName() + "' already exists", HttpStatus.CONFLICT);
        }
        existing.setTypeName(updated.getTypeName().trim());
        existing.setDescription(updated.getDescription());
        existing.setBaseRate(updated.getBaseRate());
        existing.setMaxOccupancy(updated.getMaxOccupancy());
        return roomTypeRepository.save(existing);
    }

    public void delete(Long id) {
        RoomType existing = findById(id);
        if (roomRepository.existsByRoomTypeRoomTypeId(id)) {
            throw new BusinessRuleException("Cannot delete RoomType '" + existing.getTypeName() + "' because rooms are assigned to it", HttpStatus.CONFLICT);
        }
        roomTypeRepository.delete(existing);
    }
}
