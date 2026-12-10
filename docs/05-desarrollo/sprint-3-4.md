# Sprint 3-4 — Inventario

**Fase 3 · Sprints 3 y 4.** Implementa el control de existencias sobre Supabase:
movimientos de entrada/salida/ajuste con validación de stock, consulta de stock por
almacén, alertas de punto de reorden, conteos cíclicos con ajuste auditado y reporte de
rotación con clasificación ABC.

## 1. Alcance

| Sprint | Módulo | Entregado |
|---|---|---|
| 3 | Inventario | Movimientos (entrada/salida/ajuste), stock por almacén, alertas de stock bajo. |
| 4 | Inventario | Conteos cíclicos, ajustes auditados, rotación de inventario y clasificación ABC. |

## 2. Backend

### 2.1 Dominio y casos de uso

- `domain.inventario`: `TipoMovimiento`, `Movimiento`, `StockItem`, `Alerta`,
  `Conteo`, `ConteoAjuste`, `RotacionItem`.
- Reglas puras: `Inventario.diferencia` (físico − sistema) y
  `Inventario.clasificarAbc` (Pareto 80/95) probadas sin base de datos.
- `InventarioValidator`: entrada/salida exigen `cantidad > 0`; un ajuste exige
  `cantidad != 0` y `motivo`; el conteo exige al menos un producto y cantidades ≥ 0.
- `InventarioService` orquesta validación + repositorio y aplica la clasificación ABC.

### 2.2 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/inventario/movimientos` | Registra entrada, salida o ajuste con signo. |
| GET | `/api/v1/inventario/movimientos` | Lista paginada filtrable por producto/almacén/tipo. |
| GET | `/api/v1/inventario/stock` | Stock paginado con búsqueda `q` y filtros. |
| GET | `/api/v1/inventario/alertas` | Alertas de stock (pendientes o todas). |
| PATCH | `/api/v1/inventario/alertas/{id}/atender` | Marca la alerta como atendida. |
| POST | `/api/v1/inventario/conteos` | Conteo cíclico con ajustes por diferencia. |
| GET | `/api/v1/inventario/reportes/rotacion` | Rotación y ABC por periodo/almacén. |

Swagger: <http://localhost:8080/docs> · OpenAPI: `/docs/docs.yaml`
(copia versionada en `api/openapi/api.yaml`, 28 operaciones). Para regenerarla:

```bash
cd backend
sbt "server/runMain erp.server.GenerateOpenApi"
```

### 2.3 Reglas de negocio implementadas

- Una **salida** nunca deja stock negativo: se bloquea la fila (`SELECT … FOR UPDATE`)
  y se valida el disponible (`cantidad − reservado`) dentro de la transacción.
- Toda entrada/salida/ajuste actualiza `stock` y registra un **movimiento** en la misma
  transacción.
- Los **ajustes** exigen motivo y quedan **auditados** por trigger.
- Al quedar el stock en o bajo el **punto de reorden** se crea una alerta `STOCK_BAJO`;
  al superar el umbral de nuevo, la alerta pendiente se marca como atendida (idempotente
  por producto/almacén/tipo).
- El **conteo cíclico** fija el stock a la cantidad física y genera un movimiento de
  ajuste cuando hay diferencia, guardando antes/físico/diferencia en `detalles_conteo`.
- La **rotación** agrega entradas y salidas del periodo; el **ABC** se calcula por valor
  de consumo acumulado (A ≤ 80 %, B ≤ 95 %, C el resto).

## 3. Base de datos

Migración: `20261108140000_inventario.sql`.

- `stock.reservado` (para reservas de ventas) e índice por almacén.
- `movimientos_inventario.motivo` e índices por tipo/fecha.
- `alertas_inventario` (stock bajo/máximo/obsolescencia) con índice parcial de pendientes.
- `conteos` + `detalles_conteo` con triggers de `updated_at` y auditoría.
- Trigger de auditoría sobre `movimientos_inventario`.
- RLS de lectura para `authenticated` en las nuevas tablas.

Aplicar en la nube:

```bash
npx supabase db push --remote --yes
```

## 4. Frontend

Pantalla **Inventario** (`/inventario`) con pestañas:

- **Stock:** búsqueda por SKU/nombre, filtro por almacén, resaltado de líneas bajo el
  mínimo y panel de alertas con acción “Atender”.
- **Movimientos:** filtros por producto, almacén y tipo; tabla con fecha, cantidad,
  referencia y motivo.
- **Rotación y ABC:** rango de fechas, filtro por almacén y tabla con entradas, salidas,
  stock actual, valor de consumo y clase ABC.
- Diálogos reutilizables `MovimientoFormDialog` (entrada/salida/ajuste) y `ConteoDialog`
  (conteo cíclico por producto).

El menú lateral habilita el módulo **Inventario**.

## 5. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 19 pruebas, 0 fallos (9 nuevas de inventario) |
| `ng build` | build correcto |
| OpenAPI | 28 operaciones; 7 nuevas de inventario |
| Compilación | `backend` y `frontend` sin errores |

## 6. Pendiente / riesgos

- **Autenticación JWT:** inventario registra `usuario_id` pero la API aún no valida el
  token; se conecta en el incremento de Seguridad.
- **Paginación UI:** las tablas muestran la primera página (100/50 filas); falta el
  paginador compartido de C-02.
- **Reservas:** `stock.reservado` queda preparado; la reserva real se implementa en Ventas.
- **Alertas asíncronas:** hoy se generan en la transacción; falta el worker de C-05 para
  email/SMS/in-app.

## 7. Siguiente: Sprint 5-6 — Ventas

1. Clientes y cotizaciones con vigencia.
2. Órdenes de venta con validación de crédito y reserva de stock.
3. Facturación con impuestos, descuentos y comisiones.
4. Cuentas por cobrar y pagos.
5. Disparo de asientos contables (integración con Sprint 7-8).
