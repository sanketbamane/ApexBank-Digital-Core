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
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../core/services/auth.service';
import { BankingApiService } from '../../core/services/banking-api.service';
import { EligibilityResponse, LoanApplication, LoanRepayment } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-loans',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe, DatePipe,
    MatTableModule, MatPaginatorModule, MatSortModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>Loan Origination, Eligibility & Repayment</h1>
        <p>Personal, Home & Business loans with real-time credit score evaluation and EMI amortization</p>
      </div>
    </div>

    <div class="loan-top-grid">
      <!-- Apply + Eligibility Calculator -->
      <div class="bfsi-card">
        <h3>Loan Application & EMI Eligibility Calculator</h3>
        <form [formGroup]="loanForm" class="loan-form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Loan Product</mat-label>
            <mat-select formControlName="loanType">
              <mat-option value="PERSONAL">Personal Loan</mat-option>
              <mat-option value="HOME">Home Loan</mat-option>
              <mat-option value="BUSINESS">Business Loan</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Requested Amount (INR)</mat-label>
            <input matInput type="number" formControlName="requestedAmount">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Tenure (Months)</mat-label>
            <input matInput type="number" formControlName="tenureMonths">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Credit Score (300 - 900)</mat-label>
            <input matInput type="number" formControlName="creditScore">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Annual Income (INR)</mat-label>
            <input matInput type="number" formControlName="annualIncome">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Existing Monthly EMIs (INR)</mat-label>
            <input matInput type="number" formControlName="existingMonthlyDebt">
          </mat-form-field>

          <div class="span-2" style="display:flex; gap:12px;">
            <button mat-stroked-button color="primary" type="button" (click)="checkEligibility()" [disabled]="loanForm.invalid">
              <mat-icon>calculate</mat-icon> Calculate Eligibility & EMI
            </button>
            <button mat-flat-button color="primary" type="button" (click)="submitApplication()" [disabled]="loanForm.invalid">
              <mat-icon>send</mat-icon> Submit Loan Application
            </button>
          </div>
        </form>
      </div>

      <!-- Eligibility Result Panel -->
      <div class="bfsi-card" *ngIf="eligibility">
        <div style="display:flex; justify-content:space-between; align-items:center;">
          <h3 style="margin:0;">Eligibility Assessment</h3>
          <app-status-badge [status]="eligibility.eligibilityStatus"></app-status-badge>
        </div>
        <div class="elig-metrics">
          <div>
            <small>Monthly EMI</small>
            <div class="big-num">{{ eligibility.estimatedEmi | currency:'INR':'symbol':'1.2-2' }}</div>
          </div>
          <div>
            <small>Max Eligible Loan</small>
            <div class="big-num">{{ eligibility.maxEligibleAmount | currency:'INR':'symbol':'1.0-0' }}</div>
          </div>
          <div>
            <small>Interest Rate</small>
            <div class="big-num">{{ eligibility.recommendedInterestRate }}% p.a.</div>
          </div>
          <div>
            <small>Credit Risk Band</small>
            <div class="big-num">{{ eligibility.creditRiskBand }}</div>
          </div>
        </div>
        <p style="margin-top:14px; color:#475569; font-size:0.9rem;">{{ eligibility.remarks }}</p>
      </div>
    </div>

    <!-- Server-side Paginated Loan Applications Table -->
    <div class="bfsi-card" style="margin-top:20px;">
      <div class="table-toolbar">
        <h3 style="margin:0; margin-right:auto;">Loan Applications</h3>
        <mat-form-field appearance="outline" style="width:160px;">
          <mat-label>Loan Type</mat-label>
          <mat-select [formControl]="typeFilterCtrl" (selectionChange)="loadLoans()">
            <mat-option value="ALL">All Types</mat-option>
            <mat-option value="PERSONAL">Personal</mat-option>
            <mat-option value="HOME">Home</mat-option>
            <mat-option value="BUSINESS">Business</mat-option>
          </mat-select>
        </mat-form-field>
        <mat-form-field appearance="outline" style="width:170px;">
          <mat-label>Status</mat-label>
          <mat-select [formControl]="statusFilterCtrl" (selectionChange)="loadLoans()">
            <mat-option value="ALL">All Statuses</mat-option>
            <mat-option value="UNDER_REVIEW">Under Review</mat-option>
            <mat-option value="APPROVED">Approved</mat-option>
            <mat-option value="REJECTED">Rejected</mat-option>
            <mat-option value="CLOSED">Closed</mat-option>
          </mat-select>
        </mat-form-field>
      </div>

      <div class="table-responsive">
        <table mat-table [dataSource]="loans" matSort (matSortChange)="onSort($event)">
          <ng-container matColumnDef="loanNumber">
            <th mat-header-cell *matHeaderCellDef>Loan #</th>
            <td mat-cell *matCellDef="let l" class="mono">{{ l.loanNumber }}</td>
          </ng-container>
          <ng-container matColumnDef="loanType">
            <th mat-header-cell *matHeaderCellDef>Product</th>
            <td mat-cell *matCellDef="let l">{{ l.loanType }}</td>
          </ng-container>
          <ng-container matColumnDef="requestedAmount">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Amount</th>
            <td mat-cell *matCellDef="let l" style="font-weight:600;">{{ l.requestedAmount | currency:'INR':'symbol':'1.0-0' }}</td>
          </ng-container>
          <ng-container matColumnDef="emiAmount">
            <th mat-header-cell *matHeaderCellDef>EMI / Mo</th>
            <td mat-cell *matCellDef="let l">{{ l.emiAmount | currency:'INR':'symbol':'1.2-2' }} ({{ l.interestRate }}%)</td>
          </ng-container>
          <ng-container matColumnDef="creditScore">
            <th mat-header-cell *matHeaderCellDef>Score</th>
            <td mat-cell *matCellDef="let l">{{ l.creditScore }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Status</th>
            <td mat-cell *matCellDef="let l"><app-status-badge [status]="l.status"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let l">
              <ng-container *ngIf="auth.isAdminOrOfficer && l.status === 'UNDER_REVIEW'">
                <button mat-button color="primary" (click)="decideLoan(l, 'APPROVED')">Approve</button>
                <button mat-button color="warn" (click)="decideLoan(l, 'REJECTED')">Reject</button>
              </ng-container>
              <button mat-stroked-button *ngIf="l.status === 'APPROVED'" (click)="viewSchedule(l)">
                EMI Schedule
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

    <!-- EMI Repayment Schedule -->
    <div class="bfsi-card" *ngIf="selectedLoan" style="margin-top:20px;">
      <h3>Repayment Schedule — {{ selectedLoan.loanNumber }}</h3>
      <div class="table-responsive">
        <table mat-table [dataSource]="repayments">
          <ng-container matColumnDef="installmentNumber">
            <th mat-header-cell *matHeaderCellDef>#</th>
            <td mat-cell *matCellDef="let r">{{ r.installmentNumber }}</td>
          </ng-container>
          <ng-container matColumnDef="dueDate">
            <th mat-header-cell *matHeaderCellDef>Due Date</th>
            <td mat-cell *matCellDef="let r">{{ r.dueDate | date:'mediumDate' }}</td>
          </ng-container>
          <ng-container matColumnDef="emiAmount">
            <th mat-header-cell *matHeaderCellDef>EMI</th>
            <td mat-cell *matCellDef="let r">{{ r.emiAmount | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="principalComponent">
            <th mat-header-cell *matHeaderCellDef>Principal</th>
            <td mat-cell *matCellDef="let r">{{ r.principalComponent | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="interestComponent">
            <th mat-header-cell *matHeaderCellDef>Interest</th>
            <td mat-cell *matCellDef="let r">{{ r.interestComponent | currency:'INR':'symbol':'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Status</th>
            <td mat-cell *matCellDef="let r"><app-status-badge [status]="r.status"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="pay">
            <th mat-header-cell *matHeaderCellDef>Action</th>
            <td mat-cell *matCellDef="let r">
              <button mat-flat-button color="primary" *ngIf="r.status === 'PENDING'" (click)="payEmi(r)">
                Pay EMI
              </button>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="repaymentColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: repaymentColumns;"></tr>
        </table>
      </div>
    </div>
  `,
  styles: [`
    .loan-top-grid { display: grid; grid-template-columns: 1.4fr 1fr; gap: 20px; }
    .loan-form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .span-2 { grid-column: span 2; }
    @media (max-width: 900px) { .loan-top-grid, .loan-form-grid { grid-template-columns: 1fr; } .span-2 { grid-column: span 1; } }
    h3 { margin: 0 0 14px; color: #0f2544; font-size: 1.05rem; }
    .elig-metrics {
      display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px;
      small { color: #64748b; text-transform: uppercase; font-size: 0.72rem; font-weight: 600; }
      .big-num { font-size: 1.25rem; font-weight: 700; color: #0f2544; margin-top: 4px; }
    }
  `]
})
export class LoansComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(BankingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  loans: LoanApplication[] = [];
  displayedColumns = ['loanNumber', 'loanType', 'requestedAmount', 'emiAmount', 'creditScore', 'status', 'actions'];
  totalElements = 0;
  page = 0;
  size = 10;
  sortBy = 'createdAt';
  sortDir: 'asc' | 'desc' = 'desc';
  typeFilterCtrl = this.fb.control('ALL');
  statusFilterCtrl = this.fb.control('ALL');

  eligibility?: EligibilityResponse;
  selectedLoan?: LoanApplication;
  repayments: LoanRepayment[] = [];
  repaymentColumns = ['installmentNumber', 'dueDate', 'emiAmount', 'principalComponent', 'interestComponent', 'status', 'pay'];

  loanForm = this.fb.nonNullable.group({
    loanType: ['PERSONAL', Validators.required],
    requestedAmount: [500000, [Validators.required, Validators.min(10000)]],
    tenureMonths: [36, [Validators.required, Validators.min(6), Validators.max(360)]],
    creditScore: [760, [Validators.required, Validators.min(300), Validators.max(900)]],
    annualIncome: [1500000, [Validators.required, Validators.min(100000)]],
    existingMonthlyDebt: [0, [Validators.min(0)]]
  });

  ngOnInit(): void {
    this.loadLoans();
  }

  checkEligibility(): void {
    if (this.loanForm.invalid) return;
    this.api.previewEligibility(this.loanForm.getRawValue()).subscribe((res) => {
      this.eligibility = res;
    });
  }

  submitApplication(): void {
    if (this.loanForm.invalid) return;
    this.api.applyLoan(this.loanForm.getRawValue()).subscribe((loan) => {
      this.snackBar.open(`Loan application ${loan.loanNumber} submitted`, 'OK', { duration: 3500 });
      this.loadLoans();
    });
  }

  loadLoans(): void {
    this.api.listLoans({
      page: this.page,
      size: this.size,
      sortBy: this.sortBy,
      sortDir: this.sortDir,
      loanType: this.typeFilterCtrl.value || undefined,
      status: this.statusFilterCtrl.value || undefined
    }).subscribe((res) => {
      this.loans = res.content;
      this.totalElements = res.totalElements;
    });
  }

  onPage(e: PageEvent): void {
    this.page = e.pageIndex;
    this.size = e.pageSize;
    this.loadLoans();
  }

  onSort(s: Sort): void {
    this.sortBy = s.active || 'createdAt';
    this.sortDir = (s.direction as 'asc' | 'desc') || 'desc';
    this.loadLoans();
  }

  decideLoan(loan: LoanApplication, decision: 'APPROVED' | 'REJECTED'): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: `${decision === 'APPROVED' ? 'Approve' : 'Reject'} Loan ${loan.loanNumber}`,
        message: `Requested Amount: ₹${loan.requestedAmount}. Confirm decision?`,
        confirmLabel: decision,
        showRemarks: true,
        color: decision === 'APPROVED' ? 'primary' : 'warn'
      }
    });

    ref.afterClosed().subscribe((result) => {
      if (result?.confirmed) {
        this.api.decideLoan(loan.id, decision, loan.requestedAmount, result.remarks).subscribe(() => {
          this.snackBar.open(`Loan ${loan.loanNumber} ${decision}`, 'OK', { duration: 3000 });
          this.loadLoans();
        });
      }
    });
  }

  viewSchedule(loan: LoanApplication): void {
    this.selectedLoan = loan;
    this.api.getLoanRepayments(loan.id).subscribe((list) => {
      this.repayments = list;
    });
  }

  payEmi(r: LoanRepayment): void {
    if (!this.selectedLoan) return;
    this.api.payInstallment(this.selectedLoan.id, r.id).subscribe(() => {
      this.snackBar.open(`Installment #${r.installmentNumber} paid!`, 'OK', { duration: 3000 });
      this.viewSchedule(this.selectedLoan!);
      this.loadLoans();
    });
  }
}
