import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-alert-banner',
  standalone: false,
  styles: [`
    .banner-enter {
      opacity: 1;
      transform: translateY(0);
      transition: opacity 220ms var(--ease-out), transform 220ms var(--ease-out);
    }

    @starting-style {
      .banner-enter {
        opacity: 0;
        transform: translateY(-6px);
      }
    }

    @media (prefers-reduced-motion: reduce) {
      .banner-enter {
        transform: none;
        transition: opacity 160ms ease;
      }

      @starting-style {
        .banner-enter {
          opacity: 0;
          transform: none;
        }
      }
    }
  `],
  template: `
    @if (error) {
      <div class="alert alert-danger alert-dismissible banner-enter" role="alert">
        <strong>Error:</strong> {{ error }}
        <button type="button" class="btn-close" aria-label="Close" (click)="dismiss.emit()"></button>
      </div>
    }
    @if (success) {
      <div class="alert alert-success alert-dismissible banner-enter" role="alert">
        {{ success }}
        <button type="button" class="btn-close" aria-label="Close" (click)="dismiss.emit()"></button>
      </div>
    }
  `
})
export class AlertBannerComponent {
  @Input() error = '';
  @Input() success = '';
  @Output() dismiss = new EventEmitter<void>();
}
