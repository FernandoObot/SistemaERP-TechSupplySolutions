# Sprint 9-10 — Reportería y Dashboards

**Fase 3 · Sprints 9 y 10.** Convierte el panel en un dashboard con indicadores reales
y agrega reportes de ventas y cartera con exportación a CSV.

## 1. Alcance

| Sprint | Módulo | Entregado |
|---|---|---|
| 9 | Dashboards | Indicadores en tiempo real de ventas, stock, compras y cartera. |
| 10 | Reportes | Ventas por cliente/línea, top de productos y cartera con export CSV. |

## 2. Backend

### 2.1 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/reportes/dashboard` | KPIs del panel general. |
| GET | `/api/v1/reportes/ventas-por-cliente` | Ventas por cliente en un periodo. |
| GET | `/api/v1/reportes/ventas-por-linea` | Cantidad y total por línea de producto. |
| GET | `/api/v1/reportes/top-productos` | 20 productos más vendidos del periodo. |
| GET | `/api/v1/reportes/cartera` | Cuentas por cobrar con días vencidos. |

Parámetros de periodo: `desde` y `hasta` (ISO-8601). Una fecha sin hora en `hasta` se
interpreta como **fin del día inclusive**.

Swagger: <http://localhost:8080/docs> · OpenAPI: `/docs/docs.yaml`
(copia versionada en `api/openapi/api.yaml`, 60 operaciones).

### 2.2 Indicadores del dashboard

- Ventas de hoy y del mes (facturas no canceladas).
- Facturas emitidas en el mes.
- Productos con stock en o bajo el punto de reorden.
- Órdenes de compra pendientes (`BORRADOR`, `ENVIADA`, `PARCIAL`).
- Saldo total de cuentas por cobrar pendientes.

## 3. Frontend

- **Dashboard** (`/dashboard`): tarjetas con los indicadores reales y acceso a reportería.
- **Reportería** (`/reporteria`) con pestañas:
  - Ventas por cliente.
  - Ventas por línea.
  - Top productos.
  - Cartera (con días vencidos).
- Filtro de fechas y **exportación a CSV** en cada reporte (compatible con Excel).
- La barra de carga global del shell aplica a todas las consultas y exportaciones.

## 4. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 35 pruebas, 0 fallos |
| `ng build` | build correcto |
| OpenAPI | 60 operaciones (5 nuevas) |

## 5. Pendiente / riesgos

- **PDF/XLSX en servidor:** la exportación actual es CSV en el cliente; JasperReports
  queda como mejora para formatos formales.
- **Metabase:** los dashboards analíticos administrados pueden consumir las mismas vistas.
- **RRHH y Seguridad** siguen pendientes para completar los módulos de la rúbrica.

## 6. Siguiente

1. **RRHH simplificado** (empleados, nómina, asistencia, costo por departamento).
2. **Seguridad** (Supabase Auth, validación JWT, RBAC e interceptor Angular).
3. Pruebas end-to-end finales, manuales y presentación.
