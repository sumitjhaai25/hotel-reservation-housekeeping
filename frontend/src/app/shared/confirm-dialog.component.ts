import { Component, EventEmitter, HostListener, Input, Output } from '@angular/core';

@Component({
  selector: 'app-confirm-dialog',
  standalone: false,
  styles: [`
    .dialog-backdrop {
      background: rgba(15, 23, 42, 0.45);
      backdrop-filter: blur(2px);
      opacity: 0;
      visibility: hidden;
      pointer-events: none;
      transition: opacity 180ms var(--ease-out), visibility 180ms var(--ease-out);
    }

    .dialog-backdrop.is-open {
      opacity: 1;
      visibility: visible;
      pointer-events: auto;
    }

    .dialog-panel {
      transform-origin: center;
      opacity: 0;
      transform: scale(0.95);
      transition: transform 200ms var(--ease-out), opacity 180ms var(--ease-out);
    }

    .dialog-backdrop.is-open .dialog-panel {
      opacity: 1;
      transform: scale(1);
    }

    @media (prefers-reduced-motion: reduce) {
      .dialog-backdrop,
      .dialog-panel {
        transform: scale(1);
        transition: opacity 150ms ease, visibility 150ms ease;
      }
    }
  `],
  template: `
    <div
      class="modal d-block dialog-backdrop"
      [class.is-open]="visible"
      [attr.aria-hidden]="!visible"
      tabindex="-1"
      (click)="cancelled.emit()">
      <div class="modal-dialog modal-dialog-centered" (click)="$event.stopPropagation()">
        <div class="modal-content border-0 shadow-lg dialog-panel">
          <div class="modal-header border-bottom-0 pb-1">
            <h5 class="modal-title h6 fw-semibold">{{ title }}</h5>
            <button type="button" class="btn-close" aria-label="Close" (click)="cancelled.emit()"></button>
          </div>
          <div class="modal-body pt-1">
            <p class="mb-0 text-secondary">{{ message }}</p>
          </div>
          <div class="modal-footer border-top-0 pt-1">
            <button type="button" class="btn btn-outline-secondary btn-sm" (click)="cancelled.emit()">Cancel</button>
            <button type="button" class="btn btn-danger btn-sm" (click)="confirmed.emit()">{{ confirmLabel }}</button>
          </div>
        </div>
      </div>
    </div>
  `
})
export class ConfirmDialogComponent {
  @Input() visible = false;
  @Input() title = 'Confirm Action';
  @Input() message = 'Are you sure you want to proceed?';
  @Input() confirmLabel = 'Confirm';
  @Output() confirmed = new EventEmitter<void>();
  @Output() cancelled = new EventEmitter<void>();

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.visible) {
      this.cancelled.emit();
    }
  }
}
