import { Component } from '@angular/core';

@Component({
  selector: 'app-navbar',
  standalone: false,
  template: `
    <nav class="navbar navbar-expand-lg navbar-dark bg-dark shadow-sm mb-4">
      <div class="container-fluid px-4">
        <a class="navbar-brand fw-semibold" routerLink="/dashboard">
          Hotel Operations
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav">
          <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
          <ul class="navbar-nav me-auto mb-2 mb-lg-0">
            <li class="nav-item">
              <a class="nav-link" routerLink="/dashboard" routerLinkActive="active">Dashboard</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/room-types" routerLinkActive="active">Room Types</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/rooms" routerLinkActive="active">Rooms</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/guests" routerLinkActive="active">Guests</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/reservations" routerLinkActive="active">Reservations</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/housekeeping" routerLinkActive="active">Housekeeping</a>
            </li>
          </ul>
        </div>
      </div>
    </nav>
  `
})
export class NavbarComponent {}
