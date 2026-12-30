import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { HousekeepingTask, Room, TaskStatus, TaskType } from '../../models/hotel.models';
import { HousekeepingService } from '../../services/housekeeping.service';
import { RoomService } from '../../services/room.service';

@Component({
  selector: 'app-housekeeping',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header">
      <h2 class="h4 mb-0">Housekeeping Task Board &amp; Room Status</h2>
    </div>

    <app-alert-banner [error]="error" [success]="success" (dismiss)="error = ''; success = ''"></app-alert-banner>

    <div class="row g-4 mb-4">
      <div class="col-lg-4">
        <div class="card table-card bg-white p-3">
          <h5 class="h6 mb-3">{{ editingId ? 'Update Housekeeping Task' : 'Assign Housekeeping Task' }}</h5>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="mb-2">
              <label class="form-label">Room *</label>
              <select class="form-select" formControlName="roomId">
                <option [ngValue]="0" disabled>Select room</option>
                @for (r of rooms; track r.roomId) {
                  <option [ngValue]="r.roomId">Room {{ r.roomNumber }} ({{ r.roomStatus }})</option>
                }
              </select>
            </div>
            <div class="mb-2">
              <label class="form-label">Task Type *</label>
              <select class="form-select" formControlName="taskType">
                <option value="CHECKOUT_CLEANING">CHECKOUT CLEANING</option>
                <option value="ROUTINE">ROUTINE</option>
                <option value="DEEP_CLEAN">DEEP CLEAN</option>
                <option value="MAINTENANCE">MAINTENANCE</option>
              </select>
            </div>
            <div class="mb-2">
              <label class="form-label">Assigned To</label>
              <input type="text" class="form-control" formControlName="assignedTo" placeholder="Staff name">
            </div>
            <div class="mb-2">
              <label class="form-label">Task Status *</label>
              <select class="form-select" formControlName="taskStatus">
                <option value="PENDING">PENDING</option>
                <option value="IN_PROGRESS">IN PROGRESS</option>
                <option value="COMPLETED">COMPLETED</option>
              </select>
            </div>
            <div class="mb-3">
              <label class="form-label">Remarks</label>
              <textarea class="form-control" rows="2" formControlName="remarks"></textarea>
            </div>
            <div class="d-flex gap-2">
              <button type="submit" class="btn btn-primary" [disabled]="saving">
                {{ editingId ? 'Update Task' : 'Create Task' }}
              </button>
              @if (editingId) {
                <button type="button" class="btn btn-outline-secondary" (click)="resetForm()">Cancel</button>
              }
            </div>
          </form>
        </div>
      </div>

      <div class="col-lg-8">
        <div class="card table-card bg-white mb-4">
          <div class="card-header bg-white">
            <h5 class="h6 mb-0">Housekeeping Tasks</h5>
          </div>
          <div class="table-responsive">
            <table class="table table-hover mb-0 align-middle">
              <thead class="table-light">
                <tr>
                  <th>Room</th>
                  <th>Type</th>
                  <th>Assigned To</th>
                  <th>Status</th>
                  <th>Remarks</th>
                  <th class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (t of tasks; track t.taskId) {
                  <tr>
                    <td class="fw-semibold tabular-nums">{{ getRoomNumber(t) }}</td>
                    <td class="small">{{ t.taskType.replaceAll('_', ' ') }}</td>
                    <td>{{ t.assignedTo || '-' }}</td>
                    <td><app-status-badge [status]="t.taskStatus"></app-status-badge></td>
                    <td class="small text-muted">{{ t.remarks || '-' }}</td>
                    <td class="text-end text-nowrap">
                      @if (t.taskStatus !== 'COMPLETED') {
                        <button class="btn btn-sm btn-success me-1" (click)="complete(t)">Complete</button>
                      }
                      <button class="btn btn-sm btn-outline-primary" (click)="edit(t)">Edit</button>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="text-center text-muted py-3">No housekeeping tasks found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>

        <div class="card table-card bg-white">
          <div class="card-header bg-white">
            <h5 class="h6 mb-0">Room Readiness Overview</h5>
          </div>
          <div class="card-body">
            <div class="row g-2">
              @for (r of rooms; track r.roomId) {
                <div class="col-md-3 col-sm-4 col-6">
                  <div class="border rounded p-2 d-flex justify-content-between align-items-center">
                    <span class="fw-semibold tabular-nums">{{ r.roomNumber }}</span>
                    <app-status-badge [status]="r.roomStatus"></app-status-badge>
                  </div>
                </div>
              }
            </div>
          </div>
        </div>
      </div>
    </div>
  `
})
export class HousekeepingComponent implements OnInit {
  tasks: HousekeepingTask[] = [];
  rooms: Room[] = [];
  editingId: number | null = null;
  editingReservation: HousekeepingTask['reservation'] = null;
  editingTaskDate: string | null = null;
  saving = false;
  error = '';
  success = '';

  form = this.fb.nonNullable.group({
    roomId: [0, [Validators.required, Validators.min(1)]],
    taskType: ['ROUTINE' as TaskType, [Validators.required]],
    assignedTo: ['', [Validators.maxLength(100)]],
    taskStatus: ['PENDING' as TaskStatus, [Validators.required]],
    remarks: ['', [Validators.maxLength(500)]]
  });

  constructor(
    private fb: FormBuilder,
    private housekeepingService: HousekeepingService,
    private roomService: RoomService
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    forkJoin({
      tasks: this.housekeepingService.getAll(),
      rooms: this.roomService.getAll()
    }).subscribe({
      next: ({ tasks, rooms }) => {
        this.tasks = tasks;
        this.rooms = rooms;
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    this.error = '';
    const v = this.form.getRawValue();
    const payload: HousekeepingTask = {
      room: { roomId: v.roomId },
      reservation: this.editingId && this.editingReservation?.reservationId
        ? { reservationId: this.editingReservation.reservationId }
        : null,
      taskDate: this.editingId && this.editingTaskDate
        ? this.editingTaskDate
        : new Date().toISOString().slice(0, 19),
      taskType: v.taskType,
      assignedTo: v.assignedTo,
      taskStatus: v.taskStatus,
      remarks: v.remarks
    };
    const request = this.editingId
      ? this.housekeepingService.update(this.editingId, payload)
      : this.housekeepingService.create(payload);

    request.subscribe({
      next: () => {
        this.success = this.editingId ? 'Task updated.' : 'Task created.';
        this.saving = false;
        this.resetForm();
        this.load();
      },
      error: (err: Error) => {
        this.error = err.message;
        this.saving = false;
      }
    });
  }

  complete(task: HousekeepingTask): void {
    if (!task.taskId) return;
    this.housekeepingService.complete(task.taskId).subscribe({
      next: () => {
        this.success = `Task completed. Room ${this.getRoomNumber(task)} is now READY.`;
        this.load();
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  edit(task: HousekeepingTask): void {
    this.editingId = task.taskId ?? null;
    this.editingReservation = task.reservation ?? null;
    this.editingTaskDate = task.taskDate ?? null;
    this.form.patchValue({
      roomId: task.room.roomId ?? 0,
      taskType: task.taskType,
      assignedTo: task.assignedTo ?? '',
      taskStatus: task.taskStatus,
      remarks: task.remarks ?? ''
    });
  }

  resetForm(): void {
    this.editingId = null;
    this.editingReservation = null;
    this.editingTaskDate = null;
    this.form.reset({
      roomId: 0,
      taskType: 'ROUTINE',
      assignedTo: '',
      taskStatus: 'PENDING',
      remarks: ''
    });
  }

  getRoomNumber(task: HousekeepingTask): string {
    return 'roomNumber' in task.room ? task.room.roomNumber : `#${task.room.roomId}`;
  }
}
