import { Component, OnInit, inject } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { BankingApiService } from '../../core/services/banking-api.service';
import { FraudAlert } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-fraud-alerts',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe, DatePipe,
    MatTableModule, MatPaginatorModule, MatSortModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatProgressBarModule, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>Fraud Detection & Risk Scoring Center</h1>
        <p>Real-time Kafka event stream anomaly detection, risk scoring & alert triage</p>
      </div>
    </div>

    <div class="bfsi-card">
      <div class="table-toolbar">
        <mat-form-field appearance="outline" style="min-width:220px;">
          <mat-label>Search Alert / Tx Ref</mat-label>
          <input matInput [formControl]="searchCtrl" (keyup.enter)="loadAlerts()">
        </mat-form-field>

        <mat-form-field appearance="outline" style="width:160px;">
          <mat-label>Risk Level</mat-label>
          <mat-select [formControl]="riskFilterCtrl" (selectionChange)="loadAlerts()">
            <mat-option value="ALL">All Levels</mat-option>
            <mat-option value="CRITICAL">Critical</mat-option>
            <mat-option value="HIGH">High</mat-option>
            <mat-option value="MEDIUM">Medium</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" style="width:180px;">
          <mat-label>Status</mat-label>
          <mat-select [formControl]="statusFilterCtrl" (selectionChange)="loadAlerts()">
            <mat-option value="ALL">All Statuses</mat-option>
            <mat-option value="OPEN">Open</mat-option>
            <mat-option value="CONFIRMED_FRAUD">Confirmed Fraud</mat-option>
            <mat-option value="FALSE_POSITIVE">False Positive</mat-option>
          </mat-select>
        </mat-form-field>

        <button mat-flat-button color="primary" (click)="loadAlerts()">Filter</button>
      </div>

      <div class="table-responsive">
        <table mat-table [dataSource]="alerts" matSort (matSortChange)="onSort($event)">
          <ng-container matColumnDef="alertCode">
            <th mat-header-cell *matHeaderCellDef>Alert ID</th>
            <td mat-cell *matCellDef="let a" class="mono">{{ a.alertCode }}</td>
          </ng-container>
          <ng-container matColumnDef="transactionRef">
            <th mat-header-cell *matHeaderCellDef>Transaction Ref</th>
            <td mat-cell *matCellDef="let a" class="mono">{{ a.transactionRef }}</td>
          </ng-container>
          <ng-container matColumnDef="amount">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Amount</th>
            <td mat-cell *matCellDef="let a" style="font-weight:600;">{{ a.amount | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="riskScore">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Risk Score</th>
            <td mat-cell *matCellDef="let a" style="min-width:130px;">
              <div style="display:flex; justify-content:space-between; font-size:0.8rem; font-weight:600;">
                <span>{{ a.riskScore }}/100</span>
                <app-status-badge [status]="a.riskLevel"></app-status-badge>
              </div>
              <mat-progress-bar
                mode="determinate"
                [value]="a.riskScore"
                [color]="a.riskScore >= 75 ? 'warn' : 'primary'"
                style="margin-top:6px;">
              </mat-progress-bar>
            </td>
          </ng-container>
          <ng-container matColumnDef="triggeredRules">
            <th mat-header-cell *matHeaderCellDef>Triggered Rules</th>
            <td mat-cell *matCellDef="let a" style="max-width:280px; font-size:0.82rem;">{{ a.triggeredRules }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Status</th>
            <td mat-cell *matCellDef="let a"><app-status-badge [status]="a.status"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Triage</th>
            <td mat-cell *matCellDef="let a">
              <ng-container *ngIf="a.status === 'OPEN'">
                <button mat-button color="warn" (click)="resolve(a, 'CONFIRMED_FRAUD')">Confirm Fraud</button>
                <button mat-button color="primary" (click)="resolve(a, 'FALSE_POSITIVE')">False Positive</button>
              </ng-container>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
        </table>
      </div>

      <mat-paginator
        [length]="totalElements"
        [pageIndex]="page"
        [pageSize]="size"
        [pageSizeOptions]="[5, 10, 25]"
        (page)="onPage($event)">
      </mat-paginator>
    </div>
  `
})
export class FraudAlertsComponent implements OnInit {
  private readonly api = inject(BankingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  alerts: FraudAlert[] = [];
  displayedColumns = ['alertCode', 'transactionRef', 'amount', 'riskScore', 'triggeredRules', 'status', 'actions'];
  totalElements = 0;
  page = 0;
  size = 10;
  sortBy = 'createdAt';
  sortDir: 'asc' | 'desc' = 'desc';

  searchCtrl = this.fb.control('');
  riskFilterCtrl = this.fb.control('ALL');
  statusFilterCtrl = this.fb.control('ALL');

  ngOnInit(): void {
    this.loadAlerts();
  }

  loadAlerts(): void {
    this.api.listFraudAlerts({
      page: this.page,
      size: this.size,
      sortBy: this.sortBy,
      sortDir: this.sortDir,
      riskLevel: this.riskFilterCtrl.value || undefined,
      status: this.statusFilterCtrl.value || undefined,
      search: this.searchCtrl.value || undefined
    }).subscribe((res) => {
      this.alerts = res.content;
      this.totalElements = res.totalElements;
    });
  }

  resolve(alert: FraudAlert, status: 'CONFIRMED_FRAUD' | 'FALSE_POSITIVE'): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: `Resolve Alert ${alert.alertCode}`,
        message: `Mark transaction ${alert.transactionRef} as ${status}?`,
        confirmLabel: 'Submit Triage',
        showRemarks: true,
        color: status === 'CONFIRMED_FRAUD' ? 'warn' : 'primary'
      }
    });

    ref.afterClosed().subscribe((result) => {
      if (result?.confirmed) {
        this.api.resolveFraudAlert(alert.id, status, result.remarks || '').subscribe(() => {
          this.snackBar.open(`Alert ${alert.alertCode} updated`, 'OK', { duration: 3000 });
          this.loadAlerts();
        });
      }
    });
  }

  onPage(e: PageEvent): void {
    this.page = e.pageIndex;
    this.size = e.pageSize;
    this.loadAlerts();
  }

  onSort(s: Sort): void {
    this.sortBy = s.active || 'createdAt';
    this.sortDir = (s.direction as 'asc' | 'desc') || 'desc';
    this.loadAlerts();
  }
}
