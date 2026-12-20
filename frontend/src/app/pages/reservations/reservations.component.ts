import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Guest, Reservation, Room } from '../../models/hotel.models';
import { ReservationService } from '../../services/reservation.service';
import { GuestService } from '../../services/guest.service';
import { RoomService } from '../../services/room.service';

@Component({
  selector: 'app-reservations',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header">
      <h2 class="h4 mb-0">Reservations &amp; Check-In / Check-Out</h2>
    </div>

    <app-alert-banner [error]="error" [success]="success" (dismiss)="error = ''; success = ''"></app-alert-banner>

    <div class="row g-4">
      <div class="col-lg-4">
        <div class="card table-card bg-white p-3">
          <h5 class="h6 mb-3">{{ editingId ? 'Modify Reservation' : 'New Reservation' }}</h5>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="mb-2">
              <label class="form-label">Reservation # *</label>
              <input type="text" class="form-control" formControlName="reservationNumber" placeholder="e.g. RES-2026-010">
            </div>
            <div class="mb-2">
              <label class="form-label">Guest *</label>
              <select class="form-select" formControlName="guestId">
                <option [ngValue]="0" disabled>Select guest</option>
                @for (g of guests; track g.guestId) {
                  <option [ngValue]="g.guestId">{{ g.fullName }} ({{ g.guestCode }})</option>
                }
              </select>
            </div>
            <div class="row g-2 mb-2">
              <div class="col-6">
                <label class="form-label">Check-In *</label>
                <input type="date" class="form-control" formControlName="checkInDate">
              </div>
              <div class="col-6">
                <label class="form-label">Check-Out *</label>
                <input type="date" class="form-control" formControlName="checkOutDate">
              </div>
            </div>
            <div class="mb-2">
              <button type="button" class="btn btn-outline-info btn-sm w-100" (click)="checkAvailability()">
                Check Available Rooms for Dates
              </button>
              @if (availabilityChecked) {
                <small class="text-muted d-block mt-1">
                  {{ availableRooms.length }} room(s) available for selected range.
                </small>
              }
            </div>
            <div class="mb-2">
              <label class="form-label">Room *</label>
              <select class="form-select" formControlName="roomId">
                <option [ngValue]="0" disabled>Select room</option>
                @for (r of selectableRooms; track r.roomId) {
                  <option [ngValue]="r.roomId">
                    Room {{ r.roomNumber }} (Floor {{ r.floor }})
                  </option>
                }
              </select>
            </div>
            <div class="mb-3">
              <label class="form-label">Guest Count *</label>
              <input type="number" class="form-control" formControlName="guestCount">
            </div>
            <div class="d-flex gap-2">
              <button type="submit" class="btn btn-primary" [disabled]="saving">
                {{ editingId ? 'Update' : 'Book Room' }}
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
                  <th>Res #</th>
                  <th>Guest</th>
                  <th>Room</th>
                  <th>Dates</th>
                  <th>Total</th>
                  <th>Status</th>
                  <th class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (res of reservations; track res.reservationId) {
                  <tr>
                    <td class="fw-semibold">{{ res.reservationNumber }}</td>
                    <td>{{ getGuestName(res) }}</td>
                    <td>{{ getRoomNumber(res) }}</td>
                    <td class="small">{{ res.checkInDate }} &rarr; {{ res.checkOutDate }}</td>
                    <td>{{ res.totalAmount | number:'1.2-2' }}</td>
                    <td><app-status-badge [status]="res.bookingStatus || ''"></app-status-badge></td>
                    <td class="text-end text-nowrap">
                      @if (res.bookingStatus === 'CONFIRMED') {
                        <button class="btn btn-sm btn-success me-1" (click)="checkIn(res)">Check In</button>
                        <button class="btn btn-sm btn-outline-primary me-1" (click)="edit(res)">Edit</button>
                        <button class="btn btn-sm btn-outline-danger" (click)="cancelTarget = res">Cancel</button>
                      } @else if (res.bookingStatus === 'CHECKED_IN') {
                        <button class="btn btn-sm btn-warning me-1" (click)="checkOut(res)">Check Out</button>
                      }
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="7" class="text-center text-muted py-3">No reservations found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <app-confirm-dialog
      [visible]="!!cancelTarget"
      title="Cancel Reservation"
      [message]="'Cancel reservation ' + (cancelTarget?.reservationNumber || '') + '?'"
      confirmLabel="Cancel Reservation"
      (confirmed)="confirmCancel()"
      (cancelled)="cancelTarget = null">
    </app-confirm-dialog>
  `
})
export class ReservationsComponent implements OnInit {
  reservations: Reservation[] = [];
  guests: Guest[] = [];
  allRooms: Room[] = [];
  availableRooms: Room[] = [];
  availabilityChecked = false;
  editingId: number | null = null;
  cancelTarget: Reservation | null = null;
  saving = false;
  error = '';
  success = '';

  form = this.fb.nonNullable.group({
    reservationNumber: ['', [Validators.required, Validators.maxLength(30)]],
    guestId: [0, [Validators.required, Validators.min(1)]],
    roomId: [0, [Validators.required, Validators.min(1)]],
    checkInDate: ['', [Validators.required]],
    checkOutDate: ['', [Validators.required]],
    guestCount: [1, [Validators.required, Validators.min(1)]]
  });

  constructor(
    private fb: FormBuilder,
    private reservationService: ReservationService,
    private guestService: GuestService,
    private roomService: RoomService
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    forkJoin({
      reservations: this.reservationService.getAll(),
      guests: this.guestService.getAll(),
      rooms: this.roomService.getAll()
    }).subscribe({
      next: ({ reservations, guests, rooms }) => {
        this.reservations = reservations;
        this.guests = guests;
        this.allRooms = rooms;
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  get selectableRooms(): Room[] {
    return this.availabilityChecked ? this.availableRooms : this.allRooms;
  }

  checkAvailability(): void {
    const { checkInDate, checkOutDate } = this.form.getRawValue();
    if (!checkInDate || !checkOutDate) {
      this.error = 'Select both check-in and check-out dates first.';
      return;
    }
    this.error = '';
    this.roomService.getAvailable(checkInDate, checkOutDate).subscribe({
      next: (rooms) => {
        this.availableRooms = rooms;
        this.availabilityChecked = true;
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
    const payload: Reservation = {
      reservationNumber: v.reservationNumber,
      guest: { guestId: v.guestId },
      room: { roomId: v.roomId },
      checkInDate: v.checkInDate,
      checkOutDate: v.checkOutDate,
      guestCount: v.guestCount
    };

    const request = this.editingId
      ? this.reservationService.update(this.editingId, payload)
      : this.reservationService.create(payload);

    request.subscribe({
      next: () => {
        this.success = this.editingId ? 'Reservation updated.' : 'Reservation confirmed.';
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

  edit(res: Reservation): void {
    this.editingId = res.reservationId ?? null;
    this.availabilityChecked = false;
    this.form.patchValue({
      reservationNumber: res.reservationNumber,
      guestId: res.guest.guestId ?? 0,
      roomId: res.room.roomId ?? 0,
      checkInDate: res.checkInDate,
      checkOutDate: res.checkOutDate,
      guestCount: res.guestCount
    });
  }

  checkIn(res: Reservation): void {
    if (!res.reservationId) return;
    this.reservationService.checkIn(res.reservationId).subscribe({
      next: () => {
        this.success = `Checked in ${res.reservationNumber}. Room is now OCCUPIED.`;
        this.load();
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  checkOut(res: Reservation): void {
    if (!res.reservationId) return;
    this.reservationService.checkOut(res.reservationId).subscribe({
      next: () => {
        this.success = `Checked out ${res.reservationNumber}. Room marked CLEANING and housekeeping task created.`;
        this.load();
      },
      error: (err: Error) => (this.error = err.message)
    });
  }

  confirmCancel(): void {
    if (!this.cancelTarget?.reservationId) return;
    this.reservationService.cancel(this.cancelTarget.reservationId).subscribe({
      next: () => {
        this.success = 'Reservation cancelled.';
        this.cancelTarget = null;
        this.load();
      },
      error: (err: Error) => {
        this.error = err.message;
        this.cancelTarget = null;
      }
    });
  }

  resetForm(): void {
    this.editingId = null;
    this.availabilityChecked = false;
    this.form.reset({
      reservationNumber: '',
      guestId: 0,
      roomId: 0,
      checkInDate: '',
      checkOutDate: '',
      guestCount: 1
    });
  }

  getGuestName(res: Reservation): string {
    return 'fullName' in res.guest ? res.guest.fullName : `#${res.guest.guestId}`;
  }

  getRoomNumber(res: Reservation): string {
    return 'roomNumber' in res.room ? res.room.roomNumber : `#${res.room.roomId}`;
  }
}
