import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import { EmpleadoFormDialog } from './empleado-form-dialog';
import { NominaDialog } from './nomina-dialog';
import { CostoDepartamento, Empleado, Nomina } from './rrhh.model';
import { RrhhService } from './rrhh.service';

@Component({
  selector: 'app-rrhh-page',
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './rrhh-page.html',
  styleUrl: './rrhh-page.scss',
})
export class RrhhPage implements OnInit {
  private readonly service = inject(RrhhService);
  private readonly dialog = inject(MatDialog);

  protected readonly empleados = signal<Empleado[]>([]);
  protected readonly nominas = signal<Nomina[]>([]);
  protected readonly costos = signal<CostoDepartamento[]>([]);
  protected readonly seleccionada = signal<Nomina | null>(null);
  protected readonly mensaje = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly empleadoColumns = [
    'nombre',
    'email',
    'puesto',
    'departamento',
    'salario',
    'activo',
    'acciones',
  ];
  protected readonly nominaColumns = ['periodo', 'fecha', 'total', 'estado', 'acciones'];
  protected readonly costoColumns = ['departamento', 'empleados', 'total'];
  protected readonly detalleColumns = ['nombre', 'departamento', 'salarioBase', 'neto'];

  ngOnInit(): void {
    this.cargarEmpleados();
    this.cargarNominas();
    this.cargarCostos();
  }

  protected cargarEmpleados(): void {
    this.service.listEmpleados().subscribe({
      next: (page) => this.empleados.set(page.items),
      error: () => this.error.set('No se pudieron cargar los empleados.'),
    });
  }

  protected cargarNominas(): void {
    this.service.listNominas().subscribe({
      next: (page) => this.nominas.set(page.items),
      error: () => this.error.set('No se pudieron cargar las nóminas.'),
    });
  }

  protected cargarCostos(): void {
    this.service.costoPorDepartamento().subscribe({
      next: (rows) => this.costos.set(rows),
      error: () => this.error.set('No se pudo cargar el costo por departamento.'),
    });
  }

  protected abrirEmpleado(empleado: Empleado | null): void {
    this.dialog
      .open(EmpleadoFormDialog, { data: empleado, width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        const request = empleado
          ? this.service.updateEmpleado(empleado.id, input)
          : this.service.createEmpleado(input);
        request.subscribe({
          next: () => {
            this.cargarEmpleados();
            this.cargarCostos();
          },
          error: (err) => this.error.set(err?.error?.message ?? 'No se pudo guardar el empleado.'),
        });
      });
  }

  protected desactivar(empleado: Empleado): void {
    if (!window.confirm(`¿Desactivar a ${empleado.nombre}?`)) return;
    this.service.removeEmpleado(empleado.id).subscribe({
      next: () => {
        this.cargarEmpleados();
        this.cargarCostos();
      },
      error: () => this.error.set('No se pudo desactivar al empleado.'),
    });
  }

  protected generarNomina(): void {
    this.mensaje.set(null);
    this.dialog
      .open(NominaDialog, { width: '420px' })
      .afterClosed()
      .subscribe((periodo) => {
        if (!periodo) return;
        this.service.generarNomina(periodo).subscribe({
          next: (nomina) => {
            this.mensaje.set(`Nómina ${nomina.periodo} generada por ${nomina.total}.`);
            this.cargarNominas();
            this.seleccionada.set(null);
          },
          error: (err) => this.error.set(err?.error?.message ?? 'No se pudo generar la nómina.'),
        });
      });
  }

  protected verDetalle(nomina: Nomina): void {
    this.service.getNomina(nomina.id).subscribe({
      next: (completa) => this.seleccionada.set(completa),
      error: () => undefined,
    });
  }
}
