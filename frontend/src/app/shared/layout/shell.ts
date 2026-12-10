import { Component, computed, inject } from '@angular/core';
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
  roles?: string[];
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

  private readonly todos: NavItem[] = [
    { label: 'Dashboard', icon: 'dashboard', route: '/dashboard', roles: ['ADMIN', 'GERENTE'] },
    { label: 'Productos', icon: 'inventory_2', route: '/productos' },
    { label: 'Proveedores', icon: 'local_shipping', route: '/proveedores', roles: ['ADMIN', 'COMPRADOR'] },
    { label: 'Clientes', icon: 'groups', route: '/clientes', roles: ['ADMIN', 'VENDEDOR'] },
    { label: 'Almacenes', icon: 'warehouse', route: '/almacenes', roles: ['ADMIN', 'ALMACEN'] },
    { label: 'Compras', icon: 'shopping_cart', route: '/compras', roles: ['ADMIN', 'COMPRADOR'] },
    { label: 'Inventario', icon: 'storage', route: '/inventario', roles: ['ADMIN', 'ALMACEN'] },
    { label: 'Ventas', icon: 'point_of_sale', route: '/ventas', roles: ['ADMIN', 'VENDEDOR'] },
    { label: 'Contabilidad', icon: 'account_balance', route: '/contabilidad', roles: ['ADMIN', 'CONTADOR'] },
    { label: 'Recursos humanos', icon: 'groups', route: '/rrhh', roles: ['ADMIN', 'RRHH'] },
    { label: 'Reportería', icon: 'bar_chart', route: '/reporteria', roles: ['ADMIN', 'GERENTE'] },
    { label: 'Seguridad', icon: 'shield', route: '/seguridad', roles: ['ADMIN', 'GERENTE'] },
  ];

  protected readonly navItems = computed(() => {
    if (!this.auth.user()) return [];
    return this.todos.filter((item) => this.auth.hasAnyRole(item.roles ?? []));
  });

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}
