package com.hotel.controller;

import com.hotel.entity.RoomType;
import com.hotel.service.RoomTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/room-types")
public class RoomTypeController {

    private final RoomTypeService roomTypeService;

    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @GetMapping
    public List<RoomType> getAll() {
        return roomTypeService.findAll();
    }

    @GetMapping("/{id}")
    public RoomType getById(@PathVariable Long id) {
        return roomTypeService.findById(id);
    }

    @PostMapping
    public ResponseEntity<RoomType> create(@Valid @RequestBody RoomType roomType) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomTypeService.create(roomType));
    }

    @PutMapping("/{id}")
    public RoomType update(@PathVariable Long id, @Valid @RequestBody RoomType roomType) {
        return roomTypeService.update(id, roomType);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomTypeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
