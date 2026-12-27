import { Component, OnInit, inject } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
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
import { CustomerProfile } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-customers',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, CurrencyPipe,
    MatTableModule, MatPaginatorModule, MatSortModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, StatusBadgeComponent
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>{{ auth.isAdminOrOfficer ? 'Customer Onboarding & KYC Registry' : 'My Profile & KYC Verification' }}</h1>
        <p>Manage customer profiles, KYC document uploads, and onboarding approvals</p>
      </div>
    </div>

    <!-- Admin / Officer View: Server-side Paginated Table -->
    <div class="bfsi-card" *ngIf="auth.isAdminOrOfficer">
      <div class="table-toolbar">
        <mat-form-field appearance="outline" style="min-width:260px;">
          <mat-label>Search Name, Email, or CIF</mat-label>
          <input matInput [formControl]="searchCtrl" (keyup.enter)="loadCustomers()">
          <mat-icon matSuffix>search</mat-icon>
        </mat-form-field>

        <mat-form-field appearance="outline" style="width:180px;">
          <mat-label>KYC Status</mat-label>
          <mat-select [formControl]="kycFilterCtrl" (selectionChange)="loadCustomers()">
            <mat-option value="ALL">All Statuses</mat-option>
            <mat-option value="PENDING">Pending</mat-option>
            <mat-option value="SUBMITTED">Submitted</mat-option>
            <mat-option value="VERIFIED">Verified</mat-option>
            <mat-option value="REJECTED">Rejected</mat-option>
          </mat-select>
        </mat-form-field>

        <button mat-flat-button color="primary" (click)="loadCustomers()">Apply Filters</button>
      </div>

      <div class="table-responsive">
        <table mat-table [dataSource]="customers" matSort (matSortChange)="onSort($event)">
          <ng-container matColumnDef="cifNumber">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>CIF Number</th>
            <td mat-cell *matCellDef="let c" class="mono">{{ c.cifNumber }}</td>
          </ng-container>
          <ng-container matColumnDef="fullName">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Customer</th>
            <td mat-cell *matCellDef="let c">
              <div style="font-weight:600;">{{ c.fullName }}</div>
              <small style="color:#64748b;">{{ c.email }}</small>
            </td>
          </ng-container>
          <ng-container matColumnDef="creditScore">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>Credit Score</th>
            <td mat-cell *matCellDef="let c">{{ c.creditScore }}</td>
          </ng-container>
          <ng-container matColumnDef="kycStatus">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>KYC Status</th>
            <td mat-cell *matCellDef="let c"><app-status-badge [status]="c.kycStatus"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="onboardingStatus">
            <th mat-header-cell *matHeaderCellDef>Onboarding</th>
            <td mat-cell *matCellDef="let c"><app-status-badge [status]="c.onboardingStatus"></app-status-badge></td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Workflow Actions</th>
            <td mat-cell *matCellDef="let c">
              <button mat-button color="primary" *ngIf="c.kycStatus !== 'VERIFIED'" (click)="reviewKyc(c, 'VERIFIED')">
                Verify KYC
              </button>
              <button mat-button color="warn" *ngIf="c.kycStatus === 'SUBMITTED'" (click)="reviewKyc(c, 'REJECTED')">
                Reject
              </button>
              <button mat-stroked-button color="primary"
                      *ngIf="c.kycStatus === 'VERIFIED' && c.onboardingStatus === 'PENDING_APPROVAL'"
                      (click)="approveOnboarding(c)">
                Approve Onboarding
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

    <!-- Customer Self-Service Profile & KYC Upload -->
    <div class="customer-grid" *ngIf="!auth.isAdminOrOfficer && myProfile">
      <div class="bfsi-card">
        <h3>Profile Details ({{ myProfile.cifNumber }})</h3>
        <div style="margin-bottom:16px; display:flex; gap:10px;">
          <app-status-badge [status]="myProfile.kycStatus"></app-status-badge>
          <app-status-badge [status]="myProfile.onboardingStatus"></app-status-badge>
        </div>

        <form [formGroup]="profileForm" (ngSubmit)="saveProfile()" class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Full Name</mat-label>
            <input matInput formControlName="fullName">
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Phone</mat-label>
            <input matInput formControlName="phone">
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>PAN Number</mat-label>
            <input matInput formControlName="panNumber">
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Annual Income (INR)</mat-label>
            <input matInput type="number" formControlName="annualIncome">
          </mat-form-field>
          <mat-form-field appearance="outline" class="span-2">
            <mat-label>Address</mat-label>
            <input matInput formControlName="address">
          </mat-form-field>
          <div class="span-2">
            <button mat-flat-button color="primary" type="submit" [disabled]="profileForm.invalid">Update Profile</button>
          </div>
        </form>
      </div>

      <div class="bfsi-card">
        <h3>KYC Document Upload</h3>
        <form [formGroup]="kycForm" (ngSubmit)="uploadKyc()" class="kyc-form">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Document Type</mat-label>
            <mat-select formControlName="documentType">
              <mat-option value="PAN">PAN Card</mat-option>
              <mat-option value="AADHAAR">Aadhaar Card</mat-option>
              <mat-option value="PASSPORT">Passport</mat-option>
              <mat-option value="INCOME_PROOF">Income / Salary Proof</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Document Number</mat-label>
            <input matInput formControlName="documentNumber" placeholder="e.g. ABCPS1234K">
          </mat-form-field>

          <div style="margin-bottom:16px;">
            <input type="file" (change)="onFileSelected($event)" accept=".pdf,.png,.jpg,.jpeg">
          </div>

          <button mat-flat-button color="primary" type="submit" [disabled]="kycForm.invalid || !selectedFile">
            <mat-icon>upload_file</mat-icon> Upload KYC Document
          </button>
        </form>

        <h4 style="margin:24px 0 8px;">Uploaded Documents</h4>
        <div *ngFor="let doc of myProfile.kycDocuments" class="doc-item">
          <div>
            <strong>{{ doc.documentType }}</strong> ({{ doc.documentNumber }})
            <div style="font-size:0.8rem; color:#64748b;">{{ doc.fileName }}</div>
          </div>
          <app-status-badge [status]="doc.verificationStatus"></app-status-badge>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .customer-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 20px; }
    @media (max-width: 900px) { .customer-grid { grid-template-columns: 1fr; } }
    .form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .span-2 { grid-column: span 2; }
    .doc-item {
      display: flex; justify-content: space-between; align-items: center;
      padding: 10px 0; border-bottom: 1px solid #f1f5f9;
    }
  `]
})
export class CustomersComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(BankingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  displayedColumns = ['cifNumber', 'fullName', 'creditScore', 'kycStatus', 'onboardingStatus', 'actions'];
  customers: CustomerProfile[] = [];
  totalElements = 0;
  page = 0;
  size = 10;
  sortBy = 'createdAt';
  sortDir: 'asc' | 'desc' = 'desc';

  searchCtrl = this.fb.control('');
  kycFilterCtrl = this.fb.control('ALL');

  myProfile?: CustomerProfile;
  selectedFile?: File;

  profileForm = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    phone: ['', Validators.required],
    panNumber: [''],
    annualIncome: [0],
    address: ['']
  });

  kycForm = this.fb.nonNullable.group({
    documentType: ['PAN', Validators.required],
    documentNumber: ['', Validators.required]
  });

  ngOnInit(): void {
    if (this.auth.isAdminOrOfficer) {
      this.loadCustomers();
    } else if (this.auth.currentUser?.customerId) {
      this.loadMyProfile(this.auth.currentUser.customerId);
    }
  }

  loadCustomers(): void {
    this.api.listCustomers({
      page: this.page,
      size: this.size,
      sortBy: this.sortBy,
      sortDir: this.sortDir,
      search: this.searchCtrl.value || undefined,
      kycStatus: this.kycFilterCtrl.value || undefined
    }).subscribe((res) => {
      this.customers = res.content;
      this.totalElements = res.totalElements;
    });
  }

  onPage(e: PageEvent): void {
    this.page = e.pageIndex;
    this.size = e.pageSize;
    this.loadCustomers();
  }

  onSort(s: Sort): void {
    this.sortBy = s.active || 'createdAt';
    this.sortDir = (s.direction as 'asc' | 'desc') || 'desc';
    this.loadCustomers();
  }

  reviewKyc(c: CustomerProfile, status: 'VERIFIED' | 'REJECTED'): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: `${status === 'VERIFIED' ? 'Verify' : 'Reject'} KYC for ${c.fullName}`,
        message: `CIF: ${c.cifNumber}. Confirm KYC status update to ${status}?`,
        confirmLabel: status === 'VERIFIED' ? 'Verify KYC' : 'Reject KYC',
        showRemarks: true,
        color: status === 'VERIFIED' ? 'primary' : 'warn'
      }
    });

    ref.afterClosed().subscribe((result) => {
      if (result?.confirmed) {
        this.api.verifyKyc(c.id, status, result.remarks || '').subscribe(() => {
          this.snackBar.open(`KYC ${status} for ${c.fullName}`, 'OK', { duration: 3000 });
          this.loadCustomers();
        });
      }
    });
  }

  approveOnboarding(c: CustomerProfile): void {
    this.api.decideOnboarding(c.id, 'APPROVED', 'Onboarding approved after KYC verification').subscribe(() => {
      this.snackBar.open(`${c.fullName} onboarding approved`, 'OK', { duration: 3000 });
      this.loadCustomers();
    });
  }

  loadMyProfile(id: number): void {
    this.api.getCustomer(id).subscribe((p) => {
      this.myProfile = p;
      this.profileForm.patchValue({
        fullName: p.fullName,
        phone: p.phone,
        panNumber: p.panNumber || '',
        annualIncome: p.annualIncome || 0,
        address: p.address || ''
      });
    });
  }

  saveProfile(): void {
    if (!this.myProfile || this.profileForm.invalid) return;
    this.api.updateCustomer(this.myProfile.id, this.profileForm.getRawValue()).subscribe((updated) => {
      this.myProfile = updated;
      this.snackBar.open('Profile updated successfully', 'OK', { duration: 3000 });
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.selectedFile = input.files[0];
    }
  }

  uploadKyc(): void {
    if (!this.myProfile || !this.selectedFile || this.kycForm.invalid) return;
    const { documentType, documentNumber } = this.kycForm.getRawValue();
    this.api.uploadKycDocument(this.myProfile.id, documentType, documentNumber, this.selectedFile).subscribe(() => {
      this.snackBar.open('KYC document uploaded for verification', 'OK', { duration: 3000 });
      this.selectedFile = undefined;
      this.loadMyProfile(this.myProfile!.id);
    });
  }
}
