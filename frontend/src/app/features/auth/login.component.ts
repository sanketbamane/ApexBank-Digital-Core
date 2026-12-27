import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, RouterLink,
    MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule
  ],
  template: `
    <div class="auth-wrapper">
      <div class="auth-brand">
        <div class="brand-badge">BFSI ENTERPRISE</div>
        <h1>ApexBank Digital Core</h1>
        <p>Unified Digital Banking, Loan Origination, Real-Time NEFT/RTGS/IMPS & Fraud Intelligence Platform.</p>
        <div class="demo-box">
          <div class="demo-title">Quick Demo Credentials</div>
          <div class="demo-buttons">
            <button mat-stroked-button type="button" (click)="fillDemo('admin@apexbank.com', 'Admin@123')">
              Admin
            </button>
            <button mat-stroked-button type="button" (click)="fillDemo('officer@apexbank.com', 'Officer@123')">
              Loan Officer
            </button>
            <button mat-stroked-button type="button" (click)="fillDemo('rahul.sharma@example.com', 'Customer@123')">
              Customer
            </button>
          </div>
        </div>
      </div>

      <mat-card class="auth-card">
        <h2>Sign In to Your Account</h2>
        <p class="subtitle">Secured with OAuth2 / JWT & Role-Based Access Control</p>

        <form [formGroup]="form" (ngSubmit)="onSubmit()">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Corporate or Personal Email</mat-label>
            <input matInput formControlName="email" type="email" placeholder="name@apexbank.com">
            <mat-icon matPrefix>mail</mat-icon>
            <mat-error *ngIf="form.get('email')?.hasError('required')">Email is required</mat-error>
            <mat-error *ngIf="form.get('email')?.hasError('email')">Enter a valid email</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Password</mat-label>
            <input matInput formControlName="password" [type]="hidePassword ? 'password' : 'text'">
            <mat-icon matPrefix>lock</mat-icon>
            <button mat-icon-button matSuffix type="button" (click)="hidePassword = !hidePassword">
              <mat-icon>{{ hidePassword ? 'visibility_off' : 'visibility' }}</mat-icon>
            </button>
            <mat-error *ngIf="form.get('password')?.hasError('required')">Password is required</mat-error>
          </mat-form-field>

          <button mat-flat-button color="primary" class="submit-btn full-width" type="submit" [disabled]="form.invalid || loading">
            {{ loading ? 'Authenticating...' : 'Sign In' }}
          </button>
        </form>

        <div class="auth-footer">
          New to ApexBank? <a routerLink="/register">Open a Digital Banking Account</a>
        </div>
      </mat-card>
    </div>
  `,
  styles: [`
    .auth-wrapper {
      min-height: 100vh;
      display: grid;
      grid-template-columns: 1.1fr 1fr;
      background: linear-gradient(135deg, #0f2544 0%, #1e3a5f 60%, #0d9488 100%);
      padding: 32px;
      gap: 32px;
      align-items: center;
    }
    @media (max-width: 900px) {
      .auth-wrapper { grid-template-columns: 1fr; padding: 16px; }
    }
    .auth-brand {
      color: #fff;
      padding: 24px 40px;
      h1 { font-size: 2.5rem; font-weight: 700; margin: 12px 0; }
      p { font-size: 1.05rem; color: #cbd5e1; line-height: 1.6; max-width: 520px; }
    }
    .brand-badge {
      display: inline-block;
      background: rgba(13, 148, 136, 0.25);
      border: 1px solid #2dd4bf;
      color: #99f6e4;
      padding: 4px 12px;
      border-radius: 999px;
      font-size: 0.75rem;
      font-weight: 600;
      letter-spacing: 0.08em;
    }
    .demo-box {
      margin-top: 32px;
      background: rgba(255,255,255,0.08);
      border: 1px solid rgba(255,255,255,0.18);
      border-radius: 12px;
      padding: 16px;
      max-width: 480px;
    }
    .demo-title { font-size: 0.85rem; font-weight: 600; color: #e2e8f0; margin-bottom: 10px; }
    .demo-buttons {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
      button { color: #fff; border-color: rgba(255,255,255,0.4); }
    }
    .auth-card {
      max-width: 440px;
      width: 100%;
      margin: 0 auto;
      padding: 36px;
      border-radius: 16px;
      h2 { margin: 0 0 6px; color: #0f2544; font-weight: 700; }
      .subtitle { margin: 0 0 24px; color: #64748b; font-size: 0.875rem; }
    }
    .submit-btn { height: 46px; font-weight: 600; margin-top: 8px; }
    .auth-footer {
      margin-top: 20px;
      text-align: center;
      font-size: 0.875rem;
      color: #64748b;
      a { color: #1d4ed8; font-weight: 600; text-decoration: none; }
    }
  `]
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  hidePassword = true;
  loading = false;

  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });

  fillDemo(email: string, password: string): void {
    this.form.patchValue({ email, password });
  }

  onSubmit(): void {
    if (this.form.invalid) return;
    this.loading = true;
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: (user) => {
        this.loading = false;
        this.snackBar.open(`Welcome back, ${user.fullName}`, 'OK', { duration: 3000 });
        this.router.navigate([user.role === 'ROLE_CUSTOMER' ? '/dashboard' : '/admin']);
      },
      error: () => {
        this.loading = false;
      }
    });
  }
}
