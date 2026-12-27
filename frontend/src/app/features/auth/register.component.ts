import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, RouterLink,
    MatCardModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatButtonModule
  ],
  template: `
    <div class="reg-wrapper">
      <mat-card class="reg-card">
        <h2>Customer Digital Onboarding</h2>
        <p class="subtitle">Create your ApexBank CIF profile to open accounts and apply for loans</p>

        <form [formGroup]="form" (ngSubmit)="onSubmit()" class="reg-grid">
          <mat-form-field appearance="outline">
            <mat-label>Full Name</mat-label>
            <input matInput formControlName="fullName">
            <mat-error *ngIf="form.get('fullName')?.hasError('required')">Full name is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput formControlName="email" type="email">
            <mat-error *ngIf="form.get('email')?.hasError('email')">Valid email required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Password (min 8 chars)</mat-label>
            <input matInput formControlName="password" type="password">
            <mat-error *ngIf="form.get('password')?.hasError('minlength')">Minimum 8 characters</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Phone Number</mat-label>
            <input matInput formControlName="phone" placeholder="+91-9876543210">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>PAN Number</mat-label>
            <input matInput formControlName="panNumber" placeholder="ABCPS1234K">
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Employment Type</mat-label>
            <mat-select formControlName="employmentType">
              <mat-option value="SALARIED">Salaried</mat-option>
              <mat-option value="SELF_EMPLOYED">Self-Employed / Business</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Annual Income (INR)</mat-label>
            <input matInput formControlName="annualIncome" type="number">
          </mat-form-field>

          <mat-form-field appearance="outline" class="span-2">
            <mat-label>Residential Address</mat-label>
            <input matInput formControlName="address">
          </mat-form-field>

          <div class="span-2 actions">
            <button mat-flat-button color="primary" type="submit" [disabled]="form.invalid || loading">
              {{ loading ? 'Creating Profile...' : 'Complete Registration' }}
            </button>
            <a mat-button routerLink="/login">Back to Sign In</a>
          </div>
        </form>
      </mat-card>
    </div>
  `,
  styles: [`
    .reg-wrapper {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      background: linear-gradient(135deg, #0f2544 0%, #1e3a5f 100%);
      padding: 24px;
    }
    .reg-card {
      max-width: 720px;
      width: 100%;
      padding: 32px;
      border-radius: 16px;
      h2 { margin: 0 0 6px; color: #0f2544; font-weight: 700; }
      .subtitle { margin: 0 0 24px; color: #64748b; font-size: 0.9rem; }
    }
    .reg-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 12px;
    }
    .span-2 { grid-column: span 2; }
    .actions { display: flex; gap: 12px; align-items: center; }
    @media (max-width: 640px) {
      .reg-grid { grid-template-columns: 1fr; }
      .span-2 { grid-column: span 1; }
    }
  `]
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  loading = false;

  form = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    phone: ['', Validators.required],
    panNumber: [''],
    employmentType: ['SALARIED'],
    annualIncome: [1200000, [Validators.required, Validators.min(100000)]],
    address: ['']
  });

  onSubmit(): void {
    if (this.form.invalid) return;
    this.loading = true;
    this.auth.register(this.form.getRawValue()).subscribe({
      next: () => {
        this.loading = false;
        this.snackBar.open('Registration successful! Please upload KYC documents.', 'OK', { duration: 4000 });
        this.router.navigate(['/dashboard']);
      },
      error: () => {
        this.loading = false;
      }
    });
  }
}
