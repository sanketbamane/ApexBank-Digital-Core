import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `<span class="badge" [ngClass]="badgeClass">{{ status }}</span>`,
  styles: [`
    .badge {
      display: inline-block;
      padding: 3px 10px;
      border-radius: 999px;
      font-size: 0.73rem;
      font-weight: 600;
      letter-spacing: 0.03em;
      text-transform: uppercase;
    }
    .success { background: #dcfce7; color: #166534; }
    .warning { background: #fef3c7; color: #92400e; }
    .danger { background: #fee2e2; color: #991b1b; }
    .info { background: #dbeafe; color: #1e40af; }
    .neutral { background: #e2e8f0; color: #334155; }
  `]
})
export class StatusBadgeComponent {
  @Input({ required: true }) status!: string;

  get badgeClass(): string {
    const s = (this.status || '').toUpperCase();
    if (['VERIFIED', 'APPROVED', 'SETTLED', 'ACTIVE', 'PAID', 'ELIGIBLE', 'FALSE_POSITIVE', 'LOW'].includes(s)) {
      return 'success';
    }
    if (['PENDING', 'SUBMITTED', 'PENDING_APPROVAL', 'UNDER_REVIEW', 'PROCESSING', 'INITIATED', 'PARTIAL', 'MEDIUM', 'UNDER_INVESTIGATION'].includes(s)) {
      return 'warning';
    }
    if (['REJECTED', 'FAILED', 'CRITICAL', 'HIGH', 'CONFIRMED_FRAUD', 'INELIGIBLE', 'FROZEN', 'OPEN'].includes(s)) {
      return 'danger';
    }
    if (['CREDIT', 'SAVINGS', 'CURRENT'].includes(s)) {
      return 'info';
    }
    return 'neutral';
  }
}
