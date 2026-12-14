# Sprint 7-8 — Contabilidad

**Fase 3 · Sprints 7 y 8.** Implementa el plan de cuentas, los asientos contables
automáticos desde compras/ventas/cobranza, el balance de prueba y los estados
financieros básicos.

## 1. Alcance

| Sprint | Módulo | Entregado |
|---|---|---|
| 7 | Plan y asientos | Plan de cuentas jerárquico; asientos con líneas y cuadre. |
| 8 | Reportes | Asientos automáticos, balance de prueba, estado de resultados y balance general. |

## 2. Backend

### 2.1 Dominio

- `TipoCuenta` (Activo, Pasivo, Capital, Ingreso, Gasto) y `Naturaleza`.
- `PlanCuenta`, `Asiento`, `LineaAsiento`, `BalanceRow`.
- Cálculos puros: `Contabilidad.saldo`, `estadoResultados`, `balanceGeneral`.
- Validadores: cuenta (código, nombre, nivel) y asiento (≥ 2 líneas, una sola
  contrapartida por línea, `debe = haber > 0`).

### 2.2 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/v1/plan-cuentas` | Lista / crea cuenta contable. |
| GET/PUT/DELETE | `/api/v1/plan-cuentas/{id}` | Consulta / actualiza / desactiva. |
| GET | `/api/v1/asientos` | Lista asientos paginados. |
| GET | `/api/v1/asientos/{id}` | Asiento con líneas. |
| POST | `/api/v1/asientos` | Asiento manual (valida cuadre). |
| GET | `/api/v1/contabilidad/balance-prueba` | Debe/haber/saldo por cuenta. |
| GET | `/api/v1/contabilidad/estado-resultados` | Ingresos, gastos y utilidad. |
| GET | `/api/v1/contabilidad/balance-general` | Activo, pasivo, capital y ecuación. |

Swagger: <http://localhost:8080/docs> · OpenAPI: `/docs/docs.yaml`
(copia versionada en `api/openapi/api.yaml`, 55 operaciones).

### 2.3 Asientos automáticos

- **Recepción de compra:** Debe `1301 Inventario`, Haber `2101 Cuentas por pagar`.
- **Facturación de venta:** Debe `1201 Cuentas por cobrar`; Haber `4101 Ingresos
  por ventas` (subtotal) y `2102 IVA por pagar` (impuestos).
- **Pago de cuenta por cobrar:** Debe `1102 Bancos`, Haber `1201 Cuentas por cobrar`.

Se escriben en la **misma transacción** del caso de uso mediante `AsientoWriter`, por
lo que no existen documentos sin asiento ni asientos sin documento.

## 3. Base de datos

Migración: `20261108160000_contabilidad.sql`.

- `plan_cuentas` con cuentas base (`1101`, `1102`, `1201`, `1301`, `2101`, `2102`,
  `3101`, `4101`, `5101`, `5201`).
- `asientos` (folio `ASI-…`) + `lineas_asiento`.
- **Constraint trigger diferido** `lineas_asiento_cuadre`: rechaza asientos donde
  `debe ≠ haber`.
- Triggers de `updated_at` y auditoría; RLS de lectura para `authenticated`.

> Importante: esta migración debe aplicarse **antes** de volver a recepcionar, facturar
> o pagar, porque esos flujos ya escriben asientos automáticos.

## 4. Frontend

Pantalla **Contabilidad** (`/contabilidad`) con pestañas:

- **Plan de cuentas:** tabla y diálogo de alta/edición (tipo, naturaleza, nivel, padre).
- **Asientos:** listado con folio, fecha, origen, estado y totales debe/haber.
- **Reportes:** rango de fechas y vista de balance de prueba, estado de resultados y
  balance general.

## 5. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 35 pruebas, 0 fallos (8 nuevas de contabilidad) |
| `ng build` | build correcto |
| OpenAPI | 55 operaciones (11 nuevas) |

## 6. Pendiente / riesgos

- **Mayor general por cuenta:** el balance de prueba ya está; falta la vista detallada
  de movimientos por cuenta.
- **Presupuestos y periodos contables:** modelados en el SAD, no implementados aún.
- **Asientos históricos:** los documentos creados antes de esta migración no tienen
  asiento; los nuevos sí.
- **Autenticación JWT:** continúa pendiente para el sprint de Seguridad.

## 7. Siguiente

1. **Sprint 9-10 — Reportería y dashboards** (indicadores, rentabilidad, exportación).
2. **RRHH simplificado** (empleados, nómina, asistencia).
3. **Seguridad** (Supabase Auth, JWT, RBAC) y pruebas end-to-end finales.
