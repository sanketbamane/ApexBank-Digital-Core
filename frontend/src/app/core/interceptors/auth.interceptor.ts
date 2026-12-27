import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const snackBar = inject(MatSnackBar);

  const token = authService.token;
  const authReq = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !req.url.includes('/auth/login')) {
        snackBar.open('Session expired. Please sign in again.', 'Close', { duration: 4000 });
        authService.logout();
      } else if (err.status === 403) {
        snackBar.open('Access denied: insufficient permissions.', 'Close', { duration: 4000 });
      } else {
        const msg = err.error?.message || err.message || 'An unexpected error occurred';
        snackBar.open(msg, 'Dismiss', { duration: 4500 });
      }
      return throwError(() => err);
    })
  );
};
