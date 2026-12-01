import { HttpInterceptorFn, HttpErrorResponse } from "@angular/common/http";
import { inject } from "@angular/core";
import { catchError, throwError } from "rxjs";
import { Router } from "@angular/router";
import { LocalStorageService } from "../../shared/services/local-storage.service";

/** Public endpoints: no token is attached and a 401 there is a normal error (e.g. wrong credentials). */
const EXCLUDED_URLS = ["/auth/login", "/auth/password/reset-request", "/auth/password/reset", "/auth/token/refresh"];

/** Adds the JWT and logs the user out on any 401 (refresh token flow disabled for now). */
export const tokenInterceptor: HttpInterceptorFn = (req, next) => {
  const localStorageService = inject(LocalStorageService);
  const router = inject(Router);

  if (EXCLUDED_URLS.some((url) => req.url.includes(url))) {
    return next(req);
  }

  const token = localStorageService.getJwtToken();
  const request = token ? req.clone({ headers: req.headers.append("Authorization", `Bearer ${token}`) }) : req;

  return next(request).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        localStorageService.doLogout();
        router.navigateByUrl("/login");
      }
      return throwError(() => error);
    }),
  );
};
