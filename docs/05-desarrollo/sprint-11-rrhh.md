# Sprint 11 — Recursos Humanos (simplificado)

**Fase 3 · Sprint 11.** Implementa el expediente de empleados, la generación de nómina
con asiento contable automático y el costo de personal por departamento.

## 1. Alcance

| Requisito | Entregado |
|---|---|
| RF-RHH-01 | CRUD de empleados con puesto, departamento, salario y contacto. |
| RF-RHH-02 | Nómina por periodo con detalle por empleado y asiento contable. |
| RF-RHH-04 | Reporte de costo de personal por departamento. |

RF-RHH-03 (asistencia y vacaciones) queda como mejora opcional.

## 2. Backend

### 2.1 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/v1/empleados` | Lista / crea empleado. |
| GET/PUT/DELETE | `/api/v1/empleados/{id}` | Consulta / actualiza / desactiva. |
| GET | `/api/v1/nominas` | Lista nóminas. |
| GET | `/api/v1/nominas/{id}` | Nómina con detalle. |
| POST | `/api/v1/nominas` | Genera la nómina de un periodo (`YYYY-MM`). |
| GET | `/api/v1/rrhh/costo-por-departamento` | Costo mensual por departamento. |

Swagger: <http://localhost:8080/docs> · OpenAPI: `/docs/docs.yaml`
(copia versionada en `api/openapi/api.yaml`, 69 operaciones).

### 2.2 Nómina y contabilidad

- La nómina incluye a todos los empleados **activos**.
- `percepciones = salario`, `deducciones = 0`, `neto = salario` (simplificado).
- Se impide duplicar el periodo.
- Genera automáticamente el asiento **NOMINA**: Debe `5102 Gastos de personal`,
  Haber `2103 Sueldos por pagar`, en la misma transacción.

## 3. Base de datos

Migración: `20261108170000_rrhh.sql`.

- Cuentas `5102` y `2103` en el plan de cuentas.
- `nominas` (periodo único, total, estado) + `detalles_nomina`.
- Triggers de `updated_at` y auditoría; RLS de lectura para `authenticated`.

## 4. Frontend

Pantalla **Recursos Humanos** (`/rrhh`) con pestañas:

- **Empleados:** tabla y diálogo de alta/edición.
- **Nóminas:** generación por periodo y detalle por empleado.
- **Costo por departamento:** total mensual por área.

## 5. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 41 pruebas, 0 fallos (6 nuevas de RRHH) |
| `ng build` | build correcto |
| Migración SQL | validada en transacción con rollback |
| OpenAPI | 69 operaciones (9 nuevas) |

## 6. Pendiente

- **Asistencia y vacaciones** (RF-RHH-03).
- **Seguridad** (Supabase Auth/JWT/RBAC) y pruebas end-to-end finales.
