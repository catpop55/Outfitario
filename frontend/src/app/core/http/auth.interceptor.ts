import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthStore } from '../auth/auth.store';

/**
 * 1) Añade "Authorization: Bearer ..." a las peticiones a la API.
 * 2) Si la API responde 401, intenta renovar el token una vez y repite la petición.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthStore);
  const isApi = req.url.startsWith('/api/');
  const isAuthCall = req.url.includes('/auth/');
  const token = auth.accessToken();

  const authReq = isApi && token && !isAuthCall
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && isApi && !isAuthCall) {
        return from(auth.refresh()).pipe(
          switchMap(ok => {
            const newToken = auth.accessToken();
            return ok && newToken
              ? next(req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } }))
              : throwError(() => error);
          }),
        );
      }
      return throwError(() => error);
    }),
  );
};
