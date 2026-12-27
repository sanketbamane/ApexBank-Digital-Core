import { AfterViewInit, Component, ElementRef, OnDestroy, OnInit, ViewChild, inject } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { Chart, registerables } from 'chart.js';
import { BankingApiService } from '../../core/services/banking-api.service';
import { AdminDashboardSummary } from '../../core/models/banking.models';
import { StatCardComponent } from '../../shared/components/stat-card.component';

Chart.register(...registerables);

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, CurrencyPipe, MatButtonModule, MatIconModule, StatCardComponent],
  template: `
    <div class="page-header">
      <div>
        <h1>Executive Operations Dashboard</h1>
        <p>Real-time BFSI Customer, Loan Underwriting, Payment Rail & Fraud Telemetry</p>
      </div>
      <button mat-stroked-button color="primary" (click)="loadSummary()">
        <mat-icon>refresh</mat-icon> Refresh Metrics
      </button>
    </div>

    <div class="kpi-grid" *ngIf="summary">
      <app-stat-card
        label="Total Customers"
        [value]="summary.customerStats.totalCustomers || 0"
        [subtitle]="(summary.customerStats.kycPendingCount || 0) + ' KYC Pending Review'"
        icon="people"
        accent="navy">
      </app-stat-card>
      <app-stat-card
        label="Approved Loan Portfolio"
        [value]="(summary.loanStats.totalApprovedPortfolio | currency:'INR':'symbol':'1.0-0') || '₹0'"
        [subtitle]="(summary.loanStats.underReviewCount || 0) + ' Applications Under Review'"
        icon="account_balance"
        accent="emerald">
      </app-stat-card>
      <app-stat-card
        label="Settled Payment Volume"
        [value]="(summary.transactionStats.totalSettledVolume | currency:'INR':'symbol':'1.0-0') || '₹0'"
        [subtitle]="(summary.transactionStats.settledCount || 0) + ' Settled / ' + (summary.transactionStats.failedCount || 0) + ' Failed'"
        icon="swap_horiz"
        accent="amber">
      </app-stat-card>
      <app-stat-card
        label="Open Fraud Alerts"
        [value]="summary.fraudStats.openAlerts || 0"
        [subtitle]="(summary.fraudStats.criticalAlerts || 0) + ' Critical Risk Alerts'"
        icon="gpp_maybe"
        accent="rose">
      </app-stat-card>
    </div>

    <div class="charts-grid">
      <div class="bfsi-card">
        <h3>Payment Rail Distribution (NEFT / RTGS / IMPS)</h3>
        <div class="chart-box">
          <canvas #railChart></canvas>
        </div>
      </div>

      <div class="bfsi-card">
        <h3>Loan & Onboarding Pipeline</h3>
        <div class="chart-box">
          <canvas #pipelineChart></canvas>
        </div>
      </div>
    </div>

    <div class="bfsi-card" style="margin-top:20px;">
      <h3>Pending Operational Queues</h3>
      <div class="queue-links">
        <a mat-stroked-button routerLink="/customers">
          <mat-icon>badge</mat-icon> Review Pending KYC ({{ summary?.customerStats?.kycPendingCount || 0 }})
        </a>
        <a mat-stroked-button routerLink="/loans">
          <mat-icon>fact_check</mat-icon> Underwrite Pending Loans ({{ summary?.loanStats?.underReviewCount || 0 }})
        </a>
        <a mat-stroked-button color="warn" routerLink="/fraud">
          <mat-icon>warning</mat-icon> Investigate Fraud Alerts ({{ summary?.fraudStats?.openAlerts || 0 }})
        </a>
      </div>
    </div>
  `,
  styles: [`
    .charts-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
    @media (max-width: 900px) { .charts-grid { grid-template-columns: 1fr; } }
    h3 { margin: 0 0 16px; color: #0f2544; font-size: 1rem; }
    .chart-box { height: 280px; position: relative; }
    .queue-links { display: flex; flex-wrap: wrap; gap: 12px; }
  `]
})
export class AdminDashboardComponent implements OnInit, AfterViewInit, OnDestroy {
  private readonly api = inject(BankingApiService);

  @ViewChild('railChart') railChartRef!: ElementRef<HTMLCanvasElement>;
  @ViewChild('pipelineChart') pipelineChartRef!: ElementRef<HTMLCanvasElement>;

  summary?: AdminDashboardSummary;
  private railChart?: Chart;
  private pipelineChart?: Chart;

  ngOnInit(): void {
    this.loadSummary();
  }

  ngAfterViewInit(): void {
    if (this.summary) {
      this.renderCharts();
    }
  }

  loadSummary(): void {
    this.api.getAdminDashboard().subscribe((data) => {
      this.summary = data;
      setTimeout(() => this.renderCharts(), 0);
    });
  }

  private renderCharts(): void {
    if (!this.summary || !this.railChartRef || !this.pipelineChartRef) return;

    this.railChart?.destroy();
    this.pipelineChart?.destroy();

    const rails = this.summary.transactionStats.volumeByRail || { NEFT: 0, RTGS: 0, IMPS: 0 };
    this.railChart = new Chart(this.railChartRef.nativeElement, {
      type: 'doughnut',
      data: {
        labels: Object.keys(rails),
        datasets: [{
          data: Object.values(rails),
          backgroundColor: ['#0f2544', '#0d9488', '#3b82f6']
        }]
      },
      options: { responsive: true, maintainAspectRatio: false }
    });

    this.pipelineChart = new Chart(this.pipelineChartRef.nativeElement, {
      type: 'bar',
      data: {
        labels: ['KYC Verified', 'KYC Pending', 'Loans Approved', 'Loans Review', 'Loans Rejected'],
        datasets: [{
          label: 'Count',
          data: [
            this.summary.customerStats.kycVerifiedCount || 0,
            this.summary.customerStats.kycPendingCount || 0,
            this.summary.loanStats.approvedCount || 0,
            this.summary.loanStats.underReviewCount || 0,
            this.summary.loanStats.rejectedCount || 0
          ],
          backgroundColor: ['#0d9488', '#f59e0b', '#1d4ed8', '#6366f1', '#e11d48']
        }]
      },
      options: { responsive: true, maintainAspectRatio: false }
    });
  }

  ngOnDestroy(): void {
    this.railChart?.destroy();
    this.pipelineChart?.destroy();
  }
}
