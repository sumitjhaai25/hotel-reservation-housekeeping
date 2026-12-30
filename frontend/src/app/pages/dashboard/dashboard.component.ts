import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import {
  HolidayItem,
  HolidaysResponse,
  HousekeepingTask,
  IntegrationStatusResponse,
  Reservation,
  Room,
  WeatherResponse
} from '../../models/hotel.models';
import { RoomService } from '../../services/room.service';
import { ReservationService } from '../../services/reservation.service';
import { HousekeepingService } from '../../services/housekeeping.service';
import { IntegrationsService } from '../../services/integrations.service';

@Component({
  selector: 'app-dashboard',
  standalone: false,
  template: `
    <div class="d-flex justify-content-between align-items-center page-header flex-wrap gap-2">
      <div>
        <h2 class="h4 mb-0 fw-semibold">Hotel Operations Dashboard</h2>
        <small class="text-muted">Live room occupancy, reservations, housekeeping readiness &amp; external insights</small>
      </div>
      <div class="d-flex gap-2">
        <a routerLink="/reservations" class="btn btn-primary btn-sm">New Reservation</a>
        <a routerLink="/housekeeping" class="btn btn-outline-secondary btn-sm">Housekeeping Board</a>
      </div>
    </div>

    <app-alert-banner [error]="error" (dismiss)="error = ''"></app-alert-banner>

    @if (loading) {
      <div class="text-center py-5">
        <div class="spinner-border text-primary" role="status"></div>
      </div>
    } @else {
      <div class="row g-3 mb-4">
        <div class="col-md-3 col-sm-6 stagger-card">
          <a routerLink="/rooms" class="card card-stat p-3 bg-white text-decoration-none text-reset d-block">
            <div class="text-muted small">Total Active Rooms</div>
            <div class="fs-3 fw-bold tabular-nums">{{ activeRoomsCount }}</div>
          </a>
        </div>
        <div class="col-md-3 col-sm-6 stagger-card">
          <a routerLink="/rooms" [queryParams]="{ status: 'OCCUPIED' }" class="card card-stat p-3 bg-white text-decoration-none text-reset d-block">
            <div class="text-muted small">Occupied Rooms</div>
            <div class="fs-3 fw-bold text-primary tabular-nums">{{ occupiedCount }}</div>
          </a>
        </div>
        <div class="col-md-3 col-sm-6 stagger-card">
          <a routerLink="/rooms" [queryParams]="{ status: 'CLEANING' }" class="card card-stat p-3 bg-white text-decoration-none text-reset d-block">
            <div class="text-muted small">Rooms Requiring Cleaning</div>
            <div class="fs-3 fw-bold text-warning tabular-nums">{{ cleaningCount }}</div>
          </a>
        </div>
        <div class="col-md-3 col-sm-6 stagger-card">
          <a routerLink="/housekeeping" class="card card-stat p-3 bg-white text-decoration-none text-reset d-block">
            <div class="text-muted small">Pending Housekeeping Tasks</div>
            <div class="fs-3 fw-bold text-danger tabular-nums">{{ pendingTasksCount }}</div>
          </a>
        </div>
      </div>

      <!-- External Insights Row -->
      <div class="row g-4 mb-4">
        <div class="col-lg-6">
          <div class="card table-card bg-white h-100">
            <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
              <div>
                <h5 class="h6 mb-0 fw-semibold">Local Weather</h5>
                <small class="text-muted">Open-Meteo live forecast for housekeeping &amp; arrival prep</small>
              </div>
              <span class="badge text-bg-light border">No API Key</span>
            </div>
            <div class="card-body">
              @if (weatherLoading) {
                <div class="text-muted small py-3">Loading live weather&hellip;</div>
              } @else if (weather && weather.available) {
                <div class="d-flex justify-content-between align-items-start flex-wrap gap-3 mb-3">
                  <div>
                    <div class="text-muted small">{{ weather.city }}</div>
                    <div class="fs-2 fw-bold tabular-nums">{{ weather.temperatureC | number:'1.0-1' }}&deg;C</div>
                    <div class="small fw-medium text-primary">{{ weather.conditionLabel }}</div>
                  </div>
                  <div class="small text-muted text-end tabular-nums">
                    <div>Feels like: <strong>{{ weather.apparentTemperatureC | number:'1.0-1' }}&deg;C</strong></div>
                    <div>Humidity: <strong>{{ weather.humidityPercent }}%</strong></div>
                    <div>Wind: <strong>{{ weather.windSpeedKmh | number:'1.0-1' }} km/h</strong></div>
                  </div>
                </div>
                @if (weather.forecast.length) {
                  <div class="row g-2">
                    @for (day of weather.forecast; track day.date) {
                      <div class="col-3">
                        <div class="border rounded p-2 text-center bg-light-subtle h-100">
                          <div class="small fw-semibold tabular-nums">{{ day.date.slice(5) }}</div>
                          <div class="text-muted" style="font-size: 0.72rem;">{{ day.conditionLabel }}</div>
                          <div class="small fw-semibold tabular-nums mt-1">
                            {{ day.tempMaxC | number:'1.0-0' }}&deg; / {{ day.tempMinC | number:'1.0-0' }}&deg;
                          </div>
                          @if (day.precipitationProbability !== null) {
                            <div class="text-primary" style="font-size: 0.7rem;">
                              Rain {{ day.precipitationProbability }}%
                            </div>
                          }
                        </div>
                      </div>
                    }
                  </div>
                }
              } @else {
                <div class="text-muted small py-2">
                  {{ weather?.errorMessage || 'Weather forecast unavailable right now.' }}
                </div>
              }
            </div>
          </div>
        </div>

        <div class="col-lg-6">
          <div class="card table-card bg-white h-100">
            <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
              <div>
                <h5 class="h6 mb-0 fw-semibold">Upcoming Public Holidays</h5>
                <small class="text-muted">Nager.Date peak-demand awareness (display only)</small>
              </div>
              <span class="badge text-bg-light border">{{ holidays?.countryCode || 'IN' }}</span>
            </div>
            <div class="card-body">
              @if (holidaysLoading) {
                <div class="text-muted small py-3">Loading holidays&hellip;</div>
              } @else if (holidays && holidays.available && upcomingHolidays.length) {
                <ul class="list-group list-group-flush">
                  @for (h of upcomingHolidays; track h.date + h.name) {
                    <li class="list-group-item px-0 d-flex justify-content-between align-items-center">
                      <div>
                        <div class="fw-medium small">{{ h.name }}</div>
                        @if (h.localName && h.localName !== h.name) {
                          <div class="text-muted" style="font-size: 0.75rem;">{{ h.localName }}</div>
                        }
                      </div>
                      <span class="badge bg-warning-subtle text-warning-emphasis tabular-nums">{{ h.date }}</span>
                    </li>
                  }
                </ul>
              } @else if (holidays && holidays.available) {
                <div class="text-muted small py-2">No remaining public holidays listed for {{ holidays.year }}.</div>
              } @else {
                <div class="text-muted small py-2">
                  {{ holidays?.errorMessage || 'Public holiday calendar unavailable right now.' }}
                </div>
              }
            </div>
          </div>
        </div>
      </div>

      <div class="row g-4 mb-4">
        <div class="col-lg-6">
          <div class="card table-card bg-white">
            <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
              <h5 class="h6 mb-0 fw-semibold">Rooms Requiring Cleaning</h5>
              <a routerLink="/housekeeping" class="small text-decoration-none">View all</a>
            </div>
            <div class="table-responsive">
              <table class="table table-hover mb-0 align-middle">
                <thead class="table-light">
                  <tr>
                    <th>Room</th>
                    <th>Floor</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  @for (room of cleaningRooms; track room.roomId) {
                    <tr>
                      <td class="fw-semibold tabular-nums">{{ room.roomNumber }}</td>
                      <td class="tabular-nums">{{ room.floor }}</td>
                      <td><app-status-badge [status]="room.roomStatus"></app-status-badge></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="3" class="text-center text-muted py-3">All active rooms are clean.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div class="col-lg-6">
          <div class="card table-card bg-white">
            <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
              <h5 class="h6 mb-0 fw-semibold">Active Reservations (Confirmed &amp; Checked-In)</h5>
              <a routerLink="/reservations" class="small text-decoration-none">Manage</a>
            </div>
            <div class="table-responsive">
              <table class="table table-hover mb-0 align-middle">
                <thead class="table-light">
                  <tr>
                    <th>Reservation #</th>
                    <th>Room</th>
                    <th>Dates</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  @for (res of activeReservations; track res.reservationId) {
                    <tr>
                      <td class="fw-semibold tabular-nums">{{ res.reservationNumber }}</td>
                      <td class="tabular-nums">{{ getRoomNumber(res) }}</td>
                      <td class="tabular-nums small">{{ res.checkInDate }} &rarr; {{ res.checkOutDate }}</td>
                      <td><app-status-badge [status]="res.bookingStatus || ''"></app-status-badge></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="4" class="text-center text-muted py-3">No active reservations.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>

      @if (integrationStatus) {
        <div class="card table-card bg-white p-3">
          <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
            <span class="small fw-semibold text-muted">External API Integrations</span>
            <div class="d-flex flex-wrap gap-2">
              <span class="badge bg-success-subtle text-success-emphasis">Open-Meteo Weather</span>
              <span class="badge bg-success-subtle text-success-emphasis">Nager.Date Holidays</span>
              <span class="badge bg-success-subtle text-success-emphasis">Frankfurter FX</span>
              <span class="badge bg-success-subtle text-success-emphasis">Photon Address Search</span>
              <span class="badge"
                    [ngClass]="integrationStatus.emailConfigured ? 'bg-success-subtle text-success-emphasis' : 'bg-secondary-subtle text-secondary-emphasis'">
                {{ integrationStatus.emailProvider }} Email: {{ integrationStatus.emailConfigured ? 'Active' : 'Set MAIL_USERNAME/MAIL_PASSWORD' }}
              </span>
              <span class="badge"
                    [ngClass]="integrationStatus.smsConfigured ? 'bg-success-subtle text-success-emphasis' : 'bg-secondary-subtle text-secondary-emphasis'">
                {{ integrationStatus.smsProvider }} SMS: {{ integrationStatus.smsConfigured ? 'Active' : 'Set TWILIO_* env vars' }}
              </span>
            </div>
          </div>
        </div>
      }
    }
  `
})
export class DashboardComponent implements OnInit {
  rooms: Room[] = [];
  reservations: Reservation[] = [];
  tasks: HousekeepingTask[] = [];
  weather: WeatherResponse | null = null;
  holidays: HolidaysResponse | null = null;
  integrationStatus: IntegrationStatusResponse | null = null;

