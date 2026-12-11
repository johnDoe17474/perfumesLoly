import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { mensajeDeError } from '../../core/errores';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <form class="tarjeta pila login" (ngSubmit)="entrar()" #f="ngForm">
      <h1>Panel de la tienda</h1>
      <label
        >Correo
        <input name="email" type="email" [(ngModel)]="email" required autocomplete="username"
      /></label>
      <label
        >Contraseña
        <input
          name="password"
          type="password"
          [(ngModel)]="password"
          required
          autocomplete="current-password"
      /></label>
      @if (error()) {
        <p class="mensaje-error">{{ error() }}</p>
      }
      <button class="btn" [disabled]="f.invalid || enviando()">Entrar</button>
    </form>
  `,
  styles: `
    .login {
      max-width: 380px;
      margin: 2rem auto;
    }
  `,
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  error = signal('');
  enviando = signal(false);

  entrar() {
    this.enviando.set(true);
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigate(['/panel']),
      error: (e) => {
        this.error.set(mensajeDeError(e));
        this.enviando.set(false);
      },
    });
  }
}
