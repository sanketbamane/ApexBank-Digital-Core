import { Component, OnInit, inject } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { BankingApiService } from '../../core/services/banking-api.service';
import { BankAccount, LoanApplication, PaymentTransaction } from '../../core/models/banking.models';
import { StatCardComponent } from '../../shared/components/stat-card.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-customer-dashboard',
  standalone: true,
  imports: [
    CommonModule, RouterLink, CurrencyPipe,
    MatButtonModule, MatIconModule, StatCardComponent, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>Welcome, {{ auth.currentUser?.fullName }}</h1>
        <p>Your Digital Banking, Accounts, Loans & Payment Summary</p>
      </div>
      <div style="display:flex; gap:10px;">
        <a mat-stroked-button color="primary" routerLink="/accounts">
          <mat-icon>swap_horiz</mat-icon> Fund Transfer
        </a>
        <a mat-flat-button color="primary" routerLink="/loans">
          <mat-icon>request_quote</mat-icon> Apply for Loan
        </a>
      </div>
    </div>

    <div class="kpi-grid">
      <app-stat-card
        label="Total Liquid Balance"
        [value]="(totalBalance | currency:'INR':'symbol':'1.0-0') || '₹0'"
        [subtitle]="accounts.length + ' Active Accounts'"
        icon="account_balance_wallet"
        accent="emerald">
      </app-stat-card>
      <app-stat-card
        label="KYC Verification"
        [value]="auth.currentUser?.kycStatus || 'PENDING'"
        [subtitle]="'Onboarding: ' + (auth.currentUser?.onboardingStatus || 'PENDING')"
        icon="verified_user"
        accent="navy">
      </app-stat-card>
      <app-stat-card
        label="Active Loan Applications"
        [value]="loans.length"
        subtitle="Personal, Home & Business"
        icon="credit_score"
        accent="amber">
      </app-stat-card>
      <app-stat-card
        label="Recent Rail Transfers"
        [value]="transactions.length"
        subtitle="NEFT / RTGS / IMPS"
        icon="payments"
        accent="navy">
      </app-stat-card>
    </div>

    <div class="dash-grid">
      <div class="bfsi-card">
        <h3>My Bank Accounts</h3>
        <div *ngFor="let acc of accounts" class="list-row">
          <div>
            <div class="mono" style="font-weight:600;">{{ acc.accountNumber }}</div>
            <small>{{ acc.accountType }} • IFSC {{ acc.ifscCode }}</small>
          </div>
          <div style="text-align:right;">
            <div style="font-weight:700; color:#0f2544;">{{ acc.balance | currency:'INR':'symbol':'1.2-2' }}</div>
            <app-status-badge [status]="acc.status"></app-status-badge>
          </div>
        </div>
        <p *ngIf="accounts.length === 0" style="color:#64748b;">No accounts opened yet.</p>
      </div>

      <div class="bfsi-card">
        <h3>Recent Payment Transactions</h3>
        <div *ngFor="let tx of transactions" class="list-row">
          <div>
            <div class="mono" style="font-weight:600;">{{ tx.transactionRef }}</div>
            <small>{{ tx.paymentRail }} → {{ tx.beneficiaryName }}</small>
          </div>
          <div style="text-align:right;">
            <div style="font-weight:700;">{{ tx.amount | currency:'INR':'symbol':'1.2-2' }}</div>
            <app-status-badge [status]="tx.status"></app-status-badge>
          </div>
        </div>
        <p *ngIf="transactions.length === 0" style="color:#64748b;">No recent transactions.</p>
      </div>
    </div>
  `,
  styles: [`
    .dash-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
    @media (max-width: 900px) { .dash-grid { grid-template-columns: 1fr; } }
    h3 { margin: 0 0 14px; color: #0f2544; font-size: 1.05rem; }
    .list-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 0;
      border-bottom: 1px solid #f1f5f9;
      &:last-child { border-bottom: none; }
      small { color: #64748b; }
    }
  `]
})
export class CustomerDashboardComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(BankingApiService);

  accounts: BankAccount[] = [];
  loans: LoanApplication[] = [];
  transactions: PaymentTransaction[] = [];
  totalBalance = 0;

  ngOnInit(): void {
    forkJoin({
      accounts: this.api.listAccounts({ page: 0, size: 10 }),
      loans: this.api.listLoans({ page: 0, size: 5 }),
      txs: this.api.listTransactions({ page: 0, size: 5 })
    }).subscribe(({ accounts, loans, txs }) => {
      this.accounts = accounts.content;
      this.totalBalance = this.accounts.reduce((sum, a) => sum + a.balance, 0);
      this.loans = loans.content;
      this.transactions = txs.content;
    });
  }
}