  loading = false;
  weatherLoading = true;
  holidaysLoading = true;
  error = '';

  constructor(
    private roomService: RoomService,
    private reservationService: ReservationService,
    private housekeepingService: HousekeepingService,
    private integrationsService: IntegrationsService
  ) {}

  ngOnInit(): void {
    this.loading = true;
    forkJoin({
      rooms: this.roomService.getAll(),
      reservations: this.reservationService.getAll(),
      tasks: this.housekeepingService.getAll()
    }).subscribe({
      next: ({ rooms, reservations, tasks }) => {
        this.rooms = rooms;
        this.reservations = reservations;
        this.tasks = tasks;
        this.loading = false;
      },
      error: (err: Error) => {
        this.error = err.message;
        this.loading = false;
      }
    });

    this.loadExternalInsights();
  }

  private loadExternalInsights(): void {
    this.integrationsService.getWeather().subscribe({
      next: (data) => {
        this.weather = data;
        this.weatherLoading = false;
      },
      error: () => {
        this.weatherLoading = false;
      }
    });

    this.integrationsService.getHolidays(undefined, true).subscribe({
      next: (data) => {
        this.holidays = data;
        this.holidaysLoading = false;
      },
      error: () => {
        this.holidaysLoading = false;
      }
    });

    this.integrationsService.getStatus().subscribe({
      next: (status) => (this.integrationStatus = status),
      error: () => {}
    });
  }

  get upcomingHolidays(): HolidayItem[] {
    return (this.holidays?.holidays ?? []).slice(0, 5);
  }

  get activeRoomsCount(): number {
    return this.rooms.filter((r) => r.active).length;
  }

  get occupiedCount(): number {
    return this.rooms.filter((r) => r.roomStatus === 'OCCUPIED').length;
  }

  get cleaningCount(): number {
    return this.rooms.filter((r) => r.roomStatus === 'CLEANING').length;
  }

  get pendingTasksCount(): number {
    return this.tasks.filter((t) => t.taskStatus !== 'COMPLETED').length;
  }

  get cleaningRooms(): Room[] {
    return this.rooms.filter((r) => r.roomStatus === 'CLEANING');
  }

  get activeReservations(): Reservation[] {
    return this.reservations.filter(
      (r) => r.bookingStatus === 'CONFIRMED' || r.bookingStatus === 'CHECKED_IN'
    );
  }

  getRoomNumber(res: Reservation): string {
    return 'roomNumber' in res.room ? res.room.roomNumber : `#${res.room.roomId}`;
  }
}
