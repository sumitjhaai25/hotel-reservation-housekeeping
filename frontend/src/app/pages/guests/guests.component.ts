import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Subject, catchError, debounceTime, distinctUntilChanged, of, switchMap, takeUntil } from 'rxjs';
import { AddressSuggestion, Guest } from '../../models/hotel.models';
import { GuestService } from '../../services/guest.service';
import { IntegrationsService } from '../../services/integrations.service';

@Component({
  selector: 'app-guests',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header flex-wrap gap-2">
      <h2 class="h4 mb-0">Guests</h2>
      <div class="d-flex gap-2">
        <input type="text" class="form-control form-control-sm" placeholder="Search name, code, phone..."
               [(ngModel)]="searchQuery" (keyup.enter)="load()">
        <button class="btn btn-outline-secondary btn-sm" (click)="load()">Search</button>
      </div>
    </div>

    <app-alert-banner [error]="error" [success]="success" (dismiss)="error = ''; success = ''"></app-alert-banner>

    <div class="row g-4">
      <div class="col-lg-4">
        <div class="card table-card bg-white p-3">
          <h5 class="h6 mb-3">{{ editingId ? 'Edit Guest' : 'Register Guest' }}</h5>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="mb-2">
              <label class="form-label">Guest Code *</label>
              <input type="text" class="form-control" formControlName="guestCode" placeholder="e.g. GST-1004">
              @if (form.controls.guestCode.touched && form.controls.guestCode.invalid) {
                <div class="text-danger small mt-1">Guest code is required.</div>
              }
            </div>
            <div class="mb-2">
              <label class="form-label">Full Name *</label>
              <input type="text" class="form-control" formControlName="fullName">
              @if (form.controls.fullName.touched && form.controls.fullName.invalid) {
                <div class="text-danger small mt-1">Full name is required.</div>
              }
            </div>
            <div class="mb-2">
              <label class="form-label">Phone *</label>
              <input type="text" class="form-control" formControlName="phone">
              @if (form.controls.phone.touched && form.controls.phone.invalid) {
                <div class="text-danger small mt-1">Valid phone number is required (min 7 chars).</div>
              }
            </div>
            <div class="mb-2">
              <label class="form-label">Email</label>
              <input type="email" class="form-control" formControlName="email">
              @if (form.controls.email.touched && form.controls.email.invalid) {
                <div class="text-danger small mt-1">Please enter a valid email address.</div>
              }
            </div>
            <div class="mb-2 position-relative">
              <label class="form-label d-flex justify-content-between align-items-center">
                <span>Address</span>
                <span class="text-muted" style="font-size: 0.72rem;">Photon autocomplete</span>
              </label>
              <input
                type="text"
                class="form-control"
                formControlName="address"
                placeholder="Start typing city or street (min 3 chars)"
                autocomplete="off"
                (input)="onAddressInput()"
                (blur)="hideSuggestionsSoon()">
              @if (searchingAddress) {
                <small class="text-muted d-block mt-1">Searching addresses&hellip;</small>
              }
              @if (showSuggestions && addressSuggestions.length) {
                <div class="list-group shadow-sm position-absolute w-100 mt-1" style="z-index: 20; max-height: 220px; overflow-y: auto;">
                  @for (s of addressSuggestions; track s.label) {
                    <button
                      type="button"
                      class="list-group-item list-group-item-action small py-2 text-start"
                      (mousedown)="selectAddress(s)">
                      {{ s.label }}
                    </button>
                  }
                </div>
              }
            </div>
            <div class="row g-2 mb-3">
              <div class="col-6">
                <label class="form-label">ID Type</label>
                <input type="text" class="form-control" formControlName="identityType" placeholder="PASSPORT">
              </div>
              <div class="col-6">
                <label class="form-label">ID Reference</label>
                <input type="text" class="form-control" formControlName="identityReference">
              </div>
            </div>
            <div class="d-flex gap-2">
              <button type="submit" class="btn btn-primary" [disabled]="saving">
                {{ editingId ? 'Update' : 'Register' }}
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
                  <th>Code</th>
                  <th>Name</th>
                  <th>Phone</th>
                  <th>Email</th>
                  <th>ID</th>
                  <th class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (g of guests; track g.guestId) {
                  <tr>
                    <td class="fw-semibold tabular-nums">{{ g.guestCode }}</td>
                    <td>
                      <div>{{ g.fullName }}</div>
                      @if (g.address) {
                        <div class="small text-muted text-truncate" style="max-width: 220px;">{{ g.address }}</div>
                      }
                    </td>
                    <td class="tabular-nums">{{ g.phone }}</td>
                    <td class="small text-muted">{{ g.email || '-' }}</td>
                    <td class="small">{{ g.identityType ? g.identityType + ': ' + g.identityReference : '-' }}</td>
                    <td class="text-end text-nowrap">
                      <div class="d-inline-flex gap-2">
                        <button class="btn btn-sm btn-outline-primary" (click)="edit(g)">Edit</button>
                        <button class="btn btn-sm btn-outline-danger" (click)="deleteTarget = g">Delete</button>
                      </div>
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="text-center text-muted py-3">No guests found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <app-confirm-dialog
      [visible]="!!deleteTarget"
      title="Delete Guest"
      [message]="'Delete guest ' + (deleteTarget?.fullName || '') + '?'"
      confirmLabel="Delete"
      (confirmed)="confirmDelete()"
      (cancelled)="deleteTarget = null">
    </app-confirm-dialog>
  `
})
export class GuestsComponent implements OnInit, OnDestroy {
  guests: Guest[] = [];
  searchQuery = '';
  editingId: number | null = null;
  deleteTarget: Guest | null = null;
  saving = false;
  error = '';
  success = '';

  addressSuggestions: AddressSuggestion[] = [];
  showSuggestions = false;
  searchingAddress = false;
  private addressQuery$ = new Subject<string>();
  private destroy$ = new Subject<void>();

  form = this.fb.nonNullable.group({
    guestCode: ['', [Validators.required, Validators.maxLength(30)]],
    fullName: ['', [Validators.required, Validators.maxLength(150)]],
    phone: ['', [Validators.required, Validators.minLength(7), Validators.maxLength(30)]],
    email: ['', [Validators.email, Validators.maxLength(150)]],
    address: ['', [Validators.maxLength(300)]],
    identityType: ['', [Validators.maxLength(50)]],
    identityReference: ['', [Validators.maxLength(100)]]
  });

  constructor(
    private fb: FormBuilder,
    private guestService: GuestService,
    private integrationsService: IntegrationsService
  ) {}

  ngOnInit(): void {
    this.load();
    this.addressQuery$
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        switchMap((query) => {
          if (query.trim().length < 3) {
            this.searchingAddress = false;
            return of([] as AddressSuggestion[]);
          }
          this.searchingAddress = true;
          return this.integrationsService.searchAddresses(query).pipe(
            catchError(() => of([] as AddressSuggestion[]))
          );
        }),
        takeUntil(this.destroy$)
      )
      .subscribe({
        next: (results) => {
          this.addressSuggestions = results;
          this.showSuggestions = results.length > 0;
          this.searchingAddress = false;
        },
        error: () => {
          this.searchingAddress = false;
          this.addressSuggestions = [];
        }
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onAddressInput(): void {
    this.addressQuery$.next(this.form.controls.address.value);
  }

  selectAddress(suggestion: AddressSuggestion): void {
    this.form.controls.address.setValue(suggestion.label.slice(0, 300));
    this.addressSuggestions = [];
    this.showSuggestions = false;
  }

  hideSuggestionsSoon(): void {
    setTimeout(() => {
      this.showSuggestions = false;
    }, 150);
  }

  load(): void {
    this.guestService.getAll(this.searchQuery).subscribe({
      next: (data) => (this.guests = data),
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
    const payload: Guest = this.form.getRawValue();
    const request = this.editingId
      ? this.guestService.update(this.editingId, payload)
      : this.guestService.create(payload);

    request.subscribe({
      next: () => {
        this.success = this.editingId
          ? 'Guest updated.'
          : 'Guest registered. Confirmation email sent if mail is configured.';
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

  edit(guest: Guest): void {
    this.editingId = guest.guestId ?? null;
    this.form.patchValue({
      guestCode: guest.guestCode,
      fullName: guest.fullName,
      phone: guest.phone,
      email: guest.email ?? '',
      address: guest.address ?? '',
      identityType: guest.identityType ?? '',
      identityReference: guest.identityReference ?? ''
    });
  }

  confirmDelete(): void {
    if (!this.deleteTarget?.guestId) return;
    this.guestService.delete(this.deleteTarget.guestId).subscribe({
      next: () => {
        this.success = 'Guest deleted.';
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
    this.addressSuggestions = [];
    this.showSuggestions = false;
    this.form.reset({
      guestCode: '',
      fullName: '',
      phone: '',
      email: '',
      address: '',
      identityType: '',
      identityReference: ''
    });
  }
}
