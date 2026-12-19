package com.hotel.controller;

import com.hotel.entity.HousekeepingTask;
import com.hotel.service.HousekeepingTaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/housekeeping-tasks")
public class HousekeepingTaskController {

    private final HousekeepingTaskService housekeepingTaskService;

    public HousekeepingTaskController(HousekeepingTaskService housekeepingTaskService) {
        this.housekeepingTaskService = housekeepingTaskService;
    }

    @GetMapping
    public List<HousekeepingTask> getAll() {
        return housekeepingTaskService.findAll();
    }

    @GetMapping("/{id}")
    public HousekeepingTask getById(@PathVariable Long id) {
        return housekeepingTaskService.findById(id);
    }

    @PostMapping
    public ResponseEntity<HousekeepingTask> create(@Valid @RequestBody HousekeepingTask task) {
        return ResponseEntity.status(HttpStatus.CREATED).body(housekeepingTaskService.create(task));
    }

    @PutMapping("/{id}")
    public HousekeepingTask update(@PathVariable Long id, @Valid @RequestBody HousekeepingTask task) {
        return housekeepingTaskService.update(id, task);
    }

    @PostMapping("/{id}/complete")
    public HousekeepingTask complete(@PathVariable Long id) {
        return housekeepingTaskService.complete(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        housekeepingTaskService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
