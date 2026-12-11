import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { ApiService } from './api.service';
import { Usuario } from './modelos';

const CLAVE_TOKEN = 'pl_token';
const CLAVE_USUARIO = 'pl_usuario';

/**
 * Guarda la sesión del usuario interno (VENDEDOR o ADMIN).
 * El token se guarda en localStorage para no pedir login cada vez que se abre la app en el celular.
 * Recuerda: ocultar botones aquí es solo comodidad; la seguridad real está en el backend.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  private router = inject(Router);

  readonly usuario = signal<Usuario | null>(
    JSON.parse(localStorage.getItem(CLAVE_USUARIO) ?? 'null'),
  );
  readonly esAdmin = computed(() => this.usuario()?.rol === 'ADMIN');

  get token() {
    return localStorage.getItem(CLAVE_TOKEN);
  }

  login(email: string, password: string) {
    return this.api.login(email, password).pipe(
      tap(({ token, usuario }) => {
        localStorage.setItem(CLAVE_TOKEN, token);
        localStorage.setItem(CLAVE_USUARIO, JSON.stringify(usuario));
        this.usuario.set(usuario);
      }),
    );
  }

  logout() {
    localStorage.removeItem(CLAVE_TOKEN);
    localStorage.removeItem(CLAVE_USUARIO);
    this.usuario.set(null);
    this.router.navigate(['/panel/login']);
  }
}
