import { HttpInterceptorFn } from '@angular/common/http';

/** Attaches the JWT access token to same-origin API/AI requests. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem('ksheera.accessToken');
  if (token) {
    req = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }
  return next(req);
};
