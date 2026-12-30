import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  standalone: false,
  template: `
    <app-navbar></app-navbar>
    <main class="container-fluid px-4 pb-5">
      <router-outlet></router-outlet>
    </main>
  `
})
export class AppComponent {}
