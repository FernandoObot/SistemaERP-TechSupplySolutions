export interface Empleado {
  id: string;
  nombre: string;
  email: string | null;
  puesto: string;
  departamento: string;
  salario: number;
  activo: boolean;
  version: number;
}

export interface EmpleadoInput {
  nombre: string;
  email: string | null;
  puesto: string;
  departamento: string;
  salario: number;
  activo: boolean;
}

export interface DetalleNomina {
  id: string;
  empleadoId: string;
  nombre: string;
  departamento: string;
  salarioBase: number;
  percepciones: number;
  deducciones: number;
  neto: number;
}

export interface Nomina {
  id: string;
  periodo: string;
  fecha: string;
  total: number;
  estado: string;
  detalles: DetalleNomina[];
}

export interface CostoDepartamento {
  departamento: string;
  empleados: number;
  total: number;
}
