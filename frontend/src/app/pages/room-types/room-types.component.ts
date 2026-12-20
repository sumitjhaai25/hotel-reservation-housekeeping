import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { RoomType } from '../../models/hotel.models';
import { RoomTypeService } from '../../services/room-type.service';

@Component({
  selector: 'app-room-types',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header">
      <h2 class="h4 mb-0">Room Types</h2>
    </div>

    <app-alert-banner [error]="error" [success]="success" (dismiss)="error = ''; success = ''"></app-alert-banner>

    <div class="row g-4">
      <div class="col-lg-4">
        <div class="card table-card bg-white p-3">
          <h5 class="h6 mb-3">{{ editingId ? 'Edit Room Type' : 'Add Room Type' }}</h5>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="mb-3">
              <label class="form-label">Type Name *</label>
              <input type="text" class="form-control" formControlName="typeName">
              @if (form.controls.typeName.touched && form.controls.typeName.invalid) {
                <div class="text-danger small mt-1">Type name is required (max 100 chars).</div>
              }
            </div>
            <div class="mb-3">
              <label class="form-label">Description</label>
              <textarea class="form-control" rows="2" formControlName="description"></textarea>
            </div>
            <div class="mb-3">
              <label class="form-label">Base Rate *</label>
              <input type="number" step="0.01" class="form-control" formControlName="baseRate">
              @if (form.controls.baseRate.touched && form.controls.baseRate.invalid) {
                <div class="text-danger small mt-1">Base rate must be greater than 0.</div>
              }
            </div>
            <div class="mb-3">
              <label class="form-label">Max Occupancy *</label>
              <input type="number" class="form-control" formControlName="maxOccupancy">
              @if (form.controls.maxOccupancy.touched && form.controls.maxOccupancy.invalid) {
                <div class="text-danger small mt-1">Max occupancy must be between 1 and 20.</div>
              }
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
                  <th>Name</th>
                  <th>Description</th>
                  <th>Base Rate</th>
                  <th>Max Occupancy</th>
                  <th class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (item of roomTypes; track item.roomTypeId) {
                  <tr>
                    <td class="fw-semibold">{{ item.typeName }}</td>
                    <td class="text-muted small">{{ item.description || '-' }}</td>
                    <td class="tabular-nums">{{ item.baseRate | number:'1.2-2' }}</td>
                    <td class="tabular-nums">{{ item.maxOccupancy }}</td>
                    <td class="text-end text-nowrap">
                      <div class="d-inline-flex gap-2">
                        <button class="btn btn-sm btn-outline-primary" (click)="edit(item)">Edit</button>
                        <button class="btn btn-sm btn-outline-danger" (click)="askDelete(item)">Delete</button>
                      </div>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="text-center text-muted py-3">No room types found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <app-confirm-dialog
      [visible]="!!deleteTarget"
      title="Delete Room Type"
      [message]="'Delete room type ' + (deleteTarget?.typeName || '') + '?'"
      confirmLabel="Delete"
      (confirmed)="confirmDelete()"
      (cancelled)="deleteTarget = null">
    </app-confirm-dialog>
  `
})
export class RoomTypesComponent implements OnInit {
  roomTypes: RoomType[] = [];
  editingId: number | null = null;
  deleteTarget: RoomType | null = null;
  saving = false;
  error = '';
  success = '';

  form = this.fb.nonNullable.group({
    typeName: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(500)]],
    baseRate: [100, [Validators.required, Validators.min(0.01)]],
    maxOccupancy: [2, [Validators.required, Validators.min(1), Validators.max(20)]]
  });

  constructor(private fb: FormBuilder, private roomTypeService: RoomTypeService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.roomTypeService.getAll().subscribe({
      next: (data) => (this.roomTypes = data),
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
    const payload: RoomType = this.form.getRawValue();
    const request = this.editingId
      ? this.roomTypeService.update(this.editingId, payload)
      : this.roomTypeService.create(payload);

    request.subscribe({
      next: () => {
        this.success = this.editingId ? 'Room type updated.' : 'Room type created.';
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

  edit(item: RoomType): void {
    this.editingId = item.roomTypeId ?? null;
    this.form.patchValue({
      typeName: item.typeName,
      description: item.description ?? '',
      baseRate: item.baseRate,
      maxOccupancy: item.maxOccupancy
    });
  }

  askDelete(item: RoomType): void {
    this.deleteTarget = item;
  }

  confirmDelete(): void {
    if (!this.deleteTarget?.roomTypeId) return;
    this.roomTypeService.delete(this.deleteTarget.roomTypeId).subscribe({
      next: () => {
        this.success = 'Room type deleted.';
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
    this.form.reset({ typeName: '', description: '', baseRate: 100, maxOccupancy: 2 });
  }
}
