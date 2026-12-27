import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatListModule } from '@angular/material/list';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '../core/services/auth.service';
import { UserRole } from '../core/models/banking.models';

interface NavItem {
  label: string;
  route: string;
  icon: string;
  roles: UserRole[];
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [
    CommonModule, RouterOutlet, RouterLink, RouterLinkActive,
    MatSidenavModule, MatToolbarModule, MatListModule, MatIconModule, MatButtonModule
  ],
  template: `
    <mat-sidenav-container class="shell-container">
      <mat-sidenav #sidenav mode="side" opened class="shell-sidenav">
        <div class="sidenav-brand">
          <mat-icon class="brand-icon">account_balance</mat-icon>
          <div>
            <div class="brand-name">ApexBank</div>
            <div class="brand-sub">BFSI Core Platform</div>
          </div>
        </div>

        <mat-nav-list class="nav-list">
          <ng-container *ngFor="let item of navItems">
            <a mat-list-item
               *ngIf="auth.hasAnyRole(item.roles)"
               [routerLink]="item.route"
               routerLinkActive="active-link"
               class="nav-item">
              <mat-icon matListItemIcon>{{ item.icon }}</mat-icon>
              <span matListItemTitle>{{ item.label }}</span>
            </a>
          </ng-container>
        </mat-nav-list>

        <div class="sidenav-footer" *ngIf="auth.currentUser$ | async as user">
          <div class="user-name">{{ user.fullName }}</div>
          <div class="user-role">{{ user.role.replace('ROLE_', '') }}</div>
          <button mat-stroked-button class="logout-btn" (click)="auth.logout()">
            <mat-icon>logout</mat-icon> Sign Out
          </button>
        </div>
      </mat-sidenav>

      <mat-sidenav-content class="shell-content">
        <mat-toolbar class="top-toolbar">
          <button mat-icon-button (click)="sidenav.toggle()">
            <mat-icon>menu</mat-icon>
          </button>
          <span class="toolbar-title">Enterprise Digital Banking & Loan Management</span>
          <span class="spacer"></span>
          <span class="env-chip">LIVE KAFKA + POSTGRES</span>
        </mat-toolbar>

        <main class="main-body">
          <router-outlet></router-outlet>
        </main>
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: [`
    .shell-container { height: 100vh; }
    .shell-sidenav {
      width: 260px;
      background: #0f2544;
      color: #f8fafc;
      display: flex;
      flex-direction: column;
      border-right: none;
    }
    .sidenav-brand {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 22px 20px;
      border-bottom: 1px solid rgba(255,255,255,0.1);
    }
    .brand-icon { color: #2dd4bf; font-size: 30px; width: 30px; height: 30px; }
    .brand-name { font-size: 1.15rem; font-weight: 700; color: #fff; }
    .brand-sub { font-size: 0.72rem; color: #94a3b8; text-transform: uppercase; letter-spacing: 0.05em; }
    .nav-list { padding: 12px 10px; flex: 1; }
    .nav-item {
      color: #cbd5e1 !important;
      border-radius: 8px;
      margin-bottom: 4px;
      mat-icon { color: #94a3b8; }
    }
    .active-link {
      background: rgba(45, 212, 191, 0.16) !important;
      color: #ffffff !important;
      font-weight: 600;
      mat-icon { color: #2dd4bf !important; }
    }
    .sidenav-footer {
      padding: 16px 20px;
      border-top: 1px solid rgba(255,255,255,0.1);
      .user-name { font-weight: 600; font-size: 0.9rem; color: #fff; }
      .user-role { font-size: 0.75rem; color: #2dd4bf; margin-bottom: 12px; }
      .logout-btn { width: 100%; color: #f8fafc; border-color: rgba(255,255,255,0.25); }
    }
    .top-toolbar {
      background: #ffffff;
      border-bottom: 1px solid #e2e8f0;
      color: #0f2544;
      position: sticky;
      top: 0;
      z-index: 10;
    }
    .toolbar-title { font-size: 1rem; font-weight: 600; margin-left: 8px; }
    .spacer { flex: 1; }
    .env-chip {
      font-size: 0.7rem;
      font-weight: 600;
      background: #ecfdf5;
      color: #047857;
      border: 1px solid #a7f3d0;
      padding: 4px 10px;
      border-radius: 999px;
    }
    .main-body {
      padding: 24px;
      max-width: 1440px;
      margin: 0 auto;
    }
  `]
})
export class ShellComponent {
  readonly auth = inject(AuthService);

  readonly navItems: NavItem[] = [
    { label: 'Admin Executive', route: '/admin', icon: 'insights', roles: ['ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'My Banking Home', route: '/dashboard', icon: 'dashboard', roles: ['ROLE_CUSTOMER', 'ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'Customers & KYC', route: '/customers', icon: 'badge', roles: ['ROLE_CUSTOMER', 'ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'Accounts & Transfers', route: '/accounts', icon: 'account_balance_wallet', roles: ['ROLE_CUSTOMER', 'ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'Loans & EMI', route: '/loans', icon: 'request_quote', roles: ['ROLE_CUSTOMER', 'ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'NEFT / RTGS / IMPS', route: '/transactions', icon: 'swap_horiz', roles: ['ROLE_CUSTOMER', 'ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] },
    { label: 'Fraud Intelligence', route: '/fraud', icon: 'security', roles: ['ROLE_ADMIN', 'ROLE_LOAN_OFFICER'] }
  ];
}
