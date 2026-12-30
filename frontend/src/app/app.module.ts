import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { routes } from './app.routes';
import { AppComponent } from './app.component';
import { NavbarComponent } from './shared/navbar.component';
import { StatusBadgeComponent } from './shared/status-badge.component';
import { AlertBannerComponent } from './shared/alert-banner.component';
import { ConfirmDialogComponent } from './shared/confirm-dialog.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { RoomTypesComponent } from './pages/room-types/room-types.component';
import { RoomsComponent } from './pages/rooms/rooms.component';
import { GuestsComponent } from './pages/guests/guests.component';
import { ReservationsComponent } from './pages/reservations/reservations.component';
import { HousekeepingComponent } from './pages/housekeeping/housekeeping.component';

@NgModule({
  declarations: [
    AppComponent,
    NavbarComponent,
    StatusBadgeComponent,
    AlertBannerComponent,
    ConfirmDialogComponent,
    DashboardComponent,
    RoomTypesComponent,
    RoomsComponent,
    GuestsComponent,
    ReservationsComponent,
    HousekeepingComponent
  ],
  imports: [
    BrowserModule,
    FormsModule,
    ReactiveFormsModule,
    RouterModule.forRoot(routes)
  ],
  providers: [provideHttpClient()],
  bootstrap: [AppComponent]
})
export class AppModule {}
