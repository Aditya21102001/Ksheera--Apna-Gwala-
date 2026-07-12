import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Attaches the JWT access token and transparently refreshes it once on a 401,
 * retrying the original request. If refresh fails, the session is cleared and the
 * user is sent to /login.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const token = localStorage.getItem('ksheera.accessToken');
  const authReq = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      // Don't try to refresh the auth calls themselves, and only react to 401.
      if (err.status !== 401 || req.url.includes('/auth/')) {
        return throwError(() => err);
      }
      return from(auth.tryRefresh()).pipe(
        switchMap((ok) => {
          if (!ok) {
            auth.logout();
            router.navigate(['/login']);
            return throwError(() => err);
          }
          const fresh = localStorage.getItem('ksheera.accessToken');
          const retried = fresh
            ? req.clone({ setHeaders: { Authorization: `Bearer ${fresh}` } })
            : req;
          return next(retried);
        }),
      );
    }),
  );
};
