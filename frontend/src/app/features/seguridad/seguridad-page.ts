import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '../../core/auth/auth.service';
import { NotificacionService } from '../../core/notifications/notificacion.service';
import { CambiarRolDialog } from './cambiar-rol-dialog';
import { RolFormDialog } from './rol-form-dialog';
import { Rol, UsuarioCuenta } from './seguridad.model';
import { SeguridadService } from './seguridad.service';
import { UsuarioFormDialog } from './usuario-form-dialog';

interface FilaPermiso {
  modulo: string;
  admin: boolean;
  gerente: boolean;
  comprador: boolean;
  almacen: boolean;
  vendedor: boolean;
  contador: boolean;
  rrhh: boolean;
  cliente: boolean;
}

@Component({
  selector: 'app-seguridad-page',
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './seguridad-page.html',
  styleUrl: './seguridad-page.scss',
})
export class SeguridadPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly service = inject(SeguridadService);
  private readonly dialog = inject(MatDialog);
  private readonly notificacion = inject(NotificacionService);

  protected readonly usuarios = signal<UsuarioCuenta[]>([]);
  protected readonly roles = signal<Rol[]>([]);
  protected readonly puedeAdministrar = computed(
    () => this.auth.hasRole('ADMIN') && !!this.auth.token(),
  );

  protected readonly columnas = [
    'modulo',
    'admin',
    'gerente',
    'comprador',
    'almacen',
    'vendedor',
    'contador',
    'rrhh',
    'cliente',
  ];

  protected readonly usuarioColumns = ['email', 'nombre', 'role', 'activo', 'ultimoAcceso', 'acciones'];
  protected readonly rolColumns = ['nombre', 'descripcion', 'activo'];

  protected readonly permisos: FilaPermiso[] = [
    { modulo: 'Gestión maestra', admin: true, gerente: true, comprador: true, almacen: true, vendedor: true, contador: true, rrhh: true, cliente: true },
    { modulo: 'Compras', admin: true, gerente: false, comprador: true, almacen: false, vendedor: false, contador: false, rrhh: false, cliente: false },
    { modulo: 'Inventario', admin: true, gerente: false, comprador: false, almacen: true, vendedor: false, contador: false, rrhh: false, cliente: false },
    { modulo: 'Ventas', admin: true, gerente: false, comprador: false, almacen: false, vendedor: true, contador: false, rrhh: false, cliente: true },
    { modulo: 'Contabilidad', admin: true, gerente: false, comprador: false, almacen: false, vendedor: false, contador: true, rrhh: false, cliente: false },
    { modulo: 'Recursos humanos', admin: true, gerente: false, comprador: false, almacen: false, vendedor: false, contador: false, rrhh: true, cliente: false },
    { modulo: 'Reportería', admin: true, gerente: true, comprador: false, almacen: false, vendedor: false, contador: false, rrhh: false, cliente: false },
    { modulo: 'Seguridad', admin: true, gerente: true, comprador: false, almacen: false, vendedor: false, contador: false, rrhh: false, cliente: false },
  ];

  ngOnInit(): void {
    if (this.puedeAdministrar()) {
      this.cargarRoles();
      this.cargarUsuarios();
    }
  }

  protected esAdmin(): boolean {
    return this.auth.hasRole('ADMIN');
  }

  protected cargarUsuarios(): void {
    this.service.listarUsuarios().subscribe({
      next: (usuarios) => this.usuarios.set(usuarios),
      error: () => undefined,
    });
  }

  protected cargarRoles(): void {
    this.service.listarRoles().subscribe({
      next: (roles) => this.roles.set(roles),
      error: () => undefined,
    });
  }

  protected nuevoUsuario(): void {
    this.dialog
      .open(UsuarioFormDialog, { data: { roles: this.roles() }, width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.crearUsuario(input).subscribe({
          next: (usuario) => {
            this.notificacion.exito(`Usuario ${usuario.email} creado.`);
            this.cargarUsuarios();
          },
          error: () => undefined,
        });
      });
  }

  protected cambiarRol(usuario: UsuarioCuenta): void {
    this.dialog
      .open(CambiarRolDialog, { data: { usuario, roles: this.roles() }, width: '360px' })
      .afterClosed()
      .subscribe((role) => {
        if (!role) return;
        this.service.actualizarRol(usuario.id, role).subscribe({
          next: () => {
            this.notificacion.exito(`Rol de ${usuario.email} actualizado a ${role}.`);
            this.cargarUsuarios();
          },
          error: () => undefined,
        });
      });
  }

  protected eliminarUsuario(usuario: UsuarioCuenta): void {
    if (!window.confirm(`¿Eliminar al usuario ${usuario.email}?`)) return;
    this.service.eliminarUsuario(usuario.id).subscribe({
      next: () => {
        this.notificacion.exito(`Usuario ${usuario.email} eliminado.`);
        this.cargarUsuarios();
      },
      error: () => undefined,
    });
  }

  protected nuevoRol(): void {
    this.dialog
      .open(RolFormDialog, { width: '400px' })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.crearRol(input).subscribe({
          next: (rol) => {
            this.notificacion.exito(`Rol ${rol.nombre} creado.`);
            this.cargarRoles();
          },
          error: () => undefined,
        });
      });
  }
}
