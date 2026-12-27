import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-stat-card',
  standalone: true,
  imports: [CommonModule, MatIconModule],
  template: `
    <div class="stat-card" [ngClass]="'accent-' + accent">
      <div class="stat-header">
        <span class="stat-label">{{ label }}</span>
        <div class="icon-box">
          <mat-icon>{{ icon }}</mat-icon>
        </div>
      </div>
      <div class="stat-value">{{ value }}</div>
      <div class="stat-sub" *ngIf="subtitle">{{ subtitle }}</div>
    </div>
  `,
  styles: [`
    .stat-card {
      background: #fff;
      border-radius: 12px;
      padding: 18px 20px;
      border: 1px solid #e2e8f0;
      box-shadow: 0 1px 3px rgba(15, 37, 68, 0.06);
      border-left: 4px solid #1d4ed8;
    }
    .accent-emerald { border-left-color: #0d9488; }
    .accent-amber { border-left-color: #d97706; }
    .accent-rose { border-left-color: #e11d48; }
    .accent-navy { border-left-color: #0f2544; }
    .stat-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
    }
    .stat-label {
      font-size: 0.8rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: #64748b;
    }
    .icon-box {
      width: 36px;
      height: 36px;
      border-radius: 8px;
      background: #f1f5f9;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #0f2544;
    }
    .stat-value {
      font-size: 1.65rem;
      font-weight: 700;
      color: #0f2544;
    }
    .stat-sub {
      margin-top: 4px;
      font-size: 0.78rem;
      color: #64748b;
    }
  `]
})
export class StatCardComponent {
  @Input({ required: true }) label!: string;
  @Input({ required: true }) value!: string | number;
  @Input() subtitle?: string;
  @Input() icon = 'analytics';
  @Input() accent: 'navy' | 'emerald' | 'amber' | 'rose' = 'navy';
}
