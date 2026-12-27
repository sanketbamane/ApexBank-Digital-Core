import { Component, OnInit, inject } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { BankingApiService } from '../../core/services/banking-api.service';
import { BankAccount, PaymentTransaction } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe, DatePipe,
    MatTableModule, MatPaginatorModule, MatSortModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>Payment Rails — NEFT / RTGS / IMPS</h1>
        <p>Kafka-powered asynchronous inter-bank payment clearing with automatic retry & failure recovery</p>
      </div>
    </div>

    <div class="bfsi-card" style="margin-bottom:20px;">
      <h3>Initiate Inter-Bank Transfer</h3>
      <form [formGroup]="txForm" (ngSubmit)="initiate()" class="tx-grid">
        <mat-form-field appearance="outline">
          <mat-label>Source Account</mat-label>
          <mat-select formControlName="sourceAccountNumber">
            <mat-option *ngFor="let a of accounts" [value]="a.accountNumber">
              {{ a.accountNumber }} ({{ a.balance | currency:'INR':'symbol':'1.0-0' }})
            </mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Payment Rail</mat-label>
          <mat-select formControlName="paymentRail">
            <mat-option value="IMPS">IMPS (Instant, Max ₹5,00,000)</mat-option>
            <mat-option value="NEFT">NEFT (Batch Clearing, No Limit)</mat-option>
            <mat-option value="RTGS">RTGS (High Value, Min ₹2,00,000)</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Beneficiary Name</mat-label>
          <input matInput formControlName="beneficiaryName" placeholder="Recipient Full Name">
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Beneficiary Account Number</mat-label>
          <input matInput formControlName="destinationAccountNumber" placeholder="Tip: ending in 0000 simulates failure">
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Beneficiary IFSC</mat-label>
          <input matInput formControlName="destinationIfsc" placeholder="HDFC0000240">
          <mat-error *ngIf="txForm.get('destinationIfsc')?.hasError('pattern')">Format: 4 letters + 0 + 6 alphanumeric</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Amount (INR)</mat-label>
          <input matInput type="number" formControlName="amount">
        </mat-form-field>

        <mat-form-field appearance="outline" style="grid-column: span 2;">
          <mat-label>Payment Remarks</mat-label>
          <input matInput formControlName="remarks" placeholder="Invoice / Transfer reference">
        </mat-form-field>

        <div>
          <button mat-flat-button color="primary" type="submit" [disabled]="txForm.invalid">
            <mat-icon>send</mat-icon> Dispatch via Kafka Rail
          </button>
        </div>
      </form>
    </div>

    <div class="bfsi-card">
      <div class="table-toolbar">
        <mat-form-field appearance="outline" style="min-width:220px;">
          <mat-label>Search Ref or Account</mat-label>
          <input matInput [formControl]="searchCtrl" (keyup.enter)="loadTransactions()">
        </mat-form-field>
        <mat-form-field appearance="outline" style="width:150px;">
          <mat-label>Rail</mat-label>
          <mat-select [formControl]="railFilterCtrl" (selectionChange)="loadTransactions()">
            <mat-option value="ALL">All Rails</mat-option>
            <mat-option value="NEFT">NEFT</mat-option>
            <mat-option value="RTGS">RTGS</mat-option>
            <mat-option value="IMPS">IMPS</mat-option>
          </mat-select>
        </mat-form-field>
        <mat-form-field appearance="outline" style="width:160px;">
          <mat-label>Status</mat-label>
          <mat-select [formControl]="statusFilterCtrl" (selectionChange)="loadTransactions()">
            <mat-option value="ALL">All Statuses</mat-option>
            <mat-option value="INITIATED">Initiated</mat-option>
            <mat-option value="SETTLED">Settled</mat-option>
            <mat-option value="FAILED">Failed</mat-option>
          </mat-select>
        </mat-form-field>
        <button mat-stroked-button (click)="loadTransactions()">
          <mat-icon>refresh</mat-icon> Refresh
        </button>
      </div>

      <div class="table-responsive">
        <table mat-table [dataSource]="transactions" matSort (matSortChange)="onSort($event)">
          <ng-container matColumnDef="transactionRef">
            <th mat-header-cell *matHeaderCellDef>Ref #</th>
            <td mat-cell *matCellDef="let t" class="mono">{{ t.transactionRef }}</td>
          </ng-container>
          <ng-container matColumnDef="paymentRail">
            <th mat-header-cell *matHeaderCellDef>Rail</th>
            <td mat-cell *matCellDef="let t"><strong>{{ t.paymentRail }}</strong></td>
          </ng-container>
          <ng-container matColumnDef="beneficiaryName">
            <th mat-header-cell *matHeaderCellDef>Beneficiary</th>
            <td mat-cell *matCellDef="let t">
              <div>{{ t.beneficiaryName }}</div>
              <small class="mono" style="color:#64748b;">{{ t.destinationAccountNumber }} ({{ t.destinationIfsc }})</small>
            </td>
          </ng-container>
          <ng-container matColumnDef="amount">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Amount</th>
            <td mat-cell *matCellDef="let t" style="font-weight:600;">{{ t.amount | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Status</th>
            <td mat-cell *matCellDef="let t">
              <app-status-badge [status]="t.status"></app-status-badge>
              <div *ngIf="t.failureReason" style="font-size:0.75rem; color:#b91c1c; margin-top:4px;">{{ t.failureReason }}</div>
            </td>
          </ng-container>
          <ng-container matColumnDef="createdAt">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Timestamp</th>
            <td mat-cell *matCellDef="let t">{{ t.createdAt | date:'short' }}</td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let t">
              <button mat-stroked-button color="warn" *ngIf="t.status === 'FAILED'" (click)="retry(t)">
                <mat-icon>replay</mat-icon> Retry ({{ t.retryCount }}/3)
              </button>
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
  `,
  styles: [`
    .tx-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
    @media (max-width: 900px) { .tx-grid { grid-template-columns: 1fr; } }
    h3 { margin: 0 0 14px; color: #0f2544; font-size: 1.05rem; }
  `]
})
export class TransactionsComponent implements OnInit {
  private readonly api = inject(BankingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly snackBar = inject(MatSnackBar);

  accounts: BankAccount[] = [];
  transactions: PaymentTransaction[] = [];
  displayedColumns = ['transactionRef', 'paymentRail', 'beneficiaryName', 'amount', 'status', 'createdAt', 'actions'];
  totalElements = 0;
  page = 0;
  size = 10;
  sortBy = 'createdAt';
  sortDir: 'asc' | 'desc' = 'desc';

  searchCtrl = this.fb.control('');
  railFilterCtrl = this.fb.control('ALL');
  statusFilterCtrl = this.fb.control('ALL');

  txForm = this.fb.nonNullable.group({
    sourceAccountNumber: ['', Validators.required],
    paymentRail: ['IMPS', Validators.required],
    beneficiaryName: ['', Validators.required],
    destinationAccountNumber: ['', Validators.required],
    destinationIfsc: ['HDFC0000240', [Validators.required, Validators.pattern(/^[A-Z]{4}0[A-Z0-9]{6}$/)]],
    amount: [25000, [Validators.required, Validators.min(1)]],
    remarks: ['']
  });

  ngOnInit(): void {
    this.api.listAccounts({ page: 0, size: 20 }).subscribe((res) => {
      this.accounts = res.content;
      if (this.accounts.length > 0) {
        this.txForm.patchValue({ sourceAccountNumber: this.accounts[0].accountNumber });
      }
    });
    this.loadTransactions();
  }

  initiate(): void {
    if (this.txForm.invalid) return;
    this.api.initiateTransaction(this.txForm.getRawValue()).subscribe((tx) => {
      this.snackBar.open(`Transaction ${tx.transactionRef} queued on ${tx.paymentRail}`, 'OK', { duration: 3500 });
      setTimeout(() => this.loadTransactions(), 700);
    });
  }

  loadTransactions(): void {
    this.api.listTransactions({
      page: this.page,
      size: this.size,
      sortBy: this.sortBy,
      sortDir: this.sortDir,
      rail: this.railFilterCtrl.value || undefined,
      status: this.statusFilterCtrl.value || undefined,
      search: this.searchCtrl.value || undefined
    }).subscribe((res) => {
      this.transactions = res.content;
      this.totalElements = res.totalElements;
    });
  }

  retry(tx: PaymentTransaction): void {
    this.api.retryTransaction(tx.transactionRef).subscribe(() => {
      this.snackBar.open(`Retrying ${tx.transactionRef}`, 'OK', { duration: 3000 });
      setTimeout(() => this.loadTransactions(), 700);
    });
  }

  onPage(e: PageEvent): void {
    this.page = e.pageIndex;
    this.size = e.pageSize;
    this.loadTransactions();
  }

  onSort(s: Sort): void {
    this.sortBy = s.active || 'createdAt';
    this.sortDir = (s.direction as 'asc' | 'desc') || 'desc';
    this.loadTransactions();
  }
}
