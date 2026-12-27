import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, map, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, AuthUser, UserRole } from '../models/banking.models';

const STORAGE_KEY = 'bfsi_auth_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly baseUrl = `${environment.apiBaseUrl}/auth`;

  private readonly userSubject = new BehaviorSubject<AuthUser | null>(this.loadStoredUser());
  readonly currentUser$ = this.userSubject.asObservable();

  get currentUser(): AuthUser | null {
    return this.userSubject.value;
  }

  get token(): string | null {
    return this.userSubject.value?.token ?? null;
  }

  get isAuthenticated(): boolean {
    return !!this.token;
  }

  hasAnyRole(roles: UserRole[]): boolean {
    const user = this.currentUser;
    return !!user && roles.includes(user.role);
  }

  get isAdminOrOfficer(): boolean {
    return this.hasAnyRole(['ROLE_ADMIN', 'ROLE_LOAN_OFFICER']);
  }

  login(email: string, password: string): Observable<AuthUser> {
    return this.http.post<ApiResponse<AuthUser>>(`${this.baseUrl}/login`, { email, password }).pipe(
      map((res) => res.data),
      tap((user) => this.persistUser(user))
    );
  }

  register(payload: Record<string, unknown>): Observable<AuthUser> {
    return this.http.post<ApiResponse<AuthUser>>(`${this.baseUrl}/register`, payload).pipe(
      map((res) => res.data),
      tap((user) => this.persistUser(user))
    );
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.userSubject.next(null);
    this.router.navigate(['/login']);
  }

  private persistUser(user: AuthUser): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    this.userSubject.next(user);
  }

  private loadStoredUser(): AuthUser | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as AuthUser) : null;
    } catch {
      return null;
    }
  }
}
