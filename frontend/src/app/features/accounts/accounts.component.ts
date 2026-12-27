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
import { AccountLedgerEntry, BankAccount } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-accounts',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe, DatePipe,
    MatTableModule, MatPaginatorModule, MatSortModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>Accounts & Fund Transfers</h1>
        <p>Manage Savings & Current accounts, intra-bank transfers, and account ledger history</p>
      </div>
    </div>

    <div class="accounts-grid">
      <!-- Open Account Form -->
      <div class="bfsi-card">
        <h3>Open New Bank Account</h3>
        <form [formGroup]="openForm" (ngSubmit)="createAccount()" class="stack-form">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Account Type</mat-label>
            <mat-select formControlName="accountType">
              <mat-option value="SAVINGS">Savings Account (4% p.a.)</mat-option>
              <mat-option value="CURRENT">Current Business Account</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Initial Deposit (INR)</mat-label>
            <input matInput type="number" formControlName="initialDeposit">
          </mat-form-field>

          <button mat-flat-button color="primary" type="submit" [disabled]="openForm.invalid">
            <mat-icon>add_card</mat-icon> Open Account
          </button>
        </form>
      </div>

      <!-- Intra-Bank Fund Transfer -->
      <div class="bfsi-card">
        <h3>Intra-Bank Fund Transfer</h3>
        <form [formGroup]="transferForm" (ngSubmit)="transferFunds()" class="transfer-grid">
          <mat-form-field appearance="outline">
            <mat-label>From Account</mat-label>
            <mat-select formControlName="sourceAccountNumber">
              <mat-option *ngFor="let a of accounts" [value]="a.accountNumber">
                {{ a.accountNumber }} ({{ a.balance | currency:'INR':'symbol':'1.0-0' }})
              </mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Destination Account Number</mat-label>
            <input matInput formControlName="destinationAccountNumber" placeholder="e.g. 100100000002">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Amount (INR)</mat-label>
            <input matInput type="number" formControlName="amount">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Remarks</mat-label>
            <input matInput formControlName="remarks" placeholder="Payment description">
          </mat-form-field>

          <div style="grid-column: span 2;">
            <button mat-flat-button color="primary" type="submit" [disabled]="transferForm.invalid">
              <mat-icon>send</mat-icon> Transfer Instantly
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Account Selector Cards -->
    <div class="acc-cards">
      <div *ngFor="let acc of accounts"
           class="bfsi-card acc-card"
           [class.selected]="selectedAccount?.accountNumber === acc.accountNumber"
           (click)="selectAccount(acc)">
        <div style="display:flex; justify-content:space-between; align-items:center;">
          <app-status-badge [status]="acc.accountType"></app-status-badge>
          <app-status-badge [status]="acc.status"></app-status-badge>
        </div>
        <div class="mono acc-num">{{ acc.accountNumber }}</div>
        <div class="acc-bal">{{ acc.balance | currency:'INR':'symbol':'1.2-2' }}</div>
        <small style="color:#64748b;">IFSC: {{ acc.ifscCode }} • Daily Limit: {{ acc.dailyTransferLimit | currency:'INR':'symbol':'1.0-0' }}</small>
      </div>
    </div>

    <!-- Server-side Ledger Table -->
    <div class="bfsi-card" *ngIf="selectedAccount" style="margin-top:20px;">
      <div class="table-toolbar">
        <h3 style="margin:0; margin-right:auto;">Ledger Statement — {{ selectedAccount.accountNumber }}</h3>
        <mat-form-field appearance="outline" style="width:200px;">
          <mat-label>Search Ref / Desc</mat-label>
          <input matInput [formControl]="ledgerSearchCtrl" (keyup.enter)="loadLedger()">
        </mat-form-field>
        <mat-form-field appearance="outline" style="width:150px;">
          <mat-label>Entry Type</mat-label>
          <mat-select [formControl]="ledgerTypeCtrl" (selectionChange)="loadLedger()">
            <mat-option value="ALL">All</mat-option>
            <mat-option value="CREDIT">Credit</mat-option>
            <mat-option value="DEBIT">Debit</mat-option>
          </mat-select>
        </mat-form-field>
        <button mat-stroked-button (click)="loadLedger()">Filter</button>
      </div>

      <div class="table-responsive">
        <table mat-table [dataSource]="ledger" matSort (matSortChange)="onLedgerSort($event)">
          <ng-container matColumnDef="createdAt">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Date</th>
            <td mat-cell *matCellDef="let e">{{ e.createdAt | date:'medium' }}</td>
          </ng-container>
          <ng-container matColumnDef="transactionRef">
            <th mat-header-cell *matHeaderCellDef>Reference</th>
            <td mat-cell *matCellDef="let e" class="mono">{{ e.transactionRef }}</td>
          </ng-container>
          <ng-container matColumnDef="description">
            <th mat-header-cell *matHeaderCellDef>Description</th>
            <td mat-cell *matCellDef="let e">{{ e.description }}</td>
          </ng-container>
          <ng-container matColumnDef="entryType">
            <th mat-header-cell *matHeaderCellDef>Type</th>
            <td mat-cell *matCellDef="let e"><app-status-badge [status]="e.entryType"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="amount">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Amount</th>
            <td mat-cell *matCellDef="let e" style="font-weight:600;">{{ e.amount | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="balanceAfter">
            <th mat-header-cell *matHeaderCellDef>Balance After</th>
            <td mat-cell *matCellDef="let e">{{ e.balanceAfter | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="ledgerColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: ledgerColumns;"></tr>
        </table>
      </div>

      <mat-paginator
        [length]="ledgerTotal"
        [pageIndex]="ledgerPage"
        [pageSize]="ledgerSize"
        [pageSizeOptions]="[5, 10, 25]"
        (page)="onLedgerPage($event)">
      </mat-paginator>
    </div>
  `,
  styles: [`
    .accounts-grid { display: grid; grid-template-columns: 1fr 1.6fr; gap: 20px; margin-bottom: 20px; }
    .transfer-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    @media (max-width: 900px) { .accounts-grid, .transfer-grid { grid-template-columns: 1fr; } }
    h3 { margin: 0 0 14px; color: #0f2544; font-size: 1.05rem; }
    .acc-cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; }
    .acc-card {
      cursor: pointer;
      transition: border-color 0.2s, transform 0.15s;
      &:hover { transform: translateY(-2px); border-color: #1d4ed8; }
      &.selected { border: 2px solid #0d9488; background: #f0fdfa; }
    }
    .acc-num { font-size: 1.1rem; font-weight: 700; margin: 12px 0 6px; color: #0f2544; }
    .acc-bal { font-size: 1.45rem; font-weight: 700; color: #0d9488; margin-bottom: 6px; }
  `]
})
export class AccountsComponent implements OnInit {
  private readonly api = inject(BankingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly snackBar = inject(MatSnackBar);

  accounts: BankAccount[] = [];
  selectedAccount?: BankAccount;

  ledger: AccountLedgerEntry[] = [];
  ledgerColumns = ['createdAt', 'transactionRef', 'description', 'entryType', 'amount', 'balanceAfter'];
  ledgerTotal = 0;
  ledgerPage = 0;
  ledgerSize = 10;
  ledgerSortBy = 'createdAt';
  ledgerSortDir: 'asc' | 'desc' = 'desc';
  ledgerSearchCtrl = this.fb.control('');
  ledgerTypeCtrl = this.fb.control('ALL');

  openForm = this.fb.nonNullable.group({
    accountType: ['SAVINGS', Validators.required],
    initialDeposit: [10000, [Validators.required, Validators.min(0)]]
  });

  transferForm = this.fb.nonNullable.group({
    sourceAccountNumber: ['', Validators.required],
    destinationAccountNumber: ['', Validators.required],
    amount: [1000, [Validators.required, Validators.min(1)]],
    remarks: ['']
  });

  ngOnInit(): void {
    this.loadAccounts();
  }

  loadAccounts(): void {
    this.api.listAccounts({ page: 0, size: 20 }).subscribe((res) => {
      this.accounts = res.content;
      if (this.accounts.length > 0) {
        const current = this.selectedAccount
          ? this.accounts.find((a) => a.accountNumber === this.selectedAccount!.accountNumber) || this.accounts[0]
          : this.accounts[0];
        this.selectAccount(current);
        this.transferForm.patchValue({ sourceAccountNumber: current.accountNumber });
      }
    });
  }

  selectAccount(acc: BankAccount): void {
    this.selectedAccount = acc;
    this.ledgerPage = 0;
    this.loadLedger();
  }

  loadLedger(): void {
    if (!this.selectedAccount) return;
    this.api.getAccountLedger(this.selectedAccount.accountNumber, {
      page: this.ledgerPage,
      size: this.ledgerSize,
      sortBy: this.ledgerSortBy,
      sortDir: this.ledgerSortDir,
      entryType: this.ledgerTypeCtrl.value || undefined,
      search: this.ledgerSearchCtrl.value || undefined
    }).subscribe((res) => {
      this.ledger = res.content;
      this.ledgerTotal = res.totalElements;
    });
  }

  onLedgerPage(e: PageEvent): void {
    this.ledgerPage = e.pageIndex;
    this.ledgerSize = e.pageSize;
    this.loadLedger();
  }

  onLedgerSort(s: Sort): void {
    this.ledgerSortBy = s.active || 'createdAt';
    this.ledgerSortDir = (s.direction as 'asc' | 'desc') || 'desc';
    this.loadLedger();
  }

  createAccount(): void {
    if (this.openForm.invalid) return;
    this.api.createAccount(this.openForm.getRawValue()).subscribe((acc) => {
      this.snackBar.open(`Opened ${acc.accountType} account ${acc.accountNumber}`, 'OK', { duration: 3500 });
      this.loadAccounts();
    });
  }

  transferFunds(): void {
    if (this.transferForm.invalid) return;
    this.api.transferFunds(this.transferForm.getRawValue()).subscribe(() => {
      this.snackBar.open('Fund transfer settled!', 'OK', { duration: 3500 });
      this.loadAccounts();
    });
  }
}
