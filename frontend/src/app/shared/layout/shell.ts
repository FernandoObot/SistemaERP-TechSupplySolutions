import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { LoadingService } from '../../core/loading/loading.service';
import { Router } from '@angular/router';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  disabled?: boolean;
}

@Component({
  selector: 'app-shell',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatSidenavModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly auth = inject(AuthService);
  protected readonly loading = inject(LoadingService);
  private readonly router = inject(Router);

  protected readonly navItems: NavItem[] = [
    { label: 'Dashboard', icon: 'dashboard', route: '/dashboard' },
    { label: 'Productos', icon: 'inventory_2', route: '/productos' },
    { label: 'Proveedores', icon: 'local_shipping', route: '/proveedores' },
    { label: 'Clientes', icon: 'groups', route: '/clientes' },
    { label: 'Almacenes', icon: 'warehouse', route: '/almacenes' },
    { label: 'Compras', icon: 'shopping_cart', route: '/compras' },
    { label: 'Inventario', icon: 'storage', route: '/inventario' },
    { label: 'Ventas', icon: 'point_of_sale', route: '/ventas' },
    { label: 'Contabilidad', icon: 'account_balance', route: '/dashboard', disabled: true },
    { label: 'Recursos humanos', icon: 'groups', route: '/dashboard', disabled: true },
    { label: 'Reportería', icon: 'bar_chart', route: '/dashboard', disabled: true },
  ];

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}
