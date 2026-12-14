import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { NotificacionService } from '../../core/notifications/notificacion.service';

@Component({
  selector: 'app-login',
  imports: [
    FormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notificacion = inject(NotificacionService);

  protected readonly email = signal('admin@techsupply.com');
  protected readonly password = signal('demo');
  protected readonly enviando = signal(false);

  protected async submit(): Promise<void> {
    if (this.enviando()) return;
    this.enviando.set(true);
    try {
      await this.auth.login(this.email(), this.password());
      await this.router.navigate(['/dashboard']);
    } catch (error) {
      const mensaje = error instanceof Error ? error.message : 'No se pudo iniciar sesión.';
      this.notificacion.error(mensaje);
    } finally {
      this.enviando.set(false);
    }
  }
}
