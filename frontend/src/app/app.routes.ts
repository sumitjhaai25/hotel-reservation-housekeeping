import { Routes } from '@angular/router';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { RoomTypesComponent } from './pages/room-types/room-types.component';
import { RoomsComponent } from './pages/rooms/rooms.component';
import { GuestsComponent } from './pages/guests/guests.component';
import { ReservationsComponent } from './pages/reservations/reservations.component';
import { HousekeepingComponent } from './pages/housekeeping/housekeeping.component';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'room-types', component: RoomTypesComponent },
  { path: 'rooms', component: RoomsComponent },
  { path: 'guests', component: GuestsComponent },
  { path: 'reservations', component: ReservationsComponent },
  { path: 'housekeeping', component: HousekeepingComponent },
  { path: '**', redirectTo: 'dashboard' }
];
