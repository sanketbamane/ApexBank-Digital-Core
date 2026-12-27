import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards/auth.guard';
import { ShellComponent } from './layout/shell.component';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register.component').then((m) => m.RegisterComponent)
  },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/customer-dashboard.component').then((m) => m.CustomerDashboardComponent)
      },
      {
        path: 'admin',
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_LOAN_OFFICER'])],
        loadComponent: () => import('./features/admin/admin-dashboard.component').then((m) => m.AdminDashboardComponent)
      },
      {
        path: 'customers',
        loadComponent: () => import('./features/customers/customers.component').then((m) => m.CustomersComponent)
      },
      {
        path: 'accounts',
        loadComponent: () => import('./features/accounts/accounts.component').then((m) => m.AccountsComponent)
      },
      {
        path: 'loans',
        loadComponent: () => import('./features/loans/loans.component').then((m) => m.LoansComponent)
      },
      {
        path: 'transactions',
        loadComponent: () => import('./features/transactions/transactions.component').then((m) => m.TransactionsComponent)
      },
      {
        path: 'fraud',
        canActivate: [roleGuard(['ROLE_ADMIN', 'ROLE_LOAN_OFFICER'])],
        loadComponent: () => import('./features/fraud/fraud-alerts.component').then((m) => m.FraudAlertsComponent)
      }
    ]
  },
  { path: '**', redirectTo: 'login' }
];
