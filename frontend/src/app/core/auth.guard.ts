import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Solo deja entrar al panel con sesión iniciada. */
export const sesionGuard: CanActivateFn = () =>
  inject(AuthService).usuario() ? true : inject(Router).createUrlTree(['/panel/login']);

/** Solo ADMIN (inventario, precios, lotes). */
export const adminGuard: CanActivateFn = () =>
  inject(AuthService).esAdmin() ? true : inject(Router).createUrlTree(['/panel']);
