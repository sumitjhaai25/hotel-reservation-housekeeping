import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Room, RoomStatus, RoomType } from '../../models/hotel.models';
import { RoomService } from '../../services/room.service';
import { RoomTypeService } from '../../services/room-type.service';

@Component({
  selector: 'app-rooms',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header">
      <h2 class="h4 mb-0">Room Inventory</h2>
      <div class="d-flex gap-2">
        <input type="text" class="form-control form-control-sm" placeholder="Filter by room #..." [(ngModel)]="searchTerm">
        <select class="form-select form-select-sm" [(ngModel)]="statusFilter">
          <option value="">All Statuses</option>
          <option value="READY">READY</option>
          <option value="OCCUPIED">OCCUPIED</option>
          <option value="CLEANING">CLEANING</option>
          <option value="OUT_OF_SERVICE">OUT OF SERVICE</option>
        </select>
      </div>
    </div>

    <app-alert-banner [error]="error" [success]="success" (dismiss)="error = ''; success = ''"></app-alert-banner>

    <div class="row g-4">
      <div class="col-lg-4">
        <div class="card table-card bg-white p-3">
          <h5 class="h6 mb-3">{{ editingId ? 'Edit Room' : 'Add Room' }}</h5>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="mb-3">
              <label class="form-label">Room Number *</label>
              <input type="text" class="form-control" formControlName="roomNumber">
              @if (form.controls.roomNumber.touched && form.controls.roomNumber.invalid) {
                <div class="text-danger small mt-1">Room number is required.</div>
              }
            </div>
            <div class="mb-3">
              <label class="form-label">Floor *</label>
              <input type="number" class="form-control" formControlName="floor">
            </div>
            <div class="mb-3">
              <label class="form-label">Room Type *</label>
              <select class="form-select" formControlName="roomTypeId">
                <option [ngValue]="0" disabled>Select room type</option>
                @for (rt of roomTypes; track rt.roomTypeId) {
                  <option [ngValue]="rt.roomTypeId">{{ rt.typeName }} ({{ rt.baseRate | number:'1.2-2' }})</option>
                }
              </select>
              @if (form.controls.roomTypeId.touched && form.controls.roomTypeId.invalid) {
                <div class="text-danger small mt-1">Please select a room type.</div>
              }
            </div>
            <div class="mb-3">
              <label class="form-label">Room Status *</label>
              <select class="form-select" formControlName="roomStatus">
                <option value="READY">READY</option>
                <option value="OCCUPIED">OCCUPIED</option>
                <option value="CLEANING">CLEANING</option>
                <option value="OUT_OF_SERVICE">OUT_OF_SERVICE</option>
              </select>
            </div>
            <div class="form-check mb-3">
              <input class="form-check-input" type="checkbox" id="activeCheck" formControlName="active">
              <label class="form-check-label" for="activeCheck">Active</label>
            </div>
            <div class="d-flex gap-2">
              <button type="submit" class="btn btn-primary" [disabled]="saving">
                {{ editingId ? 'Update' : 'Create' }}
              </button>
              @if (editingId) {
                <button type="button" class="btn btn-outline-secondary" (click)="resetForm()">Cancel</button>
              }
            </div>
          </form>
        </div>
      </div>

      <div class="col-lg-8">
        <div class="card table-card bg-white">
          <div class="table-responsive">
            <table class="table table-hover mb-0 align-middle">
              <thead class="table-light">
                <tr>
                  <th>Room #</th>
                  <th>Floor</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Active</th>
                  <th class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (room of filteredRooms; track room.roomId) {
                  <tr>
                    <td class="fw-semibold tabular-nums">{{ room.roomNumber }}</td>
                    <td class="tabular-nums">{{ room.floor }}</td>
                    <td>{{ getTypeName(room) }}</td>
                    <td><app-status-badge [status]="room.roomStatus"></app-status-badge></td>
                    <td>{{ room.active ? 'Yes' : 'No' }}</td>
                    <td class="text-end text-nowrap">
                      <div class="d-inline-flex gap-2">
                        <button class="btn btn-sm btn-outline-primary" (click)="edit(room)">Edit</button>
                        <button class="btn btn-sm btn-outline-danger" (click)="deleteTarget = room">Delete</button>
                      </div>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="text-center text-muted py-3">No rooms found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <app-confirm-dialog
      [visible]="!!deleteTarget"
      title="Delete Room"
      [message]="'Delete room ' + (deleteTarget?.roomNumber || '') + '?'"
      confirmLabel="Delete"
      (confirmed)="confirmDelete()"
      (cancelled)="deleteTarget = null">
    </app-confirm-dialog>
  `
})
export class RoomsComponent implements OnInit {
  rooms: Room[] = [];
  roomTypes: RoomType[] = [];
  searchTerm = '';
  statusFilter = '';
  editingId: number | null = null;
  deleteTarget: Room | null = null;
  saving = false;
  error = '';
  success = '';

  form = this.fb.nonNullable.group({
    roomNumber: ['', [Validators.required, Validators.maxLength(20)]],
    floor: [1, [Validators.required, Validators.min(0)]],
    roomTypeId: [0, [Validators.required, Validators.min(1)]],
    roomStatus: ['READY' as RoomStatus, [Validators.required]],
    active: [true]
  });

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private roomService: RoomService,
    private roomTypeService: RoomTypeService
  ) {}

  ngOnInit(): void {
    this.route.queryParams.subscribe((params) => {
      if (params['status']) {
        this.statusFilter = params['status'];
      }
    });
    this.load();
  }

  load(): void {
    forkJoin({
      rooms: this.roomService.getAll(),
      roomTypes: this.roomTypeService.getAll()
    }).subscribe({
      next: ({ rooms, roomTypes }) => {
        this.rooms = rooms;
        this.roomTypes = roomTypes;
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  get filteredRooms(): Room[] {
    return this.rooms.filter((r) => {
      const matchesNum = !this.searchTerm || r.roomNumber.toLowerCase().includes(this.searchTerm.toLowerCase());
      const matchesStatus = !this.statusFilter || r.roomStatus === this.statusFilter;
      return matchesNum && matchesStatus;
    });
  }

  getTypeName(room: Room): string {
    return 'typeName' in room.roomType ? room.roomType.typeName : `#${room.roomType.roomTypeId}`;
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    this.error = '';
    const v = this.form.getRawValue();
    const payload: Room = {
      roomNumber: v.roomNumber,
      floor: v.floor,
      roomType: { roomTypeId: v.roomTypeId },
      roomStatus: v.roomStatus,
      active: v.active
    };
    const request = this.editingId
      ? this.roomService.update(this.editingId, payload)
      : this.roomService.create(payload);

    request.subscribe({
      next: () => {
        this.success = this.editingId ? 'Room updated.' : 'Room created.';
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

  edit(room: Room): void {
    this.editingId = room.roomId ?? null;
    this.form.patchValue({
      roomNumber: room.roomNumber,
      floor: room.floor,
      roomTypeId: room.roomType.roomTypeId ?? 0,
      roomStatus: room.roomStatus,
      active: room.active
    });
  }

  confirmDelete(): void {
    if (!this.deleteTarget?.roomId) return;
    this.roomService.delete(this.deleteTarget.roomId).subscribe({
      next: () => {
        this.success = 'Room deleted.';
        this.deleteTarget = null;
        this.load();
      },
      error: (err: Error) => {
        this.error = err.message;
        this.deleteTarget = null;
      }
    });
  }

  resetForm(): void {
    this.editingId = null;
    this.form.reset({ roomNumber: '', floor: 1, roomTypeId: 0, roomStatus: 'READY', active: true });
  }
}
