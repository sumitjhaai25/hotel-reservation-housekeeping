import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  standalone: false,
  styles: [`
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 0.35rem;
      padding: 0.24rem 0.6rem;
      border-radius: 999px;
      font-size: 0.74rem;
      font-weight: 600;
      letter-spacing: 0.01em;
      transition: background-color 160ms ease, color 160ms ease;
    }

    .status-dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background-color: currentColor;
    }

    .tone-success { background-color: #dcfce7; color: #166534; }
    .tone-primary { background-color: #dbeafe; color: #1d4ed8; }
    .tone-warning { background-color: #fef3c7; color: #92400e; }
    .tone-neutral { background-color: #f1f5f9; color: #475569; }
    .tone-danger  { background-color: #fee2e2; color: #991b1b; }
  `],
  template: `
    <span class="status-pill" [ngClass]="toneClass">
      <span class="status-dot"></span>
      {{ label }}
    </span>
  `
})
export class StatusBadgeComponent {
  @Input() status = '';

  get label(): string {
    return (this.status || '').replaceAll('_', ' ');
  }

  get toneClass(): string {
    switch (this.status) {
      case 'READY':
      case 'COMPLETED':
      case 'CONFIRMED':
        return 'tone-success';
      case 'OCCUPIED':
      case 'CHECKED_IN':
      case 'IN_PROGRESS':
        return 'tone-primary';
      case 'CLEANING':
      case 'PENDING':
        return 'tone-warning';
      case 'CHECKED_OUT':
        return 'tone-neutral';
      case 'OUT_OF_SERVICE':
      case 'CANCELLED':
        return 'tone-danger';
      default:
        return 'tone-neutral';
    }
  }
}
