import { Routes } from '@angular/router';
import { AlmacenesList } from './features/almacenes/almacenes-list';
import { OrdenDetalle } from './features/compras/orden-detalle';
import { OrdenForm } from './features/compras/orden-form';
import { OrdenesList } from './features/compras/ordenes-list';
import { authGuard } from './core/auth/auth.guard';
import { ClientesList } from './features/clientes/clientes-list';
import { ContabilidadPage } from './features/contabilidad/contabilidad-page';
import { Dashboard } from './features/dashboard/dashboard';
import { InventarioPage } from './features/inventario/inventario-page';
import { Login } from './features/login/login';
import { ProductosList } from './features/productos/productos-list';
import { ReporteriaPage } from './features/reporteria/reporteria-page';
import { RrhhPage } from './features/rrhh/rrhh-page';
import { SeguridadPage } from './features/seguridad/seguridad-page';
import { ProveedoresList } from './features/proveedores/proveedores-list';
import { VentasPage } from './features/ventas/ventas-page';
import { Shell } from './shared/layout/shell';

export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: Dashboard },
      { path: 'productos', component: ProductosList },
      { path: 'proveedores', component: ProveedoresList },
      { path: 'clientes', component: ClientesList },
      { path: 'almacenes', component: AlmacenesList },
      { path: 'compras', component: OrdenesList },
      { path: 'compras/nueva', component: OrdenForm },
      { path: 'compras/:id', component: OrdenDetalle },
      { path: 'inventario', component: InventarioPage },
      { path: 'ventas', component: VentasPage },
      { path: 'contabilidad', component: ContabilidadPage },
      { path: 'reporteria', component: ReporteriaPage },
      { path: 'rrhh', component: RrhhPage },
      { path: 'seguridad', component: SeguridadPage },
    ],
  },
  { path: '**', redirectTo: '' },
];
